package swing;

import awt.EventQueue;
import awt.event.ActionEvent;
import awt.event.ActionListener;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.Timer on Android: its actions run on the event thread, as in Swing. */
public class Timer implements java.io.Serializable {
    private final CopyOnWriteArrayList<ActionListener> listeners = new CopyOnWriteArrayList<>();
    private int delay;
    private int initialDelay;
    private boolean repeats = true;
    private boolean coalesce = true;
    private String actionCommand;
    private volatile EventQueue.Task task;
    private volatile boolean running;
    private long nextDue;
    private int generation;

    public Timer(int delay, ActionListener listener) {
        this.delay = delay;
        this.initialDelay = delay;
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void addActionListener(ActionListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void removeActionListener(ActionListener listener) {
        listeners.remove(listener);
    }

    public ActionListener[] getActionListeners() {
        return listeners.toArray(new ActionListener[0]);
    }

    public static void setLogTimers(boolean flag) {
    }

    public static boolean getLogTimers() {
        return false;
    }

    public void setDelay(int delay) {
        if (delay < 0) {
            throw new IllegalArgumentException("Invalid delay: " + delay);
        }
        this.delay = delay;
    }

    public int getDelay() {
        return delay;
    }

    public void setInitialDelay(int initialDelay) {
        if (initialDelay < 0) {
            throw new IllegalArgumentException("Invalid initial delay: " + initialDelay);
        }
        this.initialDelay = initialDelay;
    }

    public int getInitialDelay() {
        return initialDelay;
    }

    public void setRepeats(boolean flag) {
        repeats = flag;
    }

    public boolean isRepeats() {
        return repeats;
    }

    public void setCoalesce(boolean flag) {
        coalesce = flag;
    }

    public boolean isCoalesce() {
        return coalesce;
    }

    public void setActionCommand(String command) {
        actionCommand = command;
    }

    public String getActionCommand() {
        return actionCommand;
    }

    public synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        generation++;
        nextDue = System.nanoTime() + initialDelay * 1_000_000L;
        schedule(initialDelay);
    }

    private void schedule(long millis) {
        EventQueue.Task old = task;
        if (old != null) {
            old.cancel();
        }
        task = EventQueue.schedule(this::fire, millis);
    }

    private void fire() {
        if (!running) {
            return;
        }
        if (!repeats) {
            running = false;
            task = null;
        }
        int gen = generation;
        ActionEvent e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, actionCommand, System.currentTimeMillis(), 0);
        for (ActionListener l : listeners) {
            if (!running && repeats) {
                break;
            }
            l.actionPerformed(e);
        }
        synchronized (this) {
            if (running && repeats && gen == generation) {
                long now = System.nanoTime();
                nextDue += Math.max(1, delay) * 1_000_000L;
                if (nextDue < now) {
                    nextDue = now + Math.max(1, delay) * 1_000_000L / 4;
                }
                schedule(Math.max(0, (nextDue - now) / 1_000_000L));
            }
        }
    }

    public boolean isRunning() {
        return running;
    }

    public synchronized void stop() {
        running = false;
        EventQueue.Task t = task;
        if (t != null) {
            t.cancel();
        }
        task = null;
    }

    public synchronized void restart() {
        stop();
        start();
    }
}
