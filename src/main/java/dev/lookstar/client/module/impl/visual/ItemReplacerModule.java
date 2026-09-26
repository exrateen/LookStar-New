package dev.lookstar.client.module.impl.visual;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.MultiBooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.*;
import org.joml.Math;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.*;

@ModuleMetadata(name = "ItemReplacer", description = "Замена моделей мечей и топоров на кастомные", category = ModuleCategory.VISUAL)
public class ItemReplacerModule extends ClientModule {

    private static volatile SwordVariant[] swordVariants;
    private static volatile Map<String, SwordVariant> variantsByLabel;
    private static ItemReplacerModule instance;
    private static final Map<ItemStackRenderState, String> PENDING_VARIANTS = new WeakHashMap<>();
    private static final Map<ItemStackRenderState, ItemDisplayContext> PENDING_CONTEXTS = new WeakHashMap<>();

    public final MultiBooleanSetting swordTypes = new MultiBooleanSetting("Заменять", Arrays.asList("Алмазный меч", "Незеритовый меч"), "Алмазный меч", "Незеритовый меч", "Алмазный топор", "Незеритовый топор");

    public final ModeSetting selectedModel;

    private String cachedSelectedLabel;
    private SwordVariant cachedSelectedVariant;

    public ItemReplacerModule() {
        SwordVariant[] variants = getSwordVariants();
        String defaultLabel = findDefaultLabel(variants);
        cachedSelectedVariant = variants[0];
        selectedModel = new ModeSetting("Модель", defaultLabel, getVariantLabels(variants));
        addSettings(swordTypes, selectedModel);
        instance = this;
    }

    public static ItemReplacerModule getInstance() { return instance; }

    private String findDefaultLabel(SwordVariant[] variants) {
        for (SwordVariant v : variants) {
            if (v.label.equalsIgnoreCase("Katana")) return v.label;
        }
        return variants[0].label;
    }

    private static void clearPending() {
        synchronized (PENDING_VARIANTS) {
            PENDING_VARIANTS.clear();
            PENDING_CONTEXTS.clear();
        }
    }

    public static void captureForRender(ItemStackRenderState state, ItemStack stack, ItemDisplayContext transformType, LivingEntity entity) {
        if (stack == null || stack.isEmpty() || entity == null) return;
        ItemReplacerModule replacer = instance;
        if (replacer == null || !replacer.isState()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || entity != mc.player) return;
        String variantOverride = replacer.resolveVariantLabel(entity, stack);
        if (variantOverride == null) return;
        synchronized (PENDING_VARIANTS) {
            PENDING_VARIANTS.put(state, variantOverride);
            PENDING_CONTEXTS.put(state, transformType);
        }
    }

    public static boolean renderPending(ItemStackRenderState state, PoseStack poseStack, SubmitNodeCollector buffer, int light, int overlay) {
        String variantLabel;
        ItemDisplayContext transformType;
        synchronized (PENDING_VARIANTS) {
            variantLabel = PENDING_VARIANTS.remove(state);
            transformType = PENDING_CONTEXTS.remove(state);
        }
        if (variantLabel == null) return false;
        ItemReplacerModule replacer = instance;
        if (replacer == null || !replacer.isState()) return false;
        SwordVariant variant = replacer.resolveVariant(variantLabel);
        if (variant == null) return false;
        RuntimeSwordModel model = variant.getModel();
        if (model == null) return false;
        RenderType renderType = model.getRenderType();
        if (renderType == null) return false;
        poseStack.pushPose();
        model.applyDisplayTransform(poseStack, transformType);
        PoseStack.Pose pose = poseStack.last();
        buffer.order(0).submitCustomGeometry(poseStack, renderType, (p, consumer) ->
                model.drawMesh(consumer, p.pose(), p.normal(), light, overlay));
        poseStack.popPose();
        return true;
    }

