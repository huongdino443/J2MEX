import java.io.File;
import java.net.URL;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import org.recompile.mobile.MIDletLoader;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;

/** Verifies queued paint notifications wake synchronized MIDlet game loops. */
public final class MIDletPaintNotifySmoke {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Pass the fixture JAR path");

        MobilePlatform platform = new MobilePlatform(24, 32);
        Mobile.setPlatform(platform);
        Display display = new Display();
        platform.setPainter(() -> { });
        Canvas.setFrameRateLimit(120);

        URL jar = new File(args[0]).toURI().toURL();
        MIDletLoader loader = new MIDletLoader(new URL[] { jar });
        Class<?> fixtureClass = Class.forName(
                "paintfixture.PaintNotifyCanvasFixture", true, loader);
        Canvas canvas = (Canvas) fixtureClass.newInstance();
        display.setCurrent(canvas);

        long repaintWait = (Long) fixtureClass
                .getMethod("waitAfterRepaint", long.class)
                .invoke(canvas, 500L);
        require(repaintWait < 500L,
                "queued paint should notify the waiting game loop; actual="
                        + repaintWait + "ms");
        for (int i = 1; i < 120; i++) {
            fixtureClass.getMethod("waitAfterRepaint", long.class)
                    .invoke(canvas, 500L);
        }
        int paints = fixtureClass.getField("paintCount").getInt(canvas);
        require(paints >= 120,
                "each queued game-loop repaint must eventually be painted; paints="
                        + paints);

        CountDownLatch enteringWait = new CountDownLatch(1);
        AtomicReference<Throwable> waiterFailure = new AtomicReference<>();
        Thread waiter = new Thread(() -> {
            try {
                fixtureClass.getMethod("waitForInputSignal", long.class,
                        CountDownLatch.class).invoke(canvas, 1000L, enteringWait);
            } catch (Exception error) {
                waiterFailure.set(error);
            }
        }, "paint-notify-input-smoke");
        waiter.start();
        require(enteringWait.await(500L, java.util.concurrent.TimeUnit.MILLISECONDS),
                "input waiter starts");
        fixtureClass.getMethod("signalFromInput").invoke(canvas);
        waiter.join(500L);
        require(!waiter.isAlive(),
                "notifications outside paint still wake a waiting game thread");
        require(waiterFailure.get() == null,
                "input waiter completes without error: " + waiterFailure.get());

        display.setCurrent(new javax.microedition.lcdui.Form("Ticker stop"));
        Canvas.setFrameRateLimit(0);
        System.out.println("MIDletPaintNotifySmoke passed; paint woke game loop in "
                + repaintWait + "ms, paints=" + paints
                + ", input notifications remain active");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
