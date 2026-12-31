package com.github.tier940.legacycraft.core.akutoengine;

import net.minecraft.crash.ICrashReportDetail;
import net.minecraft.launchwrapper.IClassTransformer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Replaces World$2, the anonymous crash-report detail used while reporting a
 * neighbour-update failure. Some coremod combinations cannot resolve that
 * anonymous vanilla class, which masks the original exception with an NCDFE.
 */
public class WorldInnerClassFixTransformer implements IClassTransformer {

    private static final Logger LOGGER = LogManager.getLogger("LCCore/WorldInnerClassFixTransformer");

    private static final String TARGET_CLASS = "net/minecraft/world/World";
    private static final String OBF_TARGET_CLASS = "amu";
    private static final String CRASH_CATEGORY = "net/minecraft/crash/CrashReportCategory";
    private static final String OBF_CRASH_CATEGORY = "c";
    private static final String WORLD_DETAIL = "net/minecraft/world/World$2";
    private static final String OBF_WORLD_DETAIL = "amu$2";
    private static final String REPLACEMENT = "com/github/tier940/legacycraft/core/akutoengine/WorldInnerClassFixTransformer$SourceBlockDetail";
    private static final String REPLACEMENT_CTOR = "(Ljava/lang/Object;Ljava/lang/Object;)V";
    private static final String CATEGORY_DETAIL = "com/github/tier940/legacycraft/core/akutoengine/WorldInnerClassFixTransformer$CategoryDetail";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (transformedName == null || bytes == null) {
            return bytes;
        }

        String normalizedName = transformedName.replace('.', '/');
        boolean isWorld = TARGET_CLASS.equals(normalizedName) || OBF_TARGET_CLASS.equals(normalizedName);
        boolean isCrashCategory = CRASH_CATEGORY.equals(normalizedName) || OBF_CRASH_CATEGORY.equals(normalizedName);
        if (!isWorld && !isCrashCategory) {
            return bytes;
        }

        if (isCrashCategory) {
            return patchCrashCategory(transformedName, bytes);
        }

