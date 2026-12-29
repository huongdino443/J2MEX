import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;

/** Ensures the initial Canvas paint cannot race MIDlet.startApp initialization. */
public final class MIDletStartupPaintBarrierSmoke {
    private static final class ProbeCanvas extends Canvas {
        final AtomicInteger paints = new AtomicInteger();
        final CountDownLatch firstPaint = new CountDownLatch(1);

        protected void paint(Graphics graphics) {
            paints.incrementAndGet();
            firstPaint.countDown();
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        MobilePlatform platform = new MobilePlatform(24, 32);
        Mobile.setPlatform(platform);
        Display display = new Display();
        ProbeCanvas deferred = new ProbeCanvas();

        display.beginMIDletStartup();
        display.setCurrent(deferred);
        Thread.sleep(80);
        require(deferred.paints.get() == 0,
                "initial Canvas paint waits until startApp returns");
        display.endMIDletStartup();
        require(deferred.firstPaint.await(2, TimeUnit.SECONDS),
                "deferred Canvas paint resumes after startApp returns");
        require(deferred.paints.get() == 1,
                "deferred initial paint is delivered once");

        ProbeCanvas synchronous = new ProbeCanvas();
        display.beginMIDletStartup();
        display.setCurrent(synchronous);
        synchronous.serviceRepaints();
        require(synchronous.paints.get() == 1,
                "serviceRepaints remains synchronous on the startup thread");
        display.endMIDletStartup();

        System.out.println("MIDletStartupPaintBarrierSmoke: 4 checks passed");
    }
}
