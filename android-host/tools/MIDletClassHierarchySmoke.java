package org.recompile.mobile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import org.objectweb.asm.ClassReader;

/** Regression check: dynamically adapt a class using sibling classes from its own JAR. */
public final class MIDletClassHierarchySmoke {
    public static void main(String[] args) throws Exception {
        if (args.length != 2)
            throw new IllegalArgumentException("Pass a MIDlet JAR and class name");
        try (MIDletLoader loader = new MIDletLoader(
                new URL[]{new File(args[0]).toURI().toURL()})) {
            String resource = args[1].replace('.', '/') + ".class";
            byte[] original;
            try (InputStream input = loader.getResourceAsStream(resource);
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                if (input == null) throw new AssertionError("Missing fixture class " + resource);
                byte[] buffer = new byte[4096];
                int length;
                while ((length = input.read(buffer)) != -1) output.write(buffer, 0, length);
                original = output.toByteArray();
            }

            byte[] adapted = loader.adaptResourceCalls(original, args[1]);
            if (adapted == null || adapted.length == 0)
                throw new AssertionError("Class adaptation returned no bytecode");
            String adaptedName = new ClassReader(adapted).getClassName();
            if (!args[1].replace('.', '/').equals(adaptedName))
                throw new AssertionError("Adapted the wrong class: " + adaptedName);
            System.out.println("MIDletClassHierarchySmoke: " + adaptedName
                    + " adapted with its JAR hierarchy");
        }
    }
}
