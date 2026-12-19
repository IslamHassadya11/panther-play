package swing;

import swing.event.ChangeEvent;
import swing.event.ChangeListener;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.DefaultBoundedRangeModel on Android (Java's rules for the four numbers). */
public class DefaultBoundedRangeModel implements BoundedRangeModel, java.io.Serializable {
    private final CopyOnWriteArrayList<ChangeListener> listeners = new CopyOnWriteArrayList<>();
    private int value;
    private int extent;
    private int min;
    private int max = 100;
    private boolean isAdjusting;

    public DefaultBoundedRangeModel() {
    }

    public DefaultBoundedRangeModel(int value, int extent, int min, int max) {
        if ((max >= min) && (value >= min) && ((value + extent) >= value) && ((value + extent) <= max)) {
            this.value = value;
            this.extent = extent;
            this.min = min;
            this.max = max;
        } else {
            throw new IllegalArgumentException("invalid range properties");
        }
    }

    @Override
    public int getValue() {
        return value;
    }

    @Override
    public int getExtent() {
        return extent;
    }

    @Override
    public int getMinimum() {
        return min;
    }

    @Override
    public int getMaximum() {
        return max;
    }

    @Override
    public void setValue(int n) {
        n = Math.min(n, Integer.MAX_VALUE - extent);
        int newValue = Math.max(n, min);
        if (newValue + extent > max) {
            newValue = max - extent;
        }
        setRangeProperties(newValue, extent, min, max, isAdjusting);
    }

    @Override
    public void setExtent(int n) {
        int newExtent = Math.max(0, n);
        if (value + newExtent > max) {
            newExtent = max - value;
        }
        setRangeProperties(value, newExtent, min, max, isAdjusting);
    }

    @Override
    public void setMinimum(int n) {
        int newMax = Math.max(n, max);
        int newValue = Math.max(n, value);
        int newExtent = Math.min(newMax - newValue, extent);
        setRangeProperties(newValue, newExtent, n, newMax, isAdjusting);
    }

    @Override
    public void setMaximum(int n) {
        int newMin = Math.min(n, min);
        int newExtent = Math.min(n - newMin, extent);
        int newValue = Math.min(n - newExtent, value);
        setRangeProperties(newValue, newExtent, newMin, n, isAdjusting);
    }

    @Override
    public void setValueIsAdjusting(boolean b) {
        setRangeProperties(value, extent, min, max, b);
    }

    @Override
    public boolean getValueIsAdjusting() {
        return isAdjusting;
    }

    @Override
    public void setRangeProperties(int newValue, int newExtent, int newMin, int newMax, boolean adjusting) {
        if (newMin > newMax) {
            newMin = newMax;
        }
        if (newValue > newMax) {
            newMax = newValue;
        }
        if (newValue < newMin) {
            newMin = newValue;
        }
        if (((long) newExtent + (long) newValue) > newMax) {
            newExtent = newMax - newValue;
        }
        if (newExtent < 0) {
            newExtent = 0;
        }
        boolean isChange = (newValue != value) || (newExtent != extent) || (newMin != min) || (newMax != max)
                || (adjusting != isAdjusting);
        if (isChange) {
            value = newValue;
            extent = newExtent;
            min = newMin;
            max = newMax;
            isAdjusting = adjusting;
            fireStateChanged();
        }
    }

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
