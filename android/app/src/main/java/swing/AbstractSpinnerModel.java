package swing;

import swing.event.ChangeEvent;
import swing.event.ChangeListener;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.AbstractSpinnerModel on Android. */
public abstract class AbstractSpinnerModel implements SpinnerModel, java.io.Serializable {
    private final CopyOnWriteArrayList<ChangeListener> listeners = new CopyOnWriteArrayList<>();

    @Override
    public void addChangeListener(ChangeListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    @Override
    public void removeChangeListener(ChangeListener l) {
        listeners.remove(l);
    }

    public ChangeListener[] getChangeListeners() {
        return listeners.toArray(new ChangeListener[0]);
    }

    protected void fireStateChanged() {
        ChangeEvent e = new ChangeEvent(this);
        for (ChangeListener l : listeners) {
            l.stateChanged(e);
        }
    }
}
