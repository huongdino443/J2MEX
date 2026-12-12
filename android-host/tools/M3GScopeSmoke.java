package javax.microedition.m3g;

import javax.microedition.lcdui.Image;

/** Verifies M3G camera, node, and immediate-mode scope visibility. */
public final class M3GScopeSmoke {
    private static int checks;

    public static void main(String[] args) {
        check(renderNodePixels(scopedMesh(0), -1) == 0,
                "A mesh with scope 0 rendered for the default camera scope");
        check(renderNodePixels(scopedMesh(1), -1) > 0,
                "A nonzero node scope did not render for the default camera scope");
        Mesh toggled = scopedMesh(0);
        check(renderNodePixels(toggled, -1) == 0,
                "A scope-0 mesh was visible before being enabled");
        toggled.setScope(-1);
        check(renderNodePixels(toggled, -1) > 0,
                "A mesh did not become visible when its scope was enabled");
        toggled.setScope(0);
        check(renderNodePixels(toggled, -1) == 0,
                "A mesh remained visible after its scope was disabled");
        check(renderNodePixels(scopedMesh(2), 1) == 0,
                "A node outside the camera scope was rendered");
        check(renderNodePixels(scopedMesh(3), 1) > 0,
                "A node sharing one camera scope bit did not render");

        Group scopedGroup = new Group();
        scopedGroup.setScope(0);
        scopedGroup.addChild(scopedMesh(1));
        check(renderNodePixels(scopedGroup, -1) > 0,
                "A Group scope was incorrectly inherited by its child");

        check(renderDirect(-1, true, -1) > 0,
                "The four-argument immediate render did not use default scope -1");
        check(renderDirect(0, false, -1) == 0,
                "Immediate geometry with scope 0 rendered");
        check(renderDirect(2, false, 1) == 0,
                "Immediate geometry outside the camera scope rendered");
        check(renderDirect(3, false, 1) > 0,
                "Immediate geometry sharing one camera scope bit did not render");

        System.out.println("M3GScopeSmoke: " + checks
                + " checks passed; camera scope filters nodes and immediate geometry");
    }

    private static Mesh scopedMesh(int scope) {
        VertexArray positions = new VertexArray(3, 3, VertexArray.SHORT);
        positions.set(0, 3, new short[]{-1, -1, 0, 1, -1, 0, 0, 1, 0});
        VertexBuffer vertices = new VertexBuffer();
        vertices.setPositions(positions, 0.3f, null);

        Appearance appearance = new Appearance();
        PolygonMode polygon = new PolygonMode();
        polygon.setCulling(PolygonMode.CULL_NONE);
        appearance.setPolygonMode(polygon);
        Material material = new Material();
        material.setColor(Material.DIFFUSE, 0xff40a0ff);
        appearance.setMaterial(material);

        Mesh mesh = new Mesh(vertices, new TriangleStripArray(0, new int[]{3}), appearance);
        mesh.setScope(scope);
        return mesh;
    }

    private static int renderNodePixels(Node node, int cameraScope) {
        Image target = Image.createImage(64, 64);
        Graphics3D graphics = new Graphics3D();
        graphics.bindTarget(target.getGraphics(), true, Graphics3D.OVERWRITE);
        graphics.setViewport(0, 0, 64, 64);
        Camera camera = camera(cameraScope);
        Transform cameraWorld = new Transform();
        cameraWorld.postTranslate(0, 0, 4);
        graphics.setCamera(camera, cameraWorld);
        Background background = new Background();
        background.setColor(0xff000000);
        graphics.clear(background);
        graphics.render(node, new Transform());
        graphics.releaseTarget();
        return countNonBlackPixels(target);
    }

    private static int renderDirect(int renderScope, boolean useDefaultOverload, int cameraScope) {
        Mesh mesh = scopedMesh(-1);
        Image target = Image.createImage(64, 64);
        Graphics3D graphics = new Graphics3D();
        graphics.bindTarget(target.getGraphics(), true, Graphics3D.OVERWRITE);
        graphics.setViewport(0, 0, 64, 64);
        Camera camera = camera(cameraScope);
        Transform cameraWorld = new Transform();
        cameraWorld.postTranslate(0, 0, 4);
        graphics.setCamera(camera, cameraWorld);
        Background background = new Background();
        background.setColor(0xff000000);
        graphics.clear(background);
        if (useDefaultOverload) {
            graphics.render(mesh.getVertexBuffer(), mesh.getIndexBuffer(0),
                    mesh.getAppearance(0), new Transform());
        } else {
            graphics.render(mesh.getVertexBuffer(), mesh.getIndexBuffer(0),
                    mesh.getAppearance(0), new Transform(), renderScope);
        }
        graphics.releaseTarget();
        return countNonBlackPixels(target);
    }

    private static Camera camera(int scope) {
        Camera camera = new Camera();
        camera.setScope(scope);
        camera.setPerspective(45, 1, 0.1f, 20);
        return camera;
    }

    private static int countNonBlackPixels(Image image) {
        int[] pixels = new int[64 * 64];
        image.getRGB(pixels, 0, 64, 0, 0, 64, 64);
        int count = 0;
        for (int pixel : pixels) {
            if ((pixel & 0x00ffffff) != 0) count++;
        }
        return count;
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        checks++;
    }
}
