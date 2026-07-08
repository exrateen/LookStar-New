package dev.lookstar.client.util.runtime;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.objectweb.asm.*;

import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Stream;

public final class AnnotatedComponentLoader {
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.lookup();
    private static final Map<PackageScanKey, List<ClassCandidate>> SCAN_CACHE = new ConcurrentHashMap<>();

    private AnnotatedComponentLoader() {
    }

    public static <T> List<T> loadAnnotatedInstances(
            String modId,
            String basePackage,
            Class<? extends Annotation> annotationType,
            Class<T> targetType,
            Comparator<? super T> order,
            Function<? super T, String> uniquenessKey,
            String componentLabel
    ) {
        Objects.requireNonNull(modId, "modId");
        Objects.requireNonNull(basePackage, "basePackage");
        Objects.requireNonNull(annotationType, "annotationType");
        Objects.requireNonNull(targetType, "targetType");
        Objects.requireNonNull(order, "order");
        Objects.requireNonNull(componentLabel, "componentLabel");

        ModContainer modContainer = FabricLoader.getInstance()
                .getModContainer(modId)
                .orElseThrow(() -> new IllegalStateException("Could not resolve Fabric mod container for " + modId));

        String packagePath = basePackage.replace('.', '/');
        ClassLoader classLoader = AnnotatedComponentLoader.class.getClassLoader();
        String annotationDescriptor = Type.getDescriptor(annotationType);
        PackageScanKey scanKey = new PackageScanKey(modId, basePackage);
        List<ClassCandidate> candidates = SCAN_CACHE.computeIfAbsent(scanKey,
                key -> scanPackage(modContainer, basePackage, packagePath));
        Set<String> discoveredClassNames = new TreeSet<>();

        candidates.stream()
                .filter(candidate -> candidate.annotations().contains(annotationDescriptor))
                .map(ClassCandidate::className)
                .filter(className -> isAssignableTo(className, targetType, classLoader))
                .forEach(discoveredClassNames::add);

        List<T> instances = new ArrayList<>(discoveredClassNames.size());
        for (String className : discoveredClassNames) {
            instances.add(instantiate(className, targetType, classLoader, componentLabel));
        }

        if (instances.isEmpty()) {
            throw new IllegalStateException("No " + componentLabel + " were discovered under " + basePackage);
        }

        instances.sort(order);
        if (uniquenessKey != null) {
            validateUniqueKeys(instances, uniquenessKey, componentLabel);
        }
        return List.copyOf(instances);
    }

    private static List<ClassCandidate> scanPackage(ModContainer modContainer, String basePackage, String packagePath) {
        List<ClassCandidate> candidates = new ArrayList<>();
        for (Path rootPath : modContainer.getRootPaths()) {
            candidates.addAll(scanRoot(rootPath, basePackage, packagePath));
        }
        return List.copyOf(candidates);
    }

