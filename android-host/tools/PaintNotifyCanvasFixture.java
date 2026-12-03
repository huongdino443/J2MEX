package paintfixture;

import java.util.concurrent.CountDownLatch;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;

/** Models a timed game loop whose synchronized paint method signals its Canvas. */
public final class PaintNotifyCanvasFixture extends Canvas {
    public int paintCount;

    public PaintNotifyCanvasFixture() { }

    protected synchronized void paint(Graphics graphics) {
        paintCount++;
        notifyAll();
    }

    public synchronized long waitAfterRepaint(long timeoutMillis)
            throws InterruptedException {
        long started = System.nanoTime();
        repaint();
        wait(timeoutMillis);
        return (System.nanoTime() - started) / 1_000_000L;
    }

    public synchronized long waitForInputSignal(
            long timeoutMillis, CountDownLatch enteringWait)
            throws InterruptedException {
        long started = System.nanoTime();
        enteringWait.countDown();
        wait(timeoutMillis);
        return (System.nanoTime() - started) / 1_000_000L;
    }

    public synchronized void signalFromInput() {
        notifyAll();
    }
}
