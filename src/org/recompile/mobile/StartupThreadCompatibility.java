package org.recompile.mobile;

import org.objectweb.asm.ClassAdapter;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodAdapter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Corrects an inline Thread.run launch in a MIDlet's own startApp method.
 * Keep the rewrite limited to the exact new Thread(this).run() instruction
 * sequence; unrelated game classes and methods remain unchanged.
 */
final class StartupThreadCompatibility {
	private static final String START_APP = "startApp";
	private static final String START_APP_DESCRIPTOR = "()V";
	private static final String THREAD_CLASS = "java/lang/Thread";
	private static final String THREAD_RUNNABLE_CONSTRUCTOR = "(Ljava/lang/Runnable;)V";

	private StartupThreadCompatibility()
	{
	}

	static byte[] adapt(byte[] bytecode) throws Exception
	{
		if (bytecode == null) return bytecode;

		final int[] rewrittenLaunches = {0};
		ClassReader reader = new ClassReader(bytecode);
		ClassWriter writer = new ClassWriter(0);
		ClassVisitor rewriter = new ClassAdapter(writer)
		{
			public MethodVisitor visitMethod(int access, String name, String descriptor,
					String signature, String[] exceptions)
			{
				MethodVisitor method = super.visitMethod(access, name, descriptor,
						signature, exceptions);
				if (!START_APP.equals(name) || !START_APP_DESCRIPTOR.equals(descriptor))
					return method;
				return new ThreadRunPatternVisitor(method)
				{
					protected void onSynchronousThreadRun()
					{
						rewrittenLaunches[0]++;
						mv.visitMethodInsn(INVOKEVIRTUAL, THREAD_CLASS, "start", "()V");
					}
				};
			}
		};
		reader.accept(rewriter, 0);
		if (rewrittenLaunches[0] == 0) return bytecode;
		return writer.toByteArray();
	}

	private abstract static class ThreadRunPatternVisitor extends MethodAdapter
			implements Opcodes
	{
		private int phase;

		ThreadRunPatternVisitor(MethodVisitor visitor)
		{
			super(visitor);
		}

		protected abstract void onSynchronousThreadRun();

		public void visitTypeInsn(int opcode, String type)
		{
			phase = opcode == NEW && THREAD_CLASS.equals(type) ? 1 : 0;
			super.visitTypeInsn(opcode, type);
		}

		public void visitInsn(int opcode)
		{
			if (phase == 1 && opcode == DUP) phase = 2;
			else phase = 0;
			super.visitInsn(opcode);
		}

		public void visitVarInsn(int opcode, int variable)
		{
			if (phase == 2 && opcode == ALOAD && variable == 0) phase = 3;
			else phase = 0;
			super.visitVarInsn(opcode, variable);
		}

		public void visitMethodInsn(int opcode, String owner, String name, String descriptor)
		{
			if (phase == 3 && opcode == INVOKESPECIAL
					&& THREAD_CLASS.equals(owner) && "<init>".equals(name)
					&& THREAD_RUNNABLE_CONSTRUCTOR.equals(descriptor))
			{
				phase = 4;
				super.visitMethodInsn(opcode, owner, name, descriptor);
				return;
			}
			if (phase == 4 && opcode == INVOKEVIRTUAL
					&& THREAD_CLASS.equals(owner) && "run".equals(name)
					&& "()V".equals(descriptor))
			{
				phase = 0;
				onSynchronousThreadRun();
				return;
			}
			phase = 0;
			super.visitMethodInsn(opcode, owner, name, descriptor);
		}

		public void visitLabel(Label label)
		{
			phase = 0;
			super.visitLabel(label);
		}

		public void visitIntInsn(int opcode, int operand)
		{
			phase = 0;
			super.visitIntInsn(opcode, operand);
		}

		public void visitFieldInsn(int opcode, String owner, String name, String descriptor)
		{
			phase = 0;
			super.visitFieldInsn(opcode, owner, name, descriptor);
		}

		public void visitJumpInsn(int opcode, Label label)
		{
			phase = 0;
			super.visitJumpInsn(opcode, label);
		}

		public void visitLdcInsn(Object value)
		{
			phase = 0;
			super.visitLdcInsn(value);
		}

		public void visitIincInsn(int variable, int increment)
		{
			phase = 0;
			super.visitIincInsn(variable, increment);
		}

		public void visitTableSwitchInsn(int min, int max, Label defaultLabel,
				Label[] labels)
		{
			phase = 0;
			super.visitTableSwitchInsn(min, max, defaultLabel, labels);
		}

		public void visitLookupSwitchInsn(Label defaultLabel, int[] keys, Label[] labels)
		{
			phase = 0;
			super.visitLookupSwitchInsn(defaultLabel, keys, labels);
		}

		public void visitMultiANewArrayInsn(String descriptor, int dimensions)
		{
			phase = 0;
			super.visitMultiANewArrayInsn(descriptor, dimensions);
		}

		public void visitFrame(int type, int localCount, Object[] local,
				int stackCount, Object[] stack)
		{
			phase = 0;
			super.visitFrame(type, localCount, local, stackCount, stack);
		}
	}
}
