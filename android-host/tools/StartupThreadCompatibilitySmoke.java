package org.recompile.mobile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import org.objectweb.asm.ClassAdapter;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodAdapter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Checks the generic startApp Thread.run compatibility rule and regressions. */
public final class StartupThreadCompatibilitySmoke {
    private static final class ProbeCanvas extends Canvas {
        final CountDownLatch firstPaint = new CountDownLatch(1);

        protected void paint(Graphics graphics) {
            firstPaint.countDown();
        }
    }

    private static final class InlineStartupFixture implements Runnable {
        final Display display;
        final ProbeCanvas canvas;
        final CountDownLatch runEntered = new CountDownLatch(1);
        final CountDownLatch releaseRun = new CountDownLatch(1);

        InlineStartupFixture(Display display, ProbeCanvas canvas) {
            this.display = display;
            this.canvas = canvas;
        }

        void startApp() {
            display.setCurrent(canvas);
            new Thread(this).run();
        }

        public void run() {
            canvas.repaint();
            runEntered.countDown();
            try {
                if (!releaseRun.await(2, TimeUnit.SECONDS))
                    throw new AssertionError("fixture run release timed out");
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new AssertionError(interrupted);
            }
            canvas.repaint();
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 3)
            throw new IllegalArgumentException(
                    "Pass a sample MIDlet JAR and both generic startup fixture classes");
        File sampleJar = new File(args[0]);
        String sampleMainClass = midletClassName(sampleJar);
        byte[] sampleMainBytes = readClass(sampleJar, sampleMainClass);
        verifySampleJarRewrite(sampleMainBytes, sampleMainClass);
        verifyGenericMainClassThroughLoader(
                Files.readAllBytes(new File(args[1]).toPath()),
                Files.readAllBytes(new File(args[2]).toPath()));
        verifyLoaderLoadsMainClass(sampleJar, sampleMainClass);
        if (args.length > 3 && !args[3].isEmpty())
            verifyOtherJarUnchanged(new File(args[3]), "Army165");
        if (args.length > 4 && !args[4].isEmpty())
            verifyOtherJarUnchanged(new File(args[4]), "Asphalt 3D");
        reproduceDeferredCanvasUntilStartAppReturns();
        System.out.println("StartupThreadCompatibilitySmoke: generic startup checks passed");
    }

    private static void verifySampleJarRewrite(byte[] original, String mainClass)
            throws Exception {
        require(countThreadCalls(original, "startApp", "run") == 1,
                mainClass + ".startApp has the expected inline Thread.run sequence");
        byte[] adapted = StartupThreadCompatibility.adapt(original);
        require(adapted != original,
                "the sample JAR's main class is adapted without a TTPod name check");
        require(countThreadCalls(adapted, "startApp", "run") == 0,
                "the sample MIDlet no longer runs startup work inline");
        require(countThreadCalls(adapted, "startApp", "start") == 1,
                "the sample MIDlet starts its setup thread asynchronously");
    }

