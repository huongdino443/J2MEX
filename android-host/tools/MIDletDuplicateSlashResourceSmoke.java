import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import org.recompile.mobile.MIDletLoader;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;

/** Verifies absolute resource paths tolerate repeated leading slashes. */
public final class MIDletDuplicateSlashResourceSmoke {
    private static final byte[] FIXTURE = {
            0x49, 0x4d, 0x47, 0x00, 0x01, 0x02, 0x7f, (byte) 0xff
    };

    public static void main(String[] args) throws Exception {
        if (args.length > 1) throw new IllegalArgumentException("Expected optional JAR path");

        File jar;
        byte[] expected;
        int expectedLength;
        if (args.length == 1) {
            jar = new File(args[0]);
            expected = null;
            expectedLength = 756;
        } else {
            File directory = Files.createTempDirectory("midlet-double-slash-resource-").toFile();
            jar = new File(directory, "resource-path.jar");
            writeFixtureJar(jar);
            expected = FIXTURE;
            expectedLength = expected.length;
        }

        try (MIDletLoader loader = new MIDletLoader(new URL[] { jar.toURI().toURL() })) {
            assertResource(loader, "image.dat", expected, expectedLength);
            assertResource(loader, "/image.dat", expected, expectedLength);
            assertResource(loader, "//image.dat", expected, expectedLength);
            assertResource(loader, "////image.dat", expected, expectedLength);

            byte[] direct = read(loader.getResourceAsStream("//image.dat"));
            if (direct.length != expectedLength
                    || expected != null && !Arrays.equals(expected, direct))
                throw new AssertionError("ClassLoader resource path did not normalize");

            URL url = loader.getResource("//image.dat");
            if (url == null) throw new AssertionError("Normalized resource URL was not found");

            MobilePlatform platform = new MobilePlatform(176, 220);
            platform.loader = loader;
            Mobile.setPlatform(platform);
            byte[] transformedCall = read(Mobile.getResourceAsStream(
                    MIDletDuplicateSlashResourceSmoke.class, "//image.dat"));
            if (transformedCall.length != expectedLength
                    || expected != null && !Arrays.equals(expected, transformedCall))
                throw new AssertionError("Transformed Class.getResourceAsStream path failed");
        }

        System.out.println("MIDletDuplicateSlashResourceSmoke passed");
    }

    private static void assertResource(MIDletLoader loader, String path, byte[] expected,
            int expectedLength) throws Exception {
        byte[] actual = read(loader.getMIDletResourceAsStream(path));
        if (actual.length != expectedLength
                || expected != null && !Arrays.equals(expected, actual))
            throw new AssertionError(path + " resolved to the wrong resource bytes");
    }

    private static byte[] read(InputStream input) throws Exception {
        if (input == null) throw new AssertionError("Resource stream was null");
        try (InputStream stream = input; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[256];
            int count;
            while ((count = stream.read(buffer)) != -1) output.write(buffer, 0, count);
            return output.toByteArray();
        }
    }

    private static void writeFixtureJar(File jar) throws Exception {
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        manifest.getMainAttributes().putValue("MIDlet-Name", "Resource path fixture");
        manifest.getMainAttributes().putValue("MIDlet-Version", "1.0");
        manifest.getMainAttributes().putValue("MIDlet-Vendor", "FreeJ2ME test");
        manifest.getMainAttributes().putValue("MIDlet-1",
                "Resource path fixture,,ResourcePathFixture");

        try (JarOutputStream output = new JarOutputStream(Files.newOutputStream(jar.toPath()), manifest)) {
            output.putNextEntry(new JarEntry("image.dat"));
            output.write(FIXTURE);
            output.closeEntry();
        }
    }
}
