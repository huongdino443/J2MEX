package javax.microedition.m3g;

public final class M3GMutableTextureSmoke {
    private M3GMutableTextureSmoke() { }

    public static void main(String[] args) {
        Image2D image = new Image2D(Image2D.RGB, 2, 2);
        int originalVersion = image.contentVersion();
        Image2D.Mipmaps originalMipmaps = image.mipmaps();
        image.set(0, 0, 1, 1, new byte[] {(byte)255, 0, 0});

        check(image.contentVersion() == originalVersion + 1,
                "mutable image update did not advance its content version");
        check(image.pixels()[0] == 0xffff0000,
                "mutable image update did not change its pixel data");
        check(image.mipmaps() != originalMipmaps,
                "mutable image update did not invalidate its mipmap cache");

        Image2D immutable = new Image2D(Image2D.RGB, 1, 1,
                new byte[] {0, (byte)255, 0});
        int immutableVersion = immutable.contentVersion();
        boolean rejected = false;
        try {
            immutable.set(0, 0, 1, 1, new byte[] {0, 0, 0});
        } catch (IllegalStateException expected) {
            rejected = true;
        }
        check(rejected, "immutable image accepted a pixel update");
        check(immutable.contentVersion() == immutableVersion,
                "failed image update changed the content version");
        System.out.println("M3GMutableTextureSmoke: passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
