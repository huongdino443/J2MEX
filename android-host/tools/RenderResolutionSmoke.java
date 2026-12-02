package com.mascotcapsule.micro3d.v3;

import com.mascotcapsule.micro3d.v3.Effect3D;
import com.mascotcapsule.micro3d.v3.Figure;
import com.mascotcapsule.micro3d.v3.FigureLayout;
import com.mascotcapsule.micro3d.v3.Micro3DModel;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.m3g.Appearance;
import javax.microedition.m3g.Camera;
import javax.microedition.m3g.Graphics3D;
import javax.microedition.m3g.PolygonMode;
import javax.microedition.m3g.TriangleStripArray;
import javax.microedition.m3g.Transform;
import javax.microedition.m3g.VertexArray;
import javax.microedition.m3g.VertexBuffer;
import org.recompile.mobile.MobilePlatform;
import org.recompile.mobile.PlatformImage;
import org.recompile.mobile.RenderResolution;

/** Exercises high-density software surfaces and both supported 3D renderers. */
public final class RenderResolutionSmoke {
    private static int checks;

    public static void main(String[] args) {
        RenderResolution.setEffectiveScale(2);
        MobilePlatform platform = new MobilePlatform(8, 6);
        check(platform.getRenderScale() == 2, "runtime scale was not installed");
        check(platform.getFramebufferWidth() == 16
                        && platform.getFramebufferHeight() == 12,
                "framebuffer dimensions did not scale");
        int[] frame = new int[16 * 12];
        platform.copyFrameTo(frame);
        check(frame.length == platform.getFramebufferWidth()
                        * platform.getFramebufferHeight(),
                "scaled framebuffer copy returned an unexpected size");

        PlatformImage copyTarget = new PlatformImage(4, 2, 2);
        Graphics copyGraphics = copyTarget.getGraphics();
        copyGraphics.drawRGB(new int[]{0xffff0000, 0xff00ff00}, 0, 2,
                0, 0, 2, 1, false);
        copyGraphics.copyArea(0, 0, 2, 1, 2, 0, Graphics.TOP | Graphics.LEFT);
        check(copyTarget.getPixel(2, 0) == 0xffff0000
                        && copyTarget.getPixel(3, 0) == 0xff00ff00,
                "high-density RGB drawing/copyArea changed logical pixels");

        PlatformImage m3gTarget = scaledTarget();
        renderM3g(m3gTarget);
        check((m3gTarget.getPixel(32, 32) & 0xffffff) == 0xff0000,
                "M3G did not render to the high-density target");

        PlatformImage micro3dTarget = scaledTarget();
        renderMicro3d(micro3dTarget);
        check(micro3dTarget.getPixel(32, 32) == 0xffff3344,
                "Micro3D did not render to the high-density target");

        RenderResolution.setEffectiveScale(1);
        MobilePlatform defaultPlatform = new MobilePlatform(8, 6);
        check(defaultPlatform.getFramebufferWidth() == 8
                        && defaultPlatform.getFramebufferHeight() == 6,
                "default resolution changed legacy framebuffer size");
        System.out.println("RenderResolutionSmoke: " + checks
                + " checks passed for 1x/2x framebuffer, M3G, and Micro3D");
    }

    private static PlatformImage scaledTarget() {
        PlatformImage target = new PlatformImage(64, 64, 2);
        target.setRenderingSurface(true);
        Graphics graphics = target.getGraphics();
        graphics.setColor(0x000000);
        graphics.fillRect(0, 0, 64, 64);
        return target;
    }

    private static void renderM3g(PlatformImage image) {
        Graphics3D renderer = new Graphics3D();
        Graphics target = image.getGraphics();
        Camera camera = new Camera();
        camera.setPerspective(90, 1, 0.1f, 100);
        Appearance appearance = new Appearance();
        PolygonMode polygon = new PolygonMode();
        polygon.setCulling(PolygonMode.CULL_NONE);
        appearance.setPolygonMode(polygon);
        VertexArray positions = new VertexArray(3, 3, VertexArray.SHORT);
        positions.set(0, 3, new short[]{-6, -6, -30, 6, -6, -30, 0, 6, -30});
        VertexBuffer vertices = new VertexBuffer();
        vertices.setPositions(positions, 0.1f, null);
        vertices.setDefaultColor(0xffff0000);
        renderer.bindTarget(target);
        renderer.setCamera(camera, new Transform());
        renderer.render(vertices, new TriangleStripArray(
                new int[]{0, 1, 2}, new int[]{3}), appearance, new Transform());
        renderer.releaseTarget();
    }

    private static void renderMicro3d(PlatformImage image) {
        Graphics target = image.getGraphics();
        com.mascotcapsule.micro3d.v3.Graphics3D renderer =
                new com.mascotcapsule.micro3d.v3.Graphics3D();
        FigureLayout layout = new FigureLayout();
        layout.setCenter(32, 32);
        layout.setParallelSize(64, 64);
        int[] vertices = {-20, -20, 0, 20, -20, 0, 0, 20, 0};
        Micro3DModel.Triangle triangle = new Micro3DModel.Triangle(
                0, 1, 2, -1, 0, 0, 0xffff3344, 0, 0, 0, 0, 0, 0);
        Figure figure = new Figure(new Micro3DModel(5, 0, 1, vertices,
                new Micro3DModel.Triangle[]{triangle}));
        renderer.bind(target);
        renderer.renderFigure(figure, 0, 0, layout, new Effect3D());
        renderer.flush();
        renderer.release(target);
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        checks++;
    }
}
