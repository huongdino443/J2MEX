package org.recompile.mobile;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.microedition.lcdui.game.Sprite;

/** Regression checks for bitmap reconstruction eligibility, crop isolation and caching. */
public final class BitmapUpscalingSmoke {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class ImmutableImage extends PlatformImage {
        ImmutableImage(int width, int height, int[] argb) {
            super(width, height);
            mutable = false;
            getCanvas().setRGB(0, 0, width, height, argb, 0, width);
        }
    }

    private static BufferedImage draw(PlatformImage source, int sourceX, int sourceY,
            int sourceWidth, int sourceHeight, int destinationWidth, int destinationHeight,
            int scale, int transform) {
        BufferedImage target = new BufferedImage(destinationWidth * scale,
                destinationHeight * scale, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.scale(scale, scale);
            require(BitmapUpscaling.draw(graphics, source, sourceX, sourceY,
                    sourceWidth, sourceHeight, 0, 0,
                    destinationWidth, destinationHeight, scale, transform),
                    "selected scaler did not handle an eligible image");
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private static void verifyScaleGateAndCache() {
        int[] sourcePixels = {
                0xffff0000, 0xff00ff00,
                0xff0000ff, 0xffffffff
        };
        ImmutableImage source = new ImmutableImage(2, 2, sourcePixels);
        int originalPixel = source.getCanvas().getRGB(0, 0);

        BitmapUpscaling.configure(BitmapUpscaling.MMPX, 1);
        BufferedImage oneX = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = oneX.createGraphics();
        try {
            require(!BitmapUpscaling.draw(graphics, source, 0, 0, 2, 2,
                    0, 0, 2, 2, 1, Sprite.TRANS_NONE),
                    "upscaling must not run at 1x");
        } finally {
            graphics.dispose();
        }

        BitmapUpscaling.configure(BitmapUpscaling.MMPX, 2);
        BufferedImage first = BitmapUpscaling.enhanceMicro3DModelTexture(
                source.getCanvas(), true, 2);
        BufferedImage second = BitmapUpscaling.enhanceMicro3DModelTexture(
                source.getCanvas(), true, 2);
        require(first.getWidth() == 4 && first.getHeight() == 4,
                "2x MMPX texture dimensions are incorrect");
        require(first == second, "repeated texture draws should reuse the cached result");
        require(source.getCanvas().getRGB(0, 0) == originalPixel,
                "reconstruction changed the game-visible source bitmap");

        BufferedImage nonModel = BitmapUpscaling.enhanceMicro3DModelTexture(
                source.getCanvas(), false, 2);
        require(nonModel == source.getCanvas(),
                "non-model Micro3D textures must remain unchanged");

        BitmapUpscaling.configure(BitmapUpscaling.XBR_LV3, 2);
        BufferedImage xbr = draw(source, 0, 0, 2, 2, 2, 2, 2, Sprite.TRANS_NONE);
        require(xbr.getWidth() == 4 && xbr.getHeight() == 4,
                "xBR Lv3 output dimensions are incorrect");
    }

    private static void verifyBilinearAndAtlasCrop() {
        ImmutableImage line = new ImmutableImage(2, 1,
                new int[]{0xff000000, 0xffffffff});
        BitmapUpscaling.configure(BitmapUpscaling.BILINEAR, 2);
        BufferedImage smoothed = draw(line, 0, 0, 2, 1, 2, 1, 2, Sprite.TRANS_NONE);
        boolean foundIntermediate = false;
        for (int y = 0; y < smoothed.getHeight(); y++) {
            for (int x = 0; x < smoothed.getWidth(); x++) {
                int color = smoothed.getRGB(x, y);
                if (color != 0xff000000 && color != 0xffffffff) foundIntermediate = true;
            }
        }
        require(foundIntermediate, "bilinear mode did not interpolate the source pixels");

        ImmutableImage atlas = new ImmutableImage(4, 1,
                new int[]{0xffff0000, 0xffff0000, 0xff0000ff, 0xff0000ff});
        BitmapUpscaling.configure(BitmapUpscaling.MMPX, 2);
        BufferedImage cropped = draw(atlas, 0, 0, 2, 1, 2, 1, 2, Sprite.TRANS_NONE);
        for (int y = 0; y < cropped.getHeight(); y++) {
            for (int x = 0; x < cropped.getWidth(); x++) {
                require(cropped.getRGB(x, y) == 0xffff0000,
                        "atlas crop sampled pixels from its neighboring tile");
            }
        }

        BufferedImage rotated = draw(atlas, 0, 0, 2, 1, 1, 2, 2, Sprite.TRANS_ROT90);
        require(rotated.getWidth() == 2 && rotated.getHeight() == 4,
                "transformed source region has incorrect output dimensions");
    }

    private static void verifyAlphaEligibility() {
        BufferedImage translucent = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        translucent.setRGB(0, 0, 0x80ff0000);
        BitmapUpscaling.configure(BitmapUpscaling.MMPX, 2);
        require(BitmapUpscaling.enhanceMicro3DModelTexture(translucent, true, 2) == translucent,
                "translucent Micro3D model texture must remain unchanged");
    }

    public static void main(String[] args) {
        verifyScaleGateAndCache();
        verifyBilinearAndAtlasCrop();
        verifyAlphaEligibility();
        System.out.println("BitmapUpscalingSmoke: reconstruction, gating and caching passed");
    }
}
