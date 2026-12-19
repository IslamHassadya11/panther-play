package awt;

import java.lang.reflect.InvocationTargetException;
import java.util.PriorityQueue;
import java.util.concurrent.CountDownLatch;
import java.util.function.BooleanSupplier;

/**
 * Stands in for java.awt.EventQueue on Android: the one thread that runs every task of the screens, as Swing's event
 * thread does. Tasks run in order; a task can wait for a later time (the timers). A modal window keeps the thread
 * running other tasks while it waits for the window to close, as in Swing.
 */
public class EventQueue {

    /** A task to run at a time. */
    public static final class Task implements Comparable<Task> {
        final long due;
        final long seq;
        final Runnable runnable;
        volatile boolean cancelled;

        Task(long due, long seq, Runnable runnable) {
            this.due = due;
            this.seq = seq;
            this.runnable = runnable;
        }

        @Override
        public int compareTo(Task o) {
            if (due != o.due) {
                return Long.compare(due, o.due);
            }
            return Long.compare(seq, o.seq);
        }

        public void cancel() {
            cancelled = true;
        }
    }

    private static final Object LOCK = new Object();
    private static final PriorityQueue<Task> TASKS = new PriorityQueue<>();
    private static long sequence;
    private static Thread thread;
    private static final EventQueue INSTANCE = new EventQueue();
    private static volatile Runnable afterTask = () -> { };

    public EventQueue() {
    }

    /** What runs after every task: the layout and the drawing of the screen when something changed. */
    static void setAfterTask(Runnable r) {
        afterTask = r;
    }

    static EventQueue instance() {
        return INSTANCE;
    }

    public static boolean isDispatchThread() {
        return Thread.currentThread() == thread;
    }

    public static void invokeLater(Runnable runnable) {
        post(runnable, 0);
    }

    public static void invokeAndWait(Runnable runnable) throws InterruptedException, InvocationTargetException {
        if (isDispatchThread()) {
            throw new Error("Cannot call invokeAndWait from the event dispatcher thread");
        }
        Throwable[] failure = new Throwable[1];
        CountDownLatch done = new CountDownLatch(1);
        post(() -> {
            try {
                runnable.run();
            } catch (Throwable t) {
                failure[0] = t;
            } finally {
                done.countDown();
            }
        }, 0);
        done.await();
        if (failure[0] != null) {
            throw new InvocationTargetException(failure[0]);
        }
    }

    /** Runs a task on the event thread after a delay; the task can be cancelled (used by Swing's timers). */
    public static Task schedule(Runnable runnable, long delayMillis) {
        return post(runnable, delayMillis);
    }

    static Task post(Runnable runnable, long delayMillis) {
        synchronized (LOCK) {
            Task t = new Task(System.nanoTime() + Math.max(0, delayMillis) * 1_000_000L, sequence++, runnable);
            TASKS.add(t);
            LOCK.notifyAll();
            if (thread == null) {
                thread = new Thread(() -> loop(() -> false), "AWT-EventQueue-0");
                thread.setDaemon(true);
                thread.start();
            }
            return t;
        }
    }

    /** Runs tasks until {@code until} is true (checked after every task). */
    static void loop(BooleanSupplier until) {
        while (!until.getAsBoolean()) {
            Task next;
            synchronized (LOCK) {
                next = TASKS.peek();
                long now = System.nanoTime();
                if (next == null || next.due > now) {
                    long waitNanos = next == null ? 50_000_000L : Math.min(50_000_000L, next.due - now);
                    try {
                        LOCK.wait(Math.max(1, waitNanos / 1_000_000L));
                    } catch (InterruptedException e) {
                        return;
                    }
                    continue;
                }
                TASKS.poll();
            }
            if (next.cancelled) {
                continue;
            }
            runSafely(next.runnable);
            runSafely(afterTask);
        }
    }

    /** Runs other tasks on the event thread until {@code done} is true: used while a modal window is open. */
    public static void waitOnEventThread(BooleanSupplier done) {
        loop(done);
    }

    private static void runSafely(Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            Thread.UncaughtExceptionHandler h = Thread.getDefaultUncaughtExceptionHandler();
            if (h != null) {
                h.uncaughtException(Thread.currentThread(), t);
            } else {
                t.printStackTrace();
            }
        }
    }

    /** Whether tasks are waiting to run now (used by the tests to wait until the screens are idle). */
    public static boolean isIdle() {
        synchronized (LOCK) {
            Task next = TASKS.peek();
            return next == null || next.due > System.nanoTime() + 1_000_000L;
        }
    }

    public static long getMostRecentEventTime() {
        return System.currentTimeMillis();
    }

    public static AWTEvent getCurrentEvent() {
        return null;
    }

    public void postEvent(AWTEvent theEvent) {
        invokeLater(() -> {
            if (theEvent.getSource() instanceof Component c) {
                c.dispatchEvent(theEvent);
            }
        });
    }
}
