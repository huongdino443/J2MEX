import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Startup methods may be inherited from a JAR-local MIDlet base class. */
public class BaseStartupMidlet implements Runnable {
    public final CountDownLatch runEntered = new CountDownLatch(1);
    public final CountDownLatch releaseRun = new CountDownLatch(1);
    public final CountDownLatch runFinished = new CountDownLatch(1);
    public volatile Thread runThread;

    public void startApp() {
        new Thread(this).run();
    }

    public void runInlineOutsideStartup() {
        new Thread(this).run();
    }

    public void run() {
        runThread = Thread.currentThread();
        runEntered.countDown();
        try {
            releaseRun.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } finally {
            runFinished.countDown();
        }
    }
}