    private static void verifyGenericMainClassThroughLoader(byte[] mainClassBytes,
            byte[] baseClassBytes) throws Exception {
        String className = new ClassReader(mainClassBytes).getClassName().replace('/', '.');
        String baseClassName = new ClassReader(baseClassBytes).getClassName()
                .replace('/', '.');
        require(!"TTPod".equals(className),
                "the generic fixture uses a different main class name");
        require(countThreadCalls(mainClassBytes, "startApp", "run") == 0,
                "the generic main class inherits startApp from the JAR-local base");
        require(countThreadCalls(baseClassBytes, "startApp", "run") == 1,
                "the base class contains the synchronous startup launch");
        require(countThreadCalls(baseClassBytes, "runInlineOutsideStartup", "run") == 1,
                "the base also contains a non-startup synchronous call");
        byte[] adaptedBase = StartupThreadCompatibility.adapt(baseClassBytes);
        require(countThreadCalls(adaptedBase, "startApp", "run") == 0
                        && countThreadCalls(adaptedBase, "startApp", "start") == 1,
                "the generic startup call is rewritten");
        require(countThreadCalls(adaptedBase, "runInlineOutsideStartup", "run") == 1
                        && countThreadCalls(adaptedBase, "runInlineOutsideStartup", "start") == 0,
                "the identical call outside startApp remains unchanged");

        File jarFile = createFixtureJar(mainClassBytes, baseClassBytes, className,
                baseClassName);
        try {
            MIDletLoader loader = new MIDletLoader(new URL[]{jarFile.toURI().toURL()});
            require(className.equals(loader.getMIDletClassName()),
                    "MIDletLoader selects the generic fixture as its main class");
            Class<?> fixtureClass = loader.loadClass(className);
            require(fixtureClass.getClassLoader() == loader,
                    "the generic fixture is defined by MIDletLoader");
            require(baseClassName.equals(fixtureClass.getSuperclass().getName()),
                    "the generic startup method is inherited from its JAR base");
            verifyLoadedFixtureRunsAsynchronously(fixtureClass);
        } finally {
            jarFile.delete();
        }
    }

    private static void verifyLoadedFixtureRunsAsynchronously(Class<?> fixtureClass)
            throws Exception {
        Object fixture = fixtureClass.getConstructor().newInstance();
        CountDownLatch entered = (CountDownLatch)fixtureClass.getField("runEntered")
                .get(fixture);
        CountDownLatch release = (CountDownLatch)fixtureClass.getField("releaseRun")
                .get(fixture);
        CountDownLatch finished = (CountDownLatch)fixtureClass.getField("runFinished")
                .get(fixture);
        CountDownLatch startAppReturned = new CountDownLatch(1);
        Thread startupThread = new Thread(() -> {
            try {
                fixtureClass.getMethod("startApp").invoke(fixture);
            } catch (Exception error) {
                throw new RuntimeException(error);
            } finally {
                startAppReturned.countDown();
            }
        }, "generic-startup-thread-smoke");
        startupThread.start();

        require(entered.await(2, TimeUnit.SECONDS),
                "the generic MIDlet's run method starts");
        require(startAppReturned.await(2, TimeUnit.SECONDS),
                "the generic MIDlet's startApp returns while setup is active");
        require(finished.getCount() == 1,
                "generic game setup continues after startApp returns");
        Thread runThread = (Thread)fixtureClass.getField("runThread").get(fixture);
        require(runThread != startupThread,
                "generic game setup runs on a worker thread");

        release.countDown();
        require(finished.await(2, TimeUnit.SECONDS),
                "generic background setup completes normally");
    }

    private static void verifyOtherJarUnchanged(File jarFile, String label) throws Exception {
        String mainClass = midletClassName(jarFile);
        byte[] original = readClass(jarFile, mainClass);
        require(StartupThreadCompatibility.adapt(original) == original,
                label + " main class does not match the startup pattern and remains untouched");
        verifyLoaderLoadsMainClass(jarFile, mainClass);
        System.out.println("StartupThreadCompatibilitySmoke: " + label + " unchanged");
    }

    private static void verifyLoaderLoadsMainClass(File jarFile, String mainClass)
            throws Exception {
        MIDletLoader loader = new MIDletLoader(new URL[]{jarFile.toURI().toURL()});
        Class<?> loaded = loader.loadClass(mainClass);
        require(loaded.getClassLoader() == loader,
                mainClass + " is loaded and verified by MIDletLoader");
    }

