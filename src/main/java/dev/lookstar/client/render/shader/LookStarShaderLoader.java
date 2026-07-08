package dev.lookstar.client.render.shader;

import com.mojang.blaze3d.preprocessor.GlslPreprocessor;
import com.mojang.blaze3d.shaders.ShaderType;
import dev.lookstar.client.LookStarClient;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FileUtil;
import org.jspecify.annotations.NonNull;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class LookStarShaderLoader {
    private static final String ROOT = "assets/lookstar/shaders";
    private static volatile Map<ShaderKey, String> sources = Map.of();
    private static volatile boolean loaded;

    private LookStarShaderLoader() {
    }

    public static synchronized void reload() {
        Map<ShaderKey, String> loaded = new HashMap<>();

        for (LookStarShaders.ShaderRef ref : LookStarShaders.sources()) {
            try {
                loaded.put(new ShaderKey(ref.id(), ref.type()), readProcessed(resourcePath(ref.id(), ref.type())));
            } catch (IOException e) {
                LookStarClient.LOGGER.error("Failed to load LookStar shader {} {}", ref.id(), ref.type().getName(), e);
            }
        }

        sources = Map.copyOf(loaded);
        LookStarShaderLoader.loaded = true;
        reportMissingSources(loaded);
        LookStarClient.LOGGER.info("Loaded {} LookStar shader sources", loaded.size());
    }

    public static String get(Identifier id, ShaderType type) {
        if (!loaded) {
            reload();
        }
        return sources.get(new ShaderKey(id, type));
    }

    private static String readProcessed(String resourcePath) throws IOException {
        String source = read(resourcePath);
        return String.join("", new IncludePreprocessor(resourcePath).process(source));
    }

    private static String read(String resourcePath) throws IOException {
        InputStream stream = LookStarShaderLoader.class.getClassLoader().getResourceAsStream(resourcePath);
        if (stream == null) {
            throw new FileNotFoundException(resourcePath);
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
            }
            return builder.toString();
        }
    }

    private static String resourcePath(Identifier id, ShaderType type) {
        return ROOT + "/" + id.getPath() + extension(type);
    }

    private static String extension(ShaderType type) {
        return type == ShaderType.VERTEX ? ".vsh" : ".fsh";
    }

    private static void reportMissingSources(Map<ShaderKey, String> loaded) {
        List<String> missing = new ArrayList<>();
        for (LookStarShaders.ShaderRef ref : LookStarShaders.sources()) {
            if (!loaded.containsKey(new ShaderKey(ref.id(), ref.type()))) {
                missing.add(ref.id() + " " + ref.type().getName());
            }
        }

        if (!missing.isEmpty()) {
            LookStarClient.LOGGER.error("Missing {} LookStar shader sources: {}", missing.size(), String.join(", ", missing));
        }
    }

    private record ShaderKey(Identifier id, ShaderType type) {
    }

    private static final class IncludePreprocessor extends GlslPreprocessor {
        private final String parent;
        private final Set<String> imported = new HashSet<>();

        private IncludePreprocessor(String parent) {
            this.parent = parent;
        }

        @Override
        public String applyImport(boolean inline, @NonNull String path) {
            String includePath = inline ? resolveInline(path) : ROOT + "/include/" + path;

            if (!imported.add(includePath)) {
                return null;
            }

            try {
                return read(includePath);
            } catch (IOException e) {
                LookStarClient.LOGGER.error("Failed to read LookStar shader import {}", includePath, e);
                return "#error Failed to read shader import " + includePath;
            }
        }

        private String resolveInline(String path) {
            int slash = parent.lastIndexOf('/');
            String base = slash >= 0 ? parent.substring(0, slash + 1) : "";
            return FileUtil.normalizeResourcePath(base + path);
        }
    }
}
