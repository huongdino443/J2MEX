package org.recompile.freej2me.lite;

/** Nearest-neighbor alpha-mask composition for the scaled CoreBridge glyph atlas. */
final class BitmapGlyphMask {
    private BitmapGlyphMask() { }

    static void blit(int[] atlas, int atlasWidth, int sourceX, int sourceY,
            int glyphWidth, int glyphHeight, byte[] output,
            int outputWidth, int outputHeight, int destinationX, int scale) {
        if (atlas == null || output == null || atlasWidth < 1
                || glyphWidth < 0 || glyphHeight < 0 || scale < 1)
            throw new IllegalArgumentException("Invalid bitmap glyph mask input");
        for (int sourceRow = 0; sourceRow < glyphHeight; sourceRow++) {
            int rowStart = (sourceY + sourceRow) * atlasWidth + sourceX;
            for (int repeatY = 0; repeatY < scale; repeatY++) {
                int y = sourceRow * scale + repeatY;
                if (y >= outputHeight) break;
                int outputRow = y * outputWidth;
                for (int sourceColumn = 0; sourceColumn < glyphWidth; sourceColumn++) {
                    int alpha = atlas[rowStart + sourceColumn] >>> 24;
                    if (alpha == 0) continue;
                    int xStart = destinationX + sourceColumn * scale;
                    for (int repeatX = 0; repeatX < scale; repeatX++) {
                        int x = xStart + repeatX;
                        if (x < 0) continue;
                        if (x >= outputWidth) break;
                        int index = outputRow + x;
                        int previous = output[index] & 0xff;
                        output[index] = (byte)(alpha + (previous * (255 - alpha) + 127) / 255);
                    }
                }
            }
        }
    }

}