    private static List<ClassCandidate> scanRoot(Path rootPath, String basePackage, String packagePath) {
        Path scanPath = rootPath.resolve(packagePath);
        if (!Files.exists(scanPath)) {
            return List.of();
        }

        try (Stream<Path> pathStream = Files.walk(scanPath)) {
            return pathStream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".class"))
                    .filter(path -> !path.getFileName().toString().equals("package-info.class"))
                    .filter(path -> !path.getFileName().toString().equals("module-info.class"))
                    .map(path -> parseCandidate(basePackage, scanPath.relativize(path), path))
                    .filter(Objects::nonNull)
                    .toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to scan runtime root " + rootPath, exception);
        }
    }

    private static ClassCandidate parseCandidate(String basePackage, Path relativeClassFilePath, Path classFilePath) {
        try {
            CandidateVisitor visitor = new CandidateVisitor();
            new ClassReader(Files.readAllBytes(classFilePath)).accept(
                    visitor,
                    ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES
            );

            if (visitor.isModuleInfo() || !visitor.isConcreteClass()) {
                return null;
            }

            return new ClassCandidate(toBinaryName(basePackage, relativeClassFilePath), visitor.annotations());
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to parse class file " + classFilePath, exception);
        }
    }

    private static <T> boolean isAssignableTo(String className, Class<T> targetType, ClassLoader classLoader) {
        try {
            return targetType.isAssignableFrom(Class.forName(className, false, classLoader));
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("Failed to load discovered class " + className, exception);
        } catch (LinkageError error) {
            throw new IllegalStateException("Failed to link discovered class " + className, error);
        }
    }

    private static String toBinaryName(String basePackage, Path relativeClassFilePath) {
        StringBuilder className = new StringBuilder(basePackage);

        for (Path part : relativeClassFilePath) {
            String segment = part.toString();
            if (segment.endsWith(".class")) {
                segment = segment.substring(0, segment.length() - ".class".length());
            }
            className.append('.').append(segment);
        }

        return className.toString();
    }

    private static <T> T instantiate(String className, Class<T> targetType, ClassLoader classLoader, String componentLabel) {
        try {
            Class<?> rawType = Class.forName(className, false, classLoader);
            if (!targetType.isAssignableFrom(rawType)) {
                throw new IllegalStateException("Discovered " + componentLabel + " " + className
                        + " does not extend " + targetType.getSimpleName());
            }

            if (rawType.isAnonymousClass() || rawType.isLocalClass()) {
                throw new IllegalStateException(capitalize(componentLabel) + " " + className
                        + " must be a named top-level or static nested class");
            }

            @SuppressWarnings("unchecked")
            Class<? extends T> concreteType = (Class<? extends T>) rawType;
            if (concreteType.isMemberClass() && !Modifier.isStatic(concreteType.getModifiers())) {
                throw new IllegalStateException(capitalize(componentLabel) + " " + className
                        + " must be static if declared as a nested class");
            }

            MethodHandle constructor = MethodHandles.privateLookupIn(concreteType, LOOKUP)
                    .findConstructor(concreteType, MethodType.methodType(void.class));
            return targetType.cast(constructor.invoke());
        } catch (NoSuchMethodException exception) {
            throw new IllegalStateException(capitalize(componentLabel) + " " + className
                    + " must declare a no-args constructor", exception);
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (ClassNotFoundException | IllegalAccessException exception) {
            throw new IllegalStateException("Failed to load " + componentLabel + " " + className, exception);
        } catch (Throwable throwable) {
            throw new IllegalStateException("Failed to instantiate " + componentLabel + " " + className, throwable);
        }
    }

    private static <T> void validateUniqueKeys(List<T> instances, Function<? super T, String> uniquenessKey,
                                               String componentLabel) {
        Set<String> normalizedKeys = new HashSet<>(instances.size());
        for (T instance : instances) {
            String key = uniquenessKey.apply(instance);
            if (key == null || key.isBlank()) {
                throw new IllegalStateException("Discovered " + componentLabel + " with a blank key");
            }

            String normalizedKey = key.toLowerCase(Locale.ROOT);
            if (!normalizedKeys.add(normalizedKey)) {
                throw new IllegalStateException("Duplicate " + componentLabel + " key: " + key);
            }
        }
    }

    private static String capitalize(String text) {
        if (text.isEmpty()) {
            return text;
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private record PackageScanKey(String modId, String basePackage) {
    }

    private record ClassCandidate(String className, Set<String> annotations) {
    }

    private static final class CandidateVisitor extends ClassVisitor {
        private final Set<String> annotations = new HashSet<>();
        private int access;
        private String className = "";

        private CandidateVisitor() {
            super(Opcodes.ASM9);
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            this.access = access;
            this.className = name;
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            if (visible) {
                annotations.add(descriptor);
            }
            return null;
        }

        private boolean isModuleInfo() {
            return "module-info".equals(className);
        }

        private boolean isConcreteClass() {
            int excludedFlags = Opcodes.ACC_ABSTRACT
                    | Opcodes.ACC_INTERFACE
                    | Opcodes.ACC_ANNOTATION
                    | Opcodes.ACC_ENUM;
            return (access & excludedFlags) == 0;
        }

        private Set<String> annotations() {
            return Set.copyOf(annotations);
        }
    }
}
