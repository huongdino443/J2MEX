import java.io.File;
import java.net.URL;
import java.util.jar.JarFile;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;

import com.vodafone.v10.graphics.j3d.ActionTable;
import com.vodafone.v10.graphics.j3d.AffineTrans;
import com.vodafone.v10.graphics.j3d.Effect3D;
import com.vodafone.v10.graphics.j3d.Figure;
import com.vodafone.v10.graphics.j3d.FigureLayout;
import com.vodafone.v10.graphics.j3d.Graphics3D;
import com.vodafone.v10.graphics.j3d.Light;
import com.vodafone.v10.graphics.j3d.Texture;
import com.vodafone.v10.graphics.j3d.Vector3D;
import com.vodafone.v10.system.device.DeviceControl;
import javax.microedition.lcdui.Graphics;
import org.recompile.mobile.MIDletLoader;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;
import org.recompile.mobile.PlatformImage;

/** Launches the game's canvas and renders one real VSCL model from its JAR. */
public final class VodafoneV10CompatibilitySmoke {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: VodafoneV10CompatibilitySmoke game.jar");
        }
        File gameFile = new File(args[0]).getCanonicalFile();
        URL gameUrl = gameFile.toURI().toURL();
        try (JarFile ignored = new JarFile(gameFile)) {
            MobilePlatform platform = new MobilePlatform(176, 208);
            MIDletLoader loader = new MIDletLoader(new URL[]{gameUrl});
            platform.loader = loader;
            Mobile.setPlatform(platform);

            startGameAndStopItsLoop(loader);
            DeviceControl control = DeviceControl.getDefaultDeviceControl();
            if (control == null || control.setDeviceActive(5, true)
                    || control.getDeviceState(3) != 0) {
                throw new AssertionError("Unsupported device controls were not handled safely");
            }
            verifyRealFigureRendering();
            loader.close();
        }
        System.out.println("VodafoneV10CompatibilitySmoke: game canvas and VSCL rendering passed");
    }

    private static void startGameAndStopItsLoop(MIDletLoader loader) throws Exception {
        Class<?> appClass = loader.loadClass("BoxingApp");
        Object app = appClass.getConstructor().newInstance();
        Field appReference = appClass.getField("app");
        appReference.set(null, app);

        appClass.getMethod("startApp").invoke(app);
        Thread gameThread = (Thread) appClass.getField("thread").get(null);
        if (gameThread == null || !gameThread.isAlive()) {
            throw new AssertionError("MIDlet did not start its game loop");
        }
        gameThread.interrupt();
        gameThread.join(2000);
        if (gameThread.isAlive()) {
            throw new AssertionError("MIDlet game loop did not stop after interruption");
        }
    }

    private static void verifyRealFigureRendering() throws Exception {
        Figure figure = new Figure("3d/c4pc.mbac");
        ActionTable actions = new ActionTable("3d/c4motion.mtra");
        Texture texture = new Texture("3d/c4texture.bmp", true);
        figure.setTexture(texture);
        figure.setPosture(actions, 0, 0);

        AffineTrans camera = new AffineTrans();
        camera.setViewTrans(new Vector3D(-16, 20, 40),
                new Vector3D(-16, -300, -2048), new Vector3D(0, 4096, 0));
        FigureLayout layout = new FigureLayout();
        layout.setAffineTrans(camera);
        layout.setCenter(88, 92);
        layout.setScale(1738, 1738);

        Light light = new Light();
        light.setAmbIntensity(2500);
        light.setDirIntensity(3500);
        light.setDirection(new Vector3D(-16, -20, 0));
        Effect3D effect = new Effect3D();
        effect.setSemiTransparentEnabled(true);
        effect.setShading(0);
        effect.setLight(light);

        PlatformImage image = new PlatformImage(176, 208);
        Graphics graphics = image.getGraphics();
        if (!(graphics instanceof Graphics3D)) {
            throw new AssertionError("MIDP Graphics does not expose the VSCL Graphics3D interface");
        }
        graphics.setColor(0, 0, 0);
        graphics.fillRect(0, 0, 176, 208);
        ((Graphics3D) graphics).drawFigure(figure, 0, 0, layout, effect);

        BufferedImage canvas = image.getCanvas();
        int changedPixels = 0;
        for (int y = 0; y < canvas.getHeight(); y++) {
            for (int x = 0; x < canvas.getWidth(); x++) {
                if ((canvas.getRGB(x, y) & 0x00ffffff) != 0) changedPixels++;
            }
        }
        if (changedPixels < 100) {
            throw new AssertionError("VSCL figure rendered too few pixels: " + changedPixels);
        }
    }
}
