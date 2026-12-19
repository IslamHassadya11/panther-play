package swing;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RunnableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Stands in for javax.swing.SwingWorker on Android. */
public abstract class SwingWorker<T, V> implements RunnableFuture<T> {
    public enum StateValue { PENDING, STARTED, DONE }

    private static final ExecutorService POOL = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "SwingWorker");
        t.setDaemon(true);
        return t;
    });
    private final FutureTask<T> future;
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private volatile StateValue state = StateValue.PENDING;
    private volatile int progress;
    private final List<V> chunks = new ArrayList<>();

    public SwingWorker() {
        future = new FutureTask<>(() -> {
            setState(StateValue.STARTED);
            return doInBackground();
        }) {
            @Override
            protected void done() {
                SwingUtilities.invokeLater(() -> {
                    SwingWorker.this.done();
                    setState(StateValue.DONE);
                });
            }
        };
    }

    protected abstract T doInBackground() throws Exception;

    @Override
    public final void run() {
        future.run();
    }

    @SafeVarargs
    protected final void publish(V... values) {
        synchronized (chunks) {
            boolean first = chunks.isEmpty();
            java.util.Collections.addAll(chunks, values);
            if (first) {
                SwingUtilities.invokeLater(() -> {
                    List<V> out;
                    synchronized (chunks) {
                        out = new ArrayList<>(chunks);
                        chunks.clear();
                    }
                    process(out);
                });
            }
        }
    }

    protected void process(List<V> chunks) {
    }

    protected void done() {
    }

    protected final void setProgress(int progress) {
        int old = this.progress;
        this.progress = progress;
        SwingUtilities.invokeLater(() -> changes.firePropertyChange("progress", old, progress));
    }

    public final int getProgress() {
        return progress;
    }

    public final void execute() {
        POOL.execute(this);
    }

    @Override
    public final boolean cancel(boolean mayInterruptIfRunning) {
        return future.cancel(mayInterruptIfRunning);
    }

    @Override
    public final boolean isCancelled() {
        return future.isCancelled();
    }

    @Override
    public final boolean isDone() {
        return future.isDone();
    }

    @Override
    public final T get() throws InterruptedException, ExecutionException {
        return future.get();
    }

    @Override
    public final T get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
        return future.get(timeout, unit);
    }

    public final void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public final void removePropertyChangeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    public final void firePropertyChange(String propertyName, Object oldValue, Object newValue) {
        changes.firePropertyChange(propertyName, oldValue, newValue);
    }

    public final PropertyChangeSupport getPropertyChangeSupport() {
        return changes;
    }

    public final StateValue getState() {
        return isDone() ? StateValue.DONE : state;
    }

    private void setState(StateValue s) {
        StateValue old = state;
        state = s;
        changes.firePropertyChange("state", old, s);
    }
}
