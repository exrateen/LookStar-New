package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.service.ClientUserProfile;
import dev.lookstar.client.service.DiscordAvatarService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix4f;


public class DrawUserInfo implements RenderGui {

    private final CsGuiManager manager;

    public DrawUserInfo(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        float x = CsGuiLayout.x + 5f;
        float y = CsGuiLayout.y + 265f;
        float w = 224f / 2f;
        float h = 60f / 2f;
        float r = CsGuiLayout.radius;

        GuiRenderer.drawRoundedRect(projection, x, y, w, h, 8f, 8f, 0f, 0f,false, al(CsGuiStyle.COL_DESIGN_BG));
        GuiRenderer.drawOutline(projection, x, y, w, h, 8f, 8f, 0f, 0f, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        GuiRenderer.drawRoundedRect(projection, x + 4f, y + 4f, 45f / 2f, 45f / 2f, 11, al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, x + 4f, y + 4f, 45f / 2f, 45f / 2f, 11, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        DiscordAvatarService avatar = LookStarClient.getInstance().getDiscordAvatarService();

        Identifier avatarId = avatar.getAvatarIdentifier();

        if (avatar.isAnimated() && avatar.getGif() != null) {
            avatar.getGif().draw(x + 4f, y + 4f, 22.5f, 22.5f, manager.getOpenProgress());
        } else if (avatarId != null) {
            int a = (int) (Math.min(Math.max(manager.getOpenProgress(), 0f), 1f) * 255) & 0xFF;
            int color = (a << 24) | 0x00FFFFFF;

            int[] colors = new int[]{color, color, color, color};

            GuiRenderer.drawRawTexture(avatarId, x + 5f, y + 5f, 20.5f, 20.5f, 0.0f, 0.0f, 1.0f, 1.0f, colors, new float[]{11f, 11f, 11f, 11f}, 1.0f);

            GuiRenderer.flushTextures();
        } else {
            if (mc.player != null) {
                PlayerSkin skin = mc.getSkinManager().createLookup(mc.player.getGameProfile(), false).get();
                Identifier skinId = skin.body().texturePath();
                GuiRenderer.drawHead3D(context, x + 5f, y + 5f, 20.5f, skinId, 11f, al(0xFFFFFFFF), false);
            }
        }
//        DiscordAvatarService avatar = LookStarClient.getInstance().getDiscordAvatarService();
//        if (avatar.isAnimated()) {
//            avatar.getGif().draw(x + 4f, y + 4f, 45f / 2f, 45f / 2f, manager.getOpenProgress());
//        } else {
//            Identifier avatarId = avatar.getAvatarIdentifier();
//            if (avatarId != null) {
//                int a = (int) (Math.min(Math.max(manager.getOpenProgress(), 0f), 1f) * 255) & 0xFF;
//                int color = (a << 24) | 0x00FFFFFF;
//                int[] colors = new int[]{color, color, color, color};
//                GuiRenderer.drawRawTexture(avatarId, x + 5f, y + 5f, 20.5f ,20.5f , 0.0f, 0.0f, 1.0f, 1.0f, colors, new float[]{11f, 11f, 11f, 11f}, 1.0f);
//                GuiRenderer.flushTextures();
//            }
//        }
//
        String  discordName = avatar.getDiscordUsername();
        String displayName = (discordName != null && !discordName.isEmpty()) ? discordName : ClientUserProfile.getUsername();

        String role = ClientUserProfile.getUserRole();

        drawTwoPartText(context, role + ": ", displayName, x + 30f, y + 8f, CsGuiStyle.COL_DESIGN_LABEL, CsGuiStyle.COL_DESIGN_VALUE);
        drawTwoPartText(context, "Build: ", "26.08.2026", x + 30f, y + 14f, CsGuiStyle.COL_DESIGN_LABEL, CsGuiStyle.COL_DESIGN_VALUE);

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "H", x + 95f, y + 10f, 6.5f, al(CsGuiStyle.COL_DESIGN_LOGO_TEXT), false);
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (button != 0) return;

        float x = CsGuiLayout.x + 5f;
        float y = CsGuiLayout.y + 265f;
        float w = 224f / 2f;

        float btnWidth = 25f / 2f; // новая меньшая ширина
        float sqHeight = 35f / 2f; // оставляем старую высоту

        float btnX = x + w - btnWidth - 7f;
        float btnY = y + 4f;

        if (mouseX >= btnX && mouseX <= btnX + btnWidth && mouseY >= btnY && mouseY <= btnY + sqHeight) {
            manager.setSelectedExtra(3);
        }
    }

    private void drawTwoPartText(GuiGraphics graphics, String prefix, String value, float textX, float textY, int prefixColor, int valueColor) {
        String fullText = prefix + value;
        int[] colors = new int[fullText.length()];
        for (int i = 0; i < fullText.length(); i++) {
            colors[i] = CsGuiStyle.withAlpha(i < prefix.length() ? prefixColor : valueColor, manager.getOpenProgress());
        }
        MsdfTextRenderer.textColored(graphics, MsdfTextRenderer.ROUNDBOLD, fullText, textX, textY, 6, false, colors);
    }
}
