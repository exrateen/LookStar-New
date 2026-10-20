package dev.lookstar.client.hooks;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class DebugEntrySystemSpecsHooks {

    private DebugEntrySystemSpecsHooks() {
    }

    @NonNull
    public static Object display(@Nullable Object javaLine) {
        return "Java: LookStar JVM";
    }
}
