package org.recompile.freej2me.lite;

public final class BitmapGlyphMaskSmoke {
    public static void main(String[] args) {
        int[] atlas = {
                0xffff0000, 0x8000ff00,
                0x00000000, 0x400000ff
        };
        byte[] scaled = new byte[16];
        BitmapGlyphMask.blit(atlas, 2, 0, 0, 2, 2,
                scaled, 4, 4, 0, 2);
        int[] expected = {
                255, 255, 128, 128,
                255, 255, 128, 128,
                0, 0, 64, 64,
                0, 0, 64, 64
        };
        for (int i = 0; i < expected.length; i++) {
            if ((scaled[i] & 0xff) != expected[i])
                throw new AssertionError("Nearest-neighbor mask mismatch at " + i);
        }

        byte[] scaledFour = new byte[64];
        BitmapGlyphMask.blit(atlas, 2, 0, 0, 2, 2,
                scaledFour, 8, 8, 0, 4);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int source = (y / 4) * 2 + (x / 4);
                int alpha = atlas[source] >>> 24;
                if ((scaledFour[y * 8 + x] & 0xff) != alpha)
                    throw new AssertionError("4x glyph mask mismatch at " + x + "," + y);
            }
        }

        byte[] boldOverlap = new byte[3];
        int[] softEdge = {0x80000000, 0x80000000};
        BitmapGlyphMask.blit(softEdge, 2, 0, 0, 2, 1,
                boldOverlap, 3, 1, 0, 1);
        BitmapGlyphMask.blit(softEdge, 2, 0, 0, 2, 1,
                boldOverlap, 3, 1, 1, 1);
        if ((boldOverlap[0] & 0xff) != 128
                || (boldOverlap[1] & 0xff) != 192
                || (boldOverlap[2] & 0xff) != 128)
            throw new AssertionError("Bold mask alpha blending changed");

        byte[] clipped = new byte[1];
        BitmapGlyphMask.blit(atlas, 2, 0, 0, 2, 1,
                clipped, 1, 1, -1, 1);
        if ((clipped[0] & 0xff) != 128)
            throw new AssertionError("Clipped glyph mask changed");
        System.out.println("BitmapGlyphMaskSmoke: scaling, alpha, bold, clipping passed");
    }
}