    private static int countThreadCalls(byte[] classBytes, String ownerMethod,
            String invokedMethod) {
        int[] calls = {0};
        ClassReader reader = new ClassReader(classBytes);
        ClassVisitor visitor = new ClassAdapter(new ClassWriter(0)) {
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor,
                        signature, exceptions);
                if (!ownerMethod.equals(name) || !"()V".equals(descriptor)) return method;
                return new MethodAdapter(method) {
                    public void visitMethodInsn(int opcode, String owner, String methodName,
                            String methodDescriptor) {
                        if (opcode == Opcodes.INVOKEVIRTUAL
                                && "java/lang/Thread".equals(owner)
                                && invokedMethod.equals(methodName)
                                && "()V".equals(methodDescriptor))
                            calls[0]++;
                        super.visitMethodInsn(opcode, owner, methodName, methodDescriptor);
                    }
                };
            }
        };
        reader.accept(visitor, 0);
        return calls[0];
    }

    private static File createFixtureJar(byte[] mainClassBytes, byte[] baseClassBytes,
            String className, String baseClassName) throws Exception {
        File jarFile = File.createTempFile("generic-startup-midlet-", ".jar");
        jarFile.deleteOnExit();
        Manifest manifest = new Manifest();
        Attributes attributes = manifest.getMainAttributes();
        attributes.putValue("Manifest-Version", "1.0");
        attributes.putValue("MIDlet-Name", "Generic startup fixture");
        attributes.putValue("MIDlet-Version", "1.0");
        attributes.putValue("MIDlet-Vendor", "Smoke test");
        attributes.putValue("MIDlet-1", "Generic startup fixture,," + className);
        try (JarOutputStream output =
                new JarOutputStream(new FileOutputStream(jarFile), manifest)) {
            addClass(output, className, mainClassBytes);
            addClass(output, baseClassName, baseClassBytes);
        }
        return jarFile;
    }

    private static void addClass(JarOutputStream output, String className, byte[] bytes)
            throws Exception {
        output.putNextEntry(new JarEntry(className.replace('.', '/') + ".class"));
        output.write(bytes);
        output.closeEntry();
    }

    private static String midletClassName(File jarFile) throws Exception {
        try (JarFile jar = new JarFile(jarFile)) {
            String midlet = jar.getManifest().getMainAttributes().getValue("MIDlet-1");
            require(midlet != null, jarFile.getName() + " has a MIDlet-1 entry");
            String[] parts = midlet.split(",", 3);
            require(parts.length == 3, jarFile.getName() + " identifies a MIDlet class");
            return parts[2].trim();
        }
    }

    private static byte[] readClass(File jarFile, String className) throws Exception {
        try (JarFile jar = new JarFile(jarFile)) {
            JarEntry entry = jar.getJarEntry(className.replace('.', '/') + ".class");
            require(entry != null, "JAR contains " + className);
            try (InputStream input = jar.getInputStream(entry);
                    ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                return output.toByteArray();
            }
        }
    }

    private static void reproduceDeferredCanvasUntilStartAppReturns() throws Exception {
        MobilePlatform platform = new MobilePlatform(24, 32);
        Mobile.setPlatform(platform);
        Display display = new Display();
        ProbeCanvas canvas = new ProbeCanvas();
        InlineStartupFixture fixture = new InlineStartupFixture(display, canvas);
        CountDownLatch startupReturned = new CountDownLatch(1);

        Thread startupThread = new Thread(() -> {
            display.beginMIDletStartup();
            try {
                fixture.startApp();
            } finally {
                display.endMIDletStartup();
                startupReturned.countDown();
            }
        }, "startup-inline-run-baseline-smoke");
        startupThread.start();

        require(fixture.runEntered.await(2, TimeUnit.SECONDS),
                "the baseline inline game loop enters before startApp returns");
        require(!startupReturned.await(80, TimeUnit.MILLISECONDS),
                "baseline startApp remains active while inline run executes");
        require(canvas.firstPaint.getCount() == 1,
                "baseline Canvas paint stays deferred during inline run");

        fixture.releaseRun.countDown();
        require(startupReturned.await(2, TimeUnit.SECONDS),
                "baseline startApp returns after inline run finishes");
        require(canvas.firstPaint.await(2, TimeUnit.SECONDS),
                "baseline deferred paint resumes after startup returns");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
