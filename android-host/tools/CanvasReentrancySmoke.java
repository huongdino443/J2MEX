import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javax.microedition.lcdui.*;
import org.recompile.mobile.*;

/** Bounded reproduction of a lazy player initializer requesting repaint. */
public final class CanvasReentrancySmoke {
    private static int checks;
    private static class ReentrantCanvas extends Canvas {
        int depth, maxDepth, constructions, paints;
        boolean initialized;
        final CountDownLatch deferred = new CountDownLatch(1);
        protected synchronized void paint(Graphics g) {
            depth++;
            maxDepth = Math.max(maxDepth, depth);
            paints++;
            try {
                if (!initialized) {
                    constructions++;
                    // Bound the old failure instead of exhausting JVM stacks/threads.
                    if (constructions < 8) {
                        repaint();
                        repaint(1, 1, 2, 2);
                        serviceRepaints();
                    }
                    initialized = true;
                }
                g.setColor(0x123456);
                g.fillRect(0, 0, getWidth(), getHeight());
                if (paints > 1) deferred.countDown();
            } finally { depth--; }
        }
    }
    private static class WaitWakeCanvas extends Canvas {
        protected synchronized void paint(Graphics graphics) {
            notifyAll();
        }
        long repaintThenWait() throws InterruptedException {
            synchronized (this) {
                long started = System.nanoTime();
                repaint();
                wait(200L);
                return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
            }
        }
    }
    private static class ApplicationLockCanvas extends Canvas {
        final Object applicationLock;
        final CountDownLatch painted = new CountDownLatch(1);
        ApplicationLockCanvas(Object applicationLock) {
            this.applicationLock = applicationLock;
        }
        protected void paint(Graphics graphics) {
            synchronized (applicationLock) {
                graphics.setColor(0x234567);
                graphics.fillRect(0, 0, getWidth(), getHeight());
                painted.countDown();
            }
        }
    }
    public static void main(String[] args) throws Exception {
        MobilePlatform platform = new MobilePlatform(24, 32);
        Mobile.setPlatform(platform);
        Display display = new Display();
        AtomicInteger frames = new AtomicInteger();
        platform.setPainter(frames::incrementAndGet);
        ReentrantCanvas canvas = new ReentrantCanvas();
        display.setCurrent(canvas);
        require(canvas.maxDepth == 1, "paint must not recurse; depth=" + canvas.maxDepth);
        require(canvas.constructions == 1, "lazy player must initialize only once");
        require(canvas.deferred.await(2, TimeUnit.SECONDS), "nested repaint delivered later");
        require(canvas.maxDepth == 1, "deferred partial/full repaint stays nonrecursive");
        require(frames.get() > 0, "visible frames published");
        require(canvas.paints > 1, "initial repaint scheduling remains asynchronous");
        require((platform.getLCD().getRGB(0, 0) & 0xffffff) == 0x123456, "pixel path unchanged");
        WaitWakeCanvas waitWakeCanvas = new WaitWakeCanvas();
        display.setCurrent(waitWakeCanvas);
        long wakeDelayMs = waitWakeCanvas.repaintThenWait();
        require(wakeDelayMs < 150L,
                "asynchronous paint wakes a game thread waiting on its Canvas monitor; delay="
                        + wakeDelayMs + "ms");
        display.setCurrent(canvas);
        CountDownLatch serialService = new CountDownLatch(1);
        AtomicReference<Throwable> serialFailure = new AtomicReference<>();
        display.callSerially(() -> {
            try {
                int beforeSerialPaint = canvas.paints;
                canvas.repaint();
                canvas.serviceRepaints();
                if (canvas.paints != beforeSerialPaint + 1)
                    throw new AssertionError("serial serviceRepaints did not finish its frame");
            } catch (Throwable error) {
                serialFailure.set(error);
            } finally {
                serialService.countDown();
            }
        });
        require(serialService.await(2, TimeUnit.SECONDS),
                "serviceRepaints from the Display serial callback must not deadlock");
        require(serialFailure.get() == null,
                "serial serviceRepaints completes normally: " + serialFailure.get());
        int before = canvas.paints;
        canvas.repaint();
        canvas.serviceRepaints();
        require(canvas.paints == before + 1, "ordinary repaint remains synchronous");
        before = canvas.paints;
        canvas.repaint(1, 1, 2, 2);
        canvas.serviceRepaints();
        require(canvas.paints == before + 1, "regional repaint completes before serviceRepaints returns");
        int publishedBeforeService = frames.get();
        canvas.serviceRepaints();
        require(frames.get() == publishedBeforeService,
                "serviceRepaints must not duplicate an already completed repaint");
        display.setCurrent(new Form("Form return"));
        before = frames.get();
        canvas.repaint();
        canvas.repaint(0, 0, 4, 4);
        canvas.serviceRepaints();
        require(frames.get() == before, "hidden Canvas cannot publish");
        require(display.getCurrent() != canvas, "deferred repaint cannot reactivate hidden Canvas");

        Object applicationLock = new Object();
        ApplicationLockCanvas lockCanvas = new ApplicationLockCanvas(applicationLock);
        CountDownLatch setCurrentReturned = new CountDownLatch(1);
        AtomicReference<Throwable> setCurrentFailure = new AtomicReference<>();
        Thread commandCallback = new Thread(() -> {
            synchronized (applicationLock) {
                try {
                    display.setCurrent(lockCanvas);
                } catch (Throwable error) {
                    setCurrentFailure.set(error);
                } finally {
                    setCurrentReturned.countDown();
                }
            }
        }, "Canvas-setCurrent-lock-test");
        commandCallback.setDaemon(true);
        commandCallback.start();
        require(setCurrentReturned.await(1, TimeUnit.SECONDS),
                "Form-to-Canvas must return while a game callback holds a lock needed by paint");
        require(setCurrentFailure.get() == null,
                "setCurrent with a held application lock completes normally: "
                        + setCurrentFailure.get());
        require(lockCanvas.painted.await(2, TimeUnit.SECONDS),
                "queued Canvas paint runs after the game callback releases its lock");

        display.setCurrent(canvas);
        Canvas.setFrameRateLimit(60);
        canvas.repaint();
        long secondFrameStarted = System.nanoTime();
        canvas.repaint();
        long pacedIntervalNanos = System.nanoTime() - secondFrameStarted;
        require(pacedIntervalNanos >= 12_000_000L,
                "Android frame pacing must limit rapid repaints to at most 60 fps; interval="
                        + pacedIntervalNanos + "ns");
        Canvas.setFrameRateLimit(0);
        System.out.println("CanvasReentrancySmoke: " + checks
                + " checks passed; asynchronous repaint, repaint pacing, no duplicate "
                + "serviceRepaints publish, lock-safe screen return, bounded lazy initialization, "
                + "pixels and visibility");
    }
    private static void require(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
}
