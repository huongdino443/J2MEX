package org.recompile.mobile;

import org.objectweb.asm.ClassAdapter;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodAdapter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.EmptyVisitor;

public final class InvalidLineNumberTableSmoke {
    private static final String FIXTURE_NAME =
            "org/recompile/mobile/InvalidLineNumberTableFixture";

    public static void main(String[] args) {
        byte[] original = malformedLineNumberFixture();
        int[] attempts = {0};
        byte[][] retryBytes = {null};
        TestLoader loader = new TestLoader();

        Class<?> loaded = ClassFileCompatibility.defineWithLegacy45CodeAttributeFallback(
                FIXTURE_NAME.replace('/', '.'), original, bytecode -> {
                    attempts[0]++;
                    if (attempts[0] == 1) {
                        throw new ClassFormatError("Invalid pc in LineNumberTable");
                    }
                    retryBytes[0] = bytecode;
                    return loader.define(FIXTURE_NAME.replace('/', '.'), bytecode);
                });

        require(attempts[0] == 2, "the rejected class must be retried once");
        require(loaded.getName().equals(FIXTURE_NAME.replace('/', '.')),
                "the repaired class must load with its original name");
        require(retryBytes[0] != null && retryBytes[0] != original,
                "the retry must use a repaired copy, not alter the original bytes");
        require(countLineNumbers(retryBytes[0]) == 0,
                "the malformed debug line entry must be removed");
        require(countReturnInstructions(retryBytes[0]) == 1,
                "the method bytecode must remain intact");
        System.out.println("InvalidLineNumberTableSmoke: malformed debug metadata repaired");
    }

    private static byte[] malformedLineNumberFixture() {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(46, Opcodes.ACC_PUBLIC, FIXTURE_NAME, null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(
                Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "()V", null, null);
        Label codeEnd = new Label();
        method.visitCode();
        method.visitInsn(Opcodes.RETURN);
        method.visitLabel(codeEnd);
        method.visitLineNumber(1, codeEnd);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static int countLineNumbers(byte[] bytecode) {
        final int[] count = {0};
        new ClassReader(bytecode).accept(new ClassAdapter(new EmptyVisitor()) {
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions) {
                return new MethodAdapter(new EmptyVisitor()) {
                    public void visitLineNumber(int line, Label start) {
                        count[0]++;
                    }
                };
            }
        }, 0);
        return count[0];
    }

    private static int countReturnInstructions(byte[] bytecode) {
        final int[] count = {0};
        new ClassReader(bytecode).accept(new ClassAdapter(new EmptyVisitor()) {
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions) {
                return new MethodAdapter(new EmptyVisitor()) {
                    public void visitInsn(int opcode) {
                        if (opcode == Opcodes.RETURN) count[0]++;
                    }
                };
            }
        }, 0);
        return count[0];
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class TestLoader extends ClassLoader {
        Class<?> define(String name, byte[] bytecode) {
            return defineClass(name, bytecode, 0, bytecode.length);
        }
    }
}