    private String resolveVariantLabel(LivingEntity entity, ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || entity != mc.player || !shouldReplace(stack)) return null;
        return getModelLabelFor(stack.getItem());
    }

    private String getModelLabelFor(net.minecraft.world.item.Item item) {
        if (item == Items.DIAMOND_SWORD && swordTypes.isEnabled("Алмазный меч")) return selectedModel.getCurrentMode();
        if (item == Items.NETHERITE_SWORD && swordTypes.isEnabled("Незеритовый меч")) return selectedModel.getCurrentMode();
        if (item == Items.DIAMOND_AXE && swordTypes.isEnabled("Алмазный топор")) return selectedModel.getCurrentMode();
        if (item == Items.NETHERITE_AXE && swordTypes.isEnabled("Незеритовый топор")) return selectedModel.getCurrentMode();
        return null;
    }

    private boolean shouldReplace(ItemStack stack) {
        return getModelLabelFor(stack.getItem()) != null;
    }

    private SwordVariant resolveVariant(String label) {
        if (label == null || label.isBlank()) return getSelectedVariant();
        SwordVariant variant = getVariantsByLabel().get(label.toLowerCase(Locale.ROOT));
        return variant != null ? variant : getSelectedVariant();
    }

    public SwordVariant getSelectedVariant() {
        return getSelectedVariant(selectedModel.getCurrentMode());
    }

    public SwordVariant getSelectedVariant(String label) {
        if (label == null || label.isBlank()) return getSwordVariants()[0];
        if (label.equalsIgnoreCase(cachedSelectedLabel)) return cachedSelectedVariant;
        SwordVariant variant = getVariantsByLabel().get(label.toLowerCase(Locale.ROOT));
        if (variant == null) variant = getSwordVariants()[0];
        cachedSelectedLabel = label;
        cachedSelectedVariant = variant;
        return variant;
    }

    @Override
    public void onDisable() {
        clearLoadedModels();
        clearPending();
        super.onDisable();
    }

    public void clearLoadedModels() {
        for (SwordVariant variant : getSwordVariants()) variant.clear();
    }

    public static String[] getVariantLabels() {
        return getVariantLabels(getSwordVariants());
    }

    private static String[] getVariantLabels(SwordVariant[] variants) {
        String[] labels = new String[variants.length];
        for (int i = 0; i < variants.length; i++) labels[i] = variants[i].label;
        return labels;
    }

    private static SwordVariant[] getSwordVariants() {
        SwordVariant[] cached = swordVariants;
        if (cached != null) return cached;
        synchronized (ItemReplacerModule.class) {
            cached = swordVariants;
            if (cached == null) {
                cached = createSwordVariants();
                swordVariants = cached;
            }
            return cached;
        }
    }

    private static Map<String, SwordVariant> getVariantsByLabel() {
        Map<String, SwordVariant> cached = variantsByLabel;
        if (cached != null) return cached;
        synchronized (ItemReplacerModule.class) {
            cached = variantsByLabel;
            if (cached == null) {
                cached = createVariantMap(getSwordVariants());
                variantsByLabel = cached;
            }
            return cached;
        }
    }

    private static Map<String, SwordVariant> createVariantMap(SwordVariant[] variants) {
        HashMap<String, SwordVariant> map = new HashMap<>(variants.length * 2);
        for (SwordVariant v : variants) map.put(v.label.toLowerCase(Locale.ROOT), v);
        return map;
    }

    private static SwordVariant[] createSwordVariants() {
        String[][] data = {
                {"Abominable Blade", "abominableblade"}, {"Abominable Greatsaber", "abominablegreatsaber"}, {"Abominable Scythe", "abominablescythe"}, {"Acid Demon", "aciddemon"},
                {"Amethyst Shuriken", "amethyst_shuriken"}, {"Ancient Royal Greatsword", "ancient_royal_great_sword"}, {"Aquantic Sacred Blade", "aquantic_sacred_blade"}, {"Aquantic Trident", "aquantictrident"},
                {"Arcanethyst", "arcanethyst"}, {"Ashura Blade", "ashura_blade"}, {"Awakened Lichblade", "awakened_lichblade"}, {"Blood Edge", "bloodedge"},
                {"Bloody Death", "bloodydeath"}, {"Bramblethorn", "bramblethorn"}, {"Brimstone Claymore", "brimstone_claymore"}, {"Carian Sword", "cariansword"},
                {"Chrono Blade", "chrono_blade"}, {"Corrupted Mythic Blade", "corruptedmythicblade"}, {"Creation Splitter", "creationsplitter"}, {"Crescent Rose", "crescentrose"},
                {"Cyber Katana", "cyberkatana"}, {"Cyber Mantis Blade", "cybermantisblade"}, {"Cybernetic Katana", "cybernetickatana"}, {"Cybernetic Knife", "cyberneticknife"},
                {"Cybernetic Sawblade", "cyberneticsawblade"}, {"Cyber Sword", "cybersword"}, {"Dainsleif", "dainsleif"}, {"Dark Blade", "dark_blade"},
                {"Dark Cleaver", "dark_cleaver"}, {"Death Knight Dagger", "death_knight_dagger"}, {"Death Knight Sword", "death_knight_sword"}, {"Demigod's Unholy Blade", "demigodsunholyblade"},
                {"Demigod's Unholy Halberd", "demigodsunholyhalberd"}, {"Demonic Blade", "demonicblade"}, {"Demonic Cleaver", "demoniccleaver"}, {"Demon Lord's Great Axe", "demonlordsgreataxe"},
                {"Demon Lord's Sword", "demonlordsword"}, {"Divine Justice", "divine_justice"}, {"Divine Reaper", "divine_reaper"}, {"Divine Axe Rhitta", "divineaxerhitta"},
                {"Divine Punisher", "divinepunisher"}, {"Dragon Slaying Blade", "dragonslayingblade"}, {"Edge of the Astral Plane", "edgeoftheastralplane"}, {"Emberblade", "emberblade"},
                {"Enigma", "enigma"}, {"Epic Sword", "epicsword"}, {"Estoc", "estoc"},
                {"Fallen God Spear", "fallengodspear"}, {"Fallen God Sword", "fallengodsword"}, {"Floral Longsword", "floral_longsword"}, {"Floral Sabre", "floral_sabre"},
                {"Forest Guardian Glaive", "forest_guardian_glaive"}, {"Frost Axe", "frostaxe"}, {"Frostblade", "frostblade"}, {"Frost Scythe", "frostscythe"},
                {"Green Scythe", "greenscythe"}, {"Hearthflame", "hearthflame"}, {"Hero Sword", "herosword"}, {"Holy Moonlight Sword", "holymoonlightsword"},
                {"Hornet's Needle", "hornetsneedle"}, {"Ice Whisper", "icewhisper"}, {"Jade Halberd", "jadehalberd"}, {"Katana", "katana"},
                {"Legendary Sword", "legendarysword"}, {"Longsword", "longsword"}, {"Magi Scythe", "magiscythe"}, {"Masamune", "masamune"},
                {"Mjolnir", "mjolnir"}, {"Molten Blade", "moltenblade"}, {"Molten Sword", "moltensword"}, {"Muramasa", "muramasa"},
                {"Mystical Spellblade", "mysticalspellblade"}, {"Mythic Blade", "mythicblade"}, {"Partisan", "partisan"}, {"Pharaoh's Treasure", "pharaohs_treasure"},
                {"Phoenix Grace", "pheonixgrace"}, {"Powerfuse Hammer", "powerfusehammer"}, {"Powerfuse Sword", "powerfusesword"}, {"Requiem of Hell", "requiem_of_hell"},
                {"Ribbon Cleaver", "ribboncleaver"}, {"Righteous Relic", "righteous_relic"}, {"Rivers of Blood", "riversofblood"}, {"Royal Chakram", "royalchakram"},
                {"Royal Rapier", "royalrapier"}, {"Sabre", "sabre"}, {"Scissor Blade", "scissorblade"}, {"Sculk Cleaver", "sculkcleaver"},
                {"Sculk Scythe", "sculkscythe"}, {"Sculk Sword", "sculksword"}, {"Sentinel's Will", "sentinels_will"}, {"Silverine Blade", "silverine_blade"},
                {"Soul Claws", "soulclaws"}, {"Soul Edge", "souledge"}, {"Soul Harvester", "soulharvester"}, {"Soul Render", "soulrender"},
                {"Soul Stealer", "soulstealer"}, {"Soul Collector", "soul_collector"}, {"Soul Devourer", "soul_devourer"}, {"Star's Edge", "stars_edge"},
                {"Steel Sword", "steelsword"}, {"Stop Sign", "stop_sign"}, {"Stormbringer", "stormbringer"}, {"Storm's Edge", "storms_edge"},
                {"Sunbreak", "sunbreak"}, {"Tengen's Blade", "tengensblade"}, {"Terrablade", "terrablade"}, {"Thousand Demon Daggers", "thousanddemondaggers"},
                {"Thunderbrand", "thunderbrand"}, {"Thunderbringer", "thunderbringer"}, {"Toxic Longsword", "toxic_longsword"}, {"Vampiric Needle", "vampiricneedle"},
                {"Wakizashi", "wakizashi"}, {"Watcher Claymore", "watcher_claymore"}, {"Watching Warglaive", "watching_warglaive"}, {"Waxweaver", "waxweaver"},
                {"Whisperwind", "whisperwind"}, {"Wickpiercer", "wickpiercer"}, {"Yoru", "yoru"}
        };
        SwordVariant[] variants = new SwordVariant[data.length];
        for (int i = 0; i < data.length; i++) variants[i] = new SwordVariant(data[i][0], data[i][1]);
        return variants;
    }

    public static final class SwordVariant {
        public final String label;
        public final String modelName;
        private RuntimeSwordModel model;

        private SwordVariant(String label, String modelName) {
            this.label = label;
            this.modelName = modelName;
        }

        RuntimeSwordModel getModel() {
            if (model == null) model = new RuntimeSwordModel(modelName);
            return model;
        }

        void clear() { if (model != null) model.clear(); }
    }

    private static final class RuntimeSwordModel {
        private static final String MODEL_ROOT = "item_replacer/sword/models/";
        private static final String TEXTURE_ROOT = "item_replacer/sword/textures/";
        private static final String NAMESPACE = "lookstar";
        private static final float PIXEL = 0.0625f;
        private static final int VERTEX_STRIDE = 8;

        private final String modelPath;
        private final ArrayList<ModelCube> cubes = new ArrayList<>();
        private final DisplayTransform[] displayTransforms = new DisplayTransform[8];
        private Identifier textureId;
        private RenderType renderLayer;
        private float[] bakedMesh = new float[0];
        private int vertexCount;
        private boolean loaded;

        private RuntimeSwordModel(String modelName) {
            this.modelPath = MODEL_ROOT + modelName + ".json";
        }

        private void clear() {
            loaded = false;
            textureId = null;
            renderLayer = null;
            bakedMesh = new float[0];
            vertexCount = 0;
            cubes.clear();
            Arrays.fill(displayTransforms, null);
        }

        RenderType getRenderType() {
            loadIfNeeded();
            return renderLayer;
        }

        private void loadIfNeeded() {
            if (loaded) return;
            loaded = true;
            try (InputStream input = openAsset(modelPath);
                 InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                readModel(root);
            } catch (Exception e) {
                System.err.println("[ItemReplacer] Failed to load model " + modelPath + ": " + e.getMessage());
            }
        }

        private void readModel(JsonObject root) {
            JsonObject texturesObj = root.getAsJsonObject("textures");
            if (texturesObj == null) return;
            HashMap<String, String> textureMap = new HashMap<>();
            for (Map.Entry<String, JsonElement> e : texturesObj.entrySet())
                textureMap.put(e.getKey(), e.getValue().getAsString());
            String primaryKey = resolvePrimaryTextureKey(textureMap, root);
            String primaryPath = textureMap.get(primaryKey);
            if (primaryPath == null) return;
            String texName = primaryPath.contains("/") ? primaryPath.substring(primaryPath.lastIndexOf('/') + 1) : primaryPath;
            textureId = Identifier.fromNamespaceAndPath(NAMESPACE, TEXTURE_ROOT + texName + ".png");
            renderLayer = setupTexture(textureId)
                    ? RenderTypes.entityTranslucent(textureId)
                    : RenderTypes.entityCutoutNoCull(textureId);
            JsonArray elements = root.getAsJsonArray("elements");
            if (elements == null) return;
            String primaryRef = "#" + primaryKey;
            for (JsonElement el : elements) {
                JsonObject obj = el.getAsJsonObject();
                JsonArray from = obj.getAsJsonArray("from");
                JsonArray to = obj.getAsJsonArray("to");
                if (from == null || to == null) continue;
                ModelCube cube = new ModelCube(
                        from.get(0).getAsFloat() * PIXEL, from.get(1).getAsFloat() * PIXEL, from.get(2).getAsFloat() * PIXEL,
                        to.get(0).getAsFloat() * PIXEL, to.get(1).getAsFloat() * PIXEL, to.get(2).getAsFloat() * PIXEL);
                JsonObject faces = obj.getAsJsonObject("faces");
                if (faces == null || !readFaces(cube, faces, primaryRef)) continue;
                if (obj.has("rotation")) readRotation(cube, obj.getAsJsonObject("rotation"));
                cubes.add(cube);
            }
            bakeMesh();
            readDisplayTransforms(root);
        }

        private boolean readFaces(ModelCube cube, JsonObject faces, String primaryRef) {
            boolean has = false;
            if (faces.has("north")) { cube.north = readFace(faces.getAsJsonObject("north"), primaryRef); has |= cube.north != null; }
            if (faces.has("south")) { cube.south = readFace(faces.getAsJsonObject("south"), primaryRef); has |= cube.south != null; }
            if (faces.has("east")) { cube.east = readFace(faces.getAsJsonObject("east"), primaryRef); has |= cube.east != null; }
            if (faces.has("west")) { cube.west = readFace(faces.getAsJsonObject("west"), primaryRef); has |= cube.west != null; }
            if (faces.has("up")) { cube.up = readFace(faces.getAsJsonObject("up"), primaryRef); has |= cube.up != null; }
            if (faces.has("down")) { cube.down = readFace(faces.getAsJsonObject("down"), primaryRef); has |= cube.down != null; }
            return has;
        }

        private FaceUv readFace(JsonObject face, String primaryRef) {
            if (face.has("texture") && !face.get("texture").getAsString().equals(primaryRef)) return null;
            JsonArray uv = face.getAsJsonArray("uv");
            if (uv == null || uv.size() < 4) return null;
            return new FaceUv(uv.get(0).getAsFloat() * PIXEL, uv.get(1).getAsFloat() * PIXEL, uv.get(2).getAsFloat() * PIXEL, uv.get(3).getAsFloat() * PIXEL);
        }

        private void readRotation(ModelCube cube, JsonObject rotation) {
            if (!rotation.has("origin") || !rotation.has("axis") || !rotation.has("angle")) return;
            JsonArray origin = rotation.getAsJsonArray("origin");
            cube.rotationOriginX = origin.get(0).getAsFloat() * PIXEL;
            cube.rotationOriginY = origin.get(1).getAsFloat() * PIXEL;
            cube.rotationOriginZ = origin.get(2).getAsFloat() * PIXEL;
            cube.setRotation(rotation.get("axis").getAsString(), rotation.get("angle").getAsFloat());
        }

        private String resolvePrimaryTextureKey(Map<String, String> textureMap, JsonObject root) {
            if (textureMap.containsKey("0")) return "0";
            HashMap<String, Integer> useCount = new HashMap<>();
            JsonArray elements = root.getAsJsonArray("elements");
            if (elements != null) {
                for (JsonElement el : elements) {
                    JsonObject faces = el.getAsJsonObject().getAsJsonObject("faces");
                    if (faces == null) continue;
                    for (Map.Entry<String, JsonElement> fe : faces.entrySet()) {
                        JsonObject f = fe.getValue().getAsJsonObject();
                        if (!f.has("texture")) continue;
                        String ref = f.get("texture").getAsString().replace("#", "");
                        useCount.merge(ref, 1, Integer::sum);
                    }
                }
            }
            String best = null;
            int bestCount = -1;
            for (Map.Entry<String, Integer> e : useCount.entrySet()) {
                if (!textureMap.containsKey(e.getKey()) || "particle".equals(e.getKey()) || e.getValue() <= bestCount) continue;
                best = e.getKey();
                bestCount = e.getValue();
            }
            if (best != null) return best;
            for (String key : textureMap.keySet()) {
                if ("particle".equals(key)) continue;
                return key;
            }
            return textureMap.keySet().iterator().next();
        }

        private static InputStream openAsset(String path) throws IOException {
            InputStream stream = RuntimeSwordModel.class.getClassLoader()
                    .getResourceAsStream("assets/" + NAMESPACE + "/" + path);
            if (stream == null) {
                throw new FileNotFoundException(path);
            }
            return stream;
        }

        private boolean setupTexture(Identifier id) {
            try {
                NativeImage image = NativeImage.read(openAsset(id.getPath()));
                Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
                for (int y = 0; y < image.getHeight(); y++)
                    for (int x = 0; x < image.getWidth(); x++)
                        if (ColorUtil.alpha(image.getPixel(x, y)) > 0 && ColorUtil.alpha(image.getPixel(x, y)) < 255)
                            return true;
            } catch (Exception ignored) {}
            return false;
        }

        private void bakeMesh() {
            int faceCount = 0;
            for (ModelCube c : cubes) faceCount += c.countFaces();
            float[] baked = new float[faceCount * 4 * VERTEX_STRIDE];
            int offset = 0;
            for (ModelCube c : cubes) offset = bakeCube(baked, offset, c);
            bakedMesh = baked;
            vertexCount = offset / VERTEX_STRIDE;
            cubes.clear();
            cubes.trimToSize();
        }

        private int bakeCube(float[] out, int offset, ModelCube cube) {
            float x1 = cube.x1, y1 = cube.y1, z1 = cube.z1;
            float x2 = cube.x2, y2 = cube.y2, z2 = cube.z2;
            FaceUv f;
            if (cube.north != null) { f = cube.north;
                offset = writeBakedVertex(out, offset, cube, x2, y1, z1, f.u1, f.v2, 0, 0, -1);
                offset = writeBakedVertex(out, offset, cube, x1, y1, z1, f.u2, f.v2, 0, 0, -1);
                offset = writeBakedVertex(out, offset, cube, x1, y2, z1, f.u2, f.v1, 0, 0, -1);
                offset = writeBakedVertex(out, offset, cube, x2, y2, z1, f.u1, f.v1, 0, 0, -1);
            }
            if (cube.south != null) { f = cube.south;
                offset = writeBakedVertex(out, offset, cube, x1, y1, z2, f.u1, f.v2, 0, 0, 1);
                offset = writeBakedVertex(out, offset, cube, x2, y1, z2, f.u2, f.v2, 0, 0, 1);
                offset = writeBakedVertex(out, offset, cube, x2, y2, z2, f.u2, f.v1, 0, 0, 1);
                offset = writeBakedVertex(out, offset, cube, x1, y2, z2, f.u1, f.v1, 0, 0, 1);
            }
            if (cube.east != null) { f = cube.east;
                offset = writeBakedVertex(out, offset, cube, x2, y1, z2, f.u1, f.v2, 1, 0, 0);
                offset = writeBakedVertex(out, offset, cube, x2, y1, z1, f.u2, f.v2, 1, 0, 0);
                offset = writeBakedVertex(out, offset, cube, x2, y2, z1, f.u2, f.v1, 1, 0, 0);
                offset = writeBakedVertex(out, offset, cube, x2, y2, z2, f.u1, f.v1, 1, 0, 0);
            }
            if (cube.west != null) { f = cube.west;
                offset = writeBakedVertex(out, offset, cube, x1, y1, z1, f.u1, f.v2, -1, 0, 0);
                offset = writeBakedVertex(out, offset, cube, x1, y1, z2, f.u2, f.v2, -1, 0, 0);
                offset = writeBakedVertex(out, offset, cube, x1, y2, z2, f.u2, f.v1, -1, 0, 0);
                offset = writeBakedVertex(out, offset, cube, x1, y2, z1, f.u1, f.v1, -1, 0, 0);
            }
            if (cube.up != null) { f = cube.up;
                offset = writeBakedVertex(out, offset, cube, x1, y2, z1, f.u1, f.v1, 0, 1, 0);
                offset = writeBakedVertex(out, offset, cube, x1, y2, z2, f.u1, f.v2, 0, 1, 0);
                offset = writeBakedVertex(out, offset, cube, x2, y2, z2, f.u2, f.v2, 0, 1, 0);
                offset = writeBakedVertex(out, offset, cube, x2, y2, z1, f.u2, f.v1, 0, 1, 0);
            }
            if (cube.down != null) { f = cube.down;
                offset = writeBakedVertex(out, offset, cube, x1, y1, z2, f.u1, f.v1, 0, -1, 0);
                offset = writeBakedVertex(out, offset, cube, x1, y1, z1, f.u1, f.v2, 0, -1, 0);
                offset = writeBakedVertex(out, offset, cube, x2, y1, z1, f.u2, f.v2, 0, -1, 0);
                offset = writeBakedVertex(out, offset, cube, x2, y1, z2, f.u2, f.v1, 0, -1, 0);
            }
            return offset;
        }

        private int writeBakedVertex(float[] out, int offset, ModelCube cube, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
            if (cube.rotationAxis != 0) {
                float dx = x - cube.rotationOriginX;
                float dy = y - cube.rotationOriginY;
                float dz = z - cube.rotationOriginZ;
                float sin = cube.rotationSin;
                float cos = cube.rotationCos;
                switch (cube.rotationAxis) {
                    case 1 -> {
                        y = cube.rotationOriginY + dy * cos - dz * sin;
                        z = cube.rotationOriginZ + dy * sin + dz * cos;
                        float rny = ny * cos - nz * sin;
                        nz = ny * sin + nz * cos;
                        ny = rny;
                    }
                    case 2 -> {
                        x = cube.rotationOriginX + dx * cos + dz * sin;
                        z = cube.rotationOriginZ - dx * sin + dz * cos;
                        float rnx = nx * cos + nz * sin;
                        nz = -nx * sin + nz * cos;
                        nx = rnx;
                    }
                    case 3 -> {
                        x = cube.rotationOriginX + dx * cos - dy * sin;
                        y = cube.rotationOriginY + dx * sin + dy * cos;
                        float rnx = nx * cos - ny * sin;
                        ny = nx * sin + ny * cos;
                        nx = rnx;
                    }
                }
            }
            out[offset++] = x - 0.5f;
            out[offset++] = y - 0.5f;
            out[offset++] = z - 0.5f;
            out[offset++] = u;
            out[offset++] = v;
            out[offset++] = nx;
            out[offset++] = ny;
            out[offset++] = nz;
            return offset;
        }

        private void readDisplayTransforms(JsonObject root) {
            if (!root.has("display")) return;
            JsonObject d = root.getAsJsonObject("display");
            displayTransforms[0] = readDT(d, "thirdperson_righthand");
            displayTransforms[1] = readDT(d, "thirdperson_lefthand");
            displayTransforms[2] = readDT(d, "firstperson_righthand");
            displayTransforms[3] = readDT(d, "firstperson_lefthand");
            displayTransforms[4] = readDT(d, "ground");
            displayTransforms[5] = readDT(d, "gui");
            displayTransforms[6] = readDT(d, "head");
            displayTransforms[7] = readDT(d, "fixed");
        }

        private DisplayTransform readDT(JsonObject display, String key) {
            if (!display.has(key)) return null;
            JsonObject obj = display.getAsJsonObject(key);
            float[] rot = {0, 0, 0};
            float[] trans = {0, 0, 0};
            float[] scale = {1, 1, 1};
            if (obj.has("rotation")) readFA(obj.getAsJsonArray("rotation"), rot);
            if (obj.has("translation")) readFA(obj.getAsJsonArray("translation"), trans);
            if (obj.has("scale")) readFA(obj.getAsJsonArray("scale"), scale);
            return new DisplayTransform(rot, trans, scale);
        }

        private void readFA(JsonArray arr, float[] target) {
            for (int i = 0; i < target.length && i < arr.size(); i++) target[i] = arr.get(i).getAsFloat();
        }

        void applyDisplayTransform(PoseStack ms, ItemDisplayContext type) {
            DisplayTransform dt = getDisplayTransform(type);
            if (dt == null) return;
            boolean left = type == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || type == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            dt.apply(ms, left);
        }

        private DisplayTransform getDisplayTransform(ItemDisplayContext type) {
            return switch (type) {
                case THIRD_PERSON_RIGHT_HAND -> displayTransforms[0];
                case THIRD_PERSON_LEFT_HAND -> displayTransforms[1];
                case FIRST_PERSON_RIGHT_HAND -> displayTransforms[2];
                case FIRST_PERSON_LEFT_HAND -> displayTransforms[3];
                case GROUND -> displayTransforms[4];
                case GUI -> displayTransforms[5];
                case HEAD -> displayTransforms[6];
                case FIXED -> displayTransforms[7];
                default -> null;
            };
        }

        void drawMesh(VertexConsumer vc, Matrix4f matrix, Matrix3f normalMatrix, int light, int overlay) {
            int limit = vertexCount * VERTEX_STRIDE;
            Vector4f pos = new Vector4f();
            Vector3f norm = new Vector3f();
            for (int i = 0; i < limit; i += VERTEX_STRIDE) {
                pos.set(bakedMesh[i], bakedMesh[i + 1], bakedMesh[i + 2], 1.0f);
                matrix.transform(pos);
                norm.set(bakedMesh[i + 5], bakedMesh[i + 6], bakedMesh[i + 7]);
                normalMatrix.transform(norm);
                vc.addVertex(pos.x, pos.y, pos.z)
                        .setColor(255, 255, 255, 255)
                        .setUv(bakedMesh[i + 3], bakedMesh[i + 4])
                        .setOverlay(overlay)
                        .setLight(light)
                        .setNormal(norm.x, norm.y, norm.z);
            }
        }

        private record FaceUv(float u1, float v1, float u2, float v2) {
        }

        private static final class ModelCube {
            static final int ROTATE_X = 1, ROTATE_Y = 2, ROTATE_Z = 3;
            final float x1, y1, z1, x2, y2, z2;
            FaceUv north, south, east, west, up, down;
            float rotationOriginX, rotationOriginY, rotationOriginZ;
            int rotationAxis;
            float rotationSin, rotationCos = 1f;

            ModelCube(float x1, float y1, float z1, float x2, float y2, float z2) {
                this.x1 = x1; this.y1 = y1; this.z1 = z1; this.x2 = x2; this.y2 = y2; this.z2 = z2;
            }

            int countFaces() {
                int n = 0;
                if (north != null) n++; if (south != null) n++;
                if (east != null) n++; if (west != null) n++;
                if (up != null) n++; if (down != null) n++;
                return n;
            }

            void setRotation(String axis, float angle) {
                rotationAxis = switch (axis) {
                    case "x" -> ROTATE_X;
                    case "y" -> ROTATE_Y;
                    case "z" -> ROTATE_Z;
                    default -> 0;
                };
                float rad = (float) java.lang.Math.toRadians(angle);
                rotationSin = (float) java.lang.Math.sin(rad);
                rotationCos = (float) java.lang.Math.cos(rad);
            }
        }

        private static final class DisplayTransform {
            private final float txN, txM, ty, tz;
            private final float rx, ry, rz;
            private final float sx, sy, sz;
            private final boolean hasTrans, hasRot, hasScale;

            DisplayTransform(float[] rotation, float[] translation, float[] scale) {
                txN = translation[0] / 16f;
                txM = -txN;
                ty = translation[1] / 16f;
                tz = translation[2] / 16f;
                rx = rotation[0]; ry = rotation[1]; rz = rotation[2];
                sx = scale[0]; sy = scale[1]; sz = scale[2];
                hasTrans = translation[0] != 0 || translation[1] != 0 || translation[2] != 0;
                hasRot = rotation[0] != 0 || rotation[1] != 0 || rotation[2] != 0;
                hasScale = scale[0] != 1 || scale[1] != 1 || scale[2] != 1;
            }

            void apply(PoseStack ms, boolean leftHand) {
                if (hasTrans) ms.translate(leftHand ? txM : txN, ty, tz);
                if (hasRot) {
                    float yaw = leftHand ? -ry : ry;
                    float pitch = leftHand ? -rx : rx;
                    if (yaw != 0) ms.mulPose(new Quaternionf().rotationY(Math.toRadians(yaw)));
                    if (pitch != 0) ms.mulPose(new Quaternionf().rotationX(Math.toRadians(pitch)));
                    if (rz != 0) ms.mulPose(new Quaternionf().rotationZ(Math.toRadians(rz)));
                }
                if (hasScale) ms.scale(sx, sy, sz);
            }
        }
    }
}