        try {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] newCount = { 0 };
            int[] constructorCount = { 0 };

            ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {

                @Override
                public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                                 String signature, String[] exceptions) {
                    MethodVisitor methodVisitor = super.visitMethod(
                            access, methodName, descriptor, signature, exceptions);

                    return new MethodVisitor(Opcodes.ASM5, methodVisitor) {

                        @Override
                        public void visitTypeInsn(int opcode, String type) {
                            if (opcode == Opcodes.NEW && isWorldDetail(type)) {
                                super.visitTypeInsn(opcode, REPLACEMENT);
                                newCount[0]++;
                            } else {
                                super.visitTypeInsn(opcode, type);
                            }
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String invokedName,
                                                    String invokedDescriptor, boolean isInterface) {
                            if (opcode == Opcodes.INVOKESPECIAL && "<init>".equals(invokedName) &&
                                    isWorldDetail(owner)) {
                                super.visitMethodInsn(
                                        opcode, REPLACEMENT, invokedName, REPLACEMENT_CTOR, false);
                                constructorCount[0]++;
                            } else {
                                super.visitMethodInsn(
                                        opcode, owner, invokedName, invokedDescriptor, isInterface);
                            }
                        }
                    };
                }
            };

            // The replacement has the same stack effect as the original allocation.
            // Preserve existing frames and only recompute max stack values.
            reader.accept(visitor, 0);

            if (newCount[0] != 1 || constructorCount[0] != 1) {
                LOGGER.error(
                        "WorldInnerClassFixTransformer: expected one World$2 allocation in {}, found new={} ctor={}; leaving class unchanged",
                        transformedName, newCount[0], constructorCount[0]);
                return bytes;
            }

            byte[] transformed = writer.toByteArray();
            LOGGER.info("WorldInnerClassFixTransformer: replaced World$2 crash detail in {}",
                    transformedName);
            return transformed;
        } catch (RuntimeException exception) {
            LOGGER.error("WorldInnerClassFixTransformer: failed to patch {}", transformedName, exception);
            return bytes;
        }
    }

    private static boolean isWorldDetail(String internalName) {
        return WORLD_DETAIL.equals(internalName) || OBF_WORLD_DETAIL.equals(internalName);
    }

    private static byte[] patchCrashCategory(String transformedName, byte[] bytes) {
        try {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] newCount = { 0 };
            int[] constructorCount = { 0 };

            ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {

                @Override
                public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                                 String signature, String[] exceptions) {
                    MethodVisitor methodVisitor = super.visitMethod(
                            access, methodName, descriptor, signature, exceptions);

                    return new MethodVisitor(Opcodes.ASM5, methodVisitor) {

                        @Override
                        public void visitTypeInsn(int opcode, String type) {
                            if (opcode == Opcodes.NEW && isCategoryDetail(type)) {
                                super.visitTypeInsn(opcode, CATEGORY_DETAIL);
                                newCount[0]++;
                            } else {
                                super.visitTypeInsn(opcode, type);
                            }
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String invokedName,
                                                    String invokedDescriptor, boolean isInterface) {
                            if (opcode == Opcodes.INVOKESPECIAL && "<init>".equals(invokedName) &&
                                    isCategoryDetail(owner)) {
                                super.visitMethodInsn(opcode, CATEGORY_DETAIL, invokedName,
                                        replacementCategoryDescriptor(invokedDescriptor), false);
                                constructorCount[0]++;
                            } else {
                                super.visitMethodInsn(
                                        opcode, owner, invokedName, invokedDescriptor, isInterface);
                            }
                        }
                    };
                }
            };

            reader.accept(visitor, 0);

            if (newCount[0] == 0 || newCount[0] != constructorCount[0]) {
                LOGGER.error(
                        "WorldInnerClassFixTransformer: unbalanced CrashReportCategory detail allocations in {}, found new={} ctor={}; leaving class unchanged",
                        transformedName, newCount[0], constructorCount[0]);
                return bytes;
            }

            byte[] transformed = writer.toByteArray();
            LOGGER.info("WorldInnerClassFixTransformer: replaced {} anonymous crash details in {}",
                    newCount[0], transformedName);
            return transformed;
        } catch (RuntimeException exception) {
            LOGGER.error("WorldInnerClassFixTransformer: failed to patch {}", transformedName, exception);
            return bytes;
        }
    }

    private static boolean isCategoryDetail(String internalName) {
        return "c$1".equals(internalName) || "c$2".equals(internalName) || "c$3".equals(internalName) ||
                "c$6".equals(internalName) || "c$7".equals(internalName) ||
                (internalName.startsWith(CRASH_CATEGORY + "$") &&
                        internalName.substring(internalName.lastIndexOf('$') + 1).matches("[0-9]+"));
    }

    private static String replacementCategoryDescriptor(String descriptor) {
        if ("(I)V".equals(descriptor)) {
            return descriptor;
        }
        if (descriptor.startsWith("(I")) {
            return "(ILjava/lang/Object;)V";
        }
        return "(Ljava/lang/Object;)V";
    }

    /** Safe replacement for vanilla's anonymous World$2 crash-report detail. */
    public static final class SourceBlockDetail implements ICrashReportDetail<String> {

        private final Object block;

        public SourceBlockDetail(Object world, Object block) {
            this.block = block;
        }

        @Override
        public String call() {
            return String.valueOf(block);
        }
    }

    /** Generic replacement for CrashReportCategory's anonymous detail classes. */
    public static final class CategoryDetail implements ICrashReportDetail<String> {

        private final Object value;

        public CategoryDetail(Object value) {
            this.value = value;
        }

        public CategoryDetail(int value) {
            this.value = Integer.valueOf(value);
        }

        public CategoryDetail(int metadata, Object block) {
            this.value = String.valueOf(block) + " (data " + metadata + ")";
        }

        @Override
        public String call() {
            return String.valueOf(value);
        }
    }
}
