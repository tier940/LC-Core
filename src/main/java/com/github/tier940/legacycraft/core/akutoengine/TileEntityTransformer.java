package com.github.tier940.legacycraft.core.akutoengine;

import net.minecraft.launchwrapper.IClassTransformer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Adapts AkutoEngine's pre-BCR-8 getReceiverToPower call sites to the
 * one-argument method in BuildCraft Remastered 8.
 */
public class TileEntityTransformer implements IClassTransformer {

    private static final Logger LOGGER = LogManager.getLogger("LCCore/TileEntityTransformer");

    private static final String TARGET_CLASS = "akuto2/akutoengine/tiles/engines/TileEntityAkutoEngineBase";
    private static final String ENGINE_BASE = "buildcraft/lib/engine/TileEngineBase_BC8";
    private static final String METHOD = "getReceiverToPower";
    private static final String OLD_DESC = "(Lnet/minecraft/tileentity/TileEntity;" +
            "Lnet/minecraft/util/EnumFacing;)Lbuildcraft/api/mj/IMjReceiver;";
    private static final String NEW_DESC = "(Lnet/minecraft/util/EnumFacing;)Lbuildcraft/api/mj/IMjReceiver;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (transformedName == null || bytes == null || !TARGET_CLASS.equals(transformedName.replace('.', '/'))) {
            return bytes;
        }

        try {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] patched = { 0 };

            ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {

                @Override
                public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                                 String signature, String[] exceptions) {
                    MethodVisitor methodVisitor = super.visitMethod(
                            access, methodName, descriptor, signature, exceptions);

                    return new MethodVisitor(Opcodes.ASM5, methodVisitor) {

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String invokedName,
                                                    String invokedDescriptor, boolean isInterface) {
                            if (opcode == Opcodes.INVOKEVIRTUAL && METHOD.equals(invokedName) &&
                                    OLD_DESC.equals(invokedDescriptor)) {
                                // [..., receiver, TileEntity, EnumFacing]
                                // -> [..., receiver, EnumFacing]
                                super.visitInsn(Opcodes.SWAP);
                                super.visitInsn(Opcodes.POP);
                                super.visitMethodInsn(
                                        opcode, ENGINE_BASE, invokedName, NEW_DESC, false);
                                patched[0]++;
                                LOGGER.info("TileEntityTransformer: patched {}{}", methodName, descriptor);
                            } else {
                                super.visitMethodInsn(
                                        opcode, owner, invokedName, invokedDescriptor, isInterface);
                            }
                        }
                    };
                }
            };

            // Keep the original frames. The replacement has the same net stack effect
            // at every control-flow boundary, so only max stack values need recomputing.
            reader.accept(visitor, 0);

            if (patched[0] != 3) {
                LOGGER.error("TileEntityTransformer: expected 3 call sites in {}, found {}; leaving class unchanged",
                        transformedName, patched[0]);
                return bytes;
            }

            byte[] transformed = writer.toByteArray();
            LOGGER.info("TileEntityTransformer: patched {} call sites in {} ({} -> {} bytes)",
                    patched[0], transformedName, bytes.length, transformed.length);
            return transformed;
        } catch (RuntimeException exception) {
            LOGGER.error("TileEntityTransformer: failed to patch {}", transformedName, exception);
            return bytes;
        }
    }
}
