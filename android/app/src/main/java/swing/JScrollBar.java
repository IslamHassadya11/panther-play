package swing;

import awt.Adjustable;
import awt.Dimension;
import awt.event.AdjustmentEvent;
import awt.event.AdjustmentListener;
import swing.plaf.ScrollBarUI;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.JScrollBar on Android. */
public class JScrollBar extends JComponent implements Adjustable {
    protected BoundedRangeModel model;
    protected int orientation;
    protected int unitIncrement;
    protected int blockIncrement;
    private final CopyOnWriteArrayList<AdjustmentListener> adjustmentListeners = new CopyOnWriteArrayList<>();

    public JScrollBar(int orientation, int value, int extent, int min, int max) {
        this.unitIncrement = 1;
        this.blockIncrement = (extent == 0) ? 1 : extent;
        this.orientation = orientation;
        this.model = new DefaultBoundedRangeModel(value, extent, min, max);
        this.model.addChangeListener(e -> {
            fireAdjustmentValueChanged(AdjustmentEvent.ADJUSTMENT_VALUE_CHANGED, AdjustmentEvent.TRACK, getValue(),
                    model.getValueIsAdjusting());
            revalidate();
            repaint();
        });
        updateUI();
    }

    public JScrollBar(int orientation) {
        this(orientation, 0, 10, 0, 100);
    }

    public JScrollBar() {
        this(VERTICAL);
    }

    public void setUI(ScrollBarUI ui) {
        super.setUI(ui);
    }

    public ScrollBarUI getUI() {
        return (ScrollBarUI) ui;
    }

    @Override
    public void updateUI() {
        setUI((ScrollBarUI) UIManager.getUI(this));
    }

    @Override
    public String getUIClassID() {
        return "ScrollBarUI";
    }

    @Override
    public int getOrientation() {
        return orientation;
    }

    public void setOrientation(int orientation) {
        int old = this.orientation;
        this.orientation = orientation;
        firePropertyChange("orientation", old, orientation);
        revalidate();
        repaint();
    }

    public BoundedRangeModel getModel() {
        return model;
    }

    public void setModel(BoundedRangeModel newModel) {
        model = newModel;
        revalidate();
        repaint();
    }

    public int getUnitIncrement(int direction) {
        return unitIncrement;
    }

    @Override
    public void setUnitIncrement(int unitIncrement) {
        this.unitIncrement = unitIncrement;
    }

    @Override
    public int getUnitIncrement() {
        return unitIncrement;
    }

    public int getBlockIncrement(int direction) {
        return blockIncrement;
    }

    @Override
    public void setBlockIncrement(int blockIncrement) {
        this.blockIncrement = blockIncrement;
    }

    @Override
    public int getBlockIncrement() {
        return blockIncrement;
    }

    @Override
    public int getValue() {
        return getModel().getValue();
    }

    @Override
    public void setValue(int value) {
        getModel().setValue(value);
    }

    @Override
    public int getVisibleAmount() {
        return getModel().getExtent();
    }

    @Override
    public void setVisibleAmount(int extent) {
        getModel().setExtent(extent);
    }

    @Override
    public int getMinimum() {
        return getModel().getMinimum();
    }

    @Override
    public void setMinimum(int minimum) {
        getModel().setMinimum(minimum);
    }

    @Override
    public int getMaximum() {
        return getModel().getMaximum();
    }

    @Override
    public void setMaximum(int maximum) {
        getModel().setMaximum(maximum);
    }

    public boolean getValueIsAdjusting() {
        return getModel().getValueIsAdjusting();
    }

    public void setValueIsAdjusting(boolean b) {
        getModel().setValueIsAdjusting(b);
    }

    public void setValues(int newValue, int newExtent, int newMin, int newMax) {
        getModel().setRangeProperties(newValue, newExtent, newMin, newMax, getModel().getValueIsAdjusting());
    }

    @Override
    public void addAdjustmentListener(AdjustmentListener l) {
        if (l != null) {
            adjustmentListeners.add(l);
        }
    }

    @Override
    public void removeAdjustmentListener(AdjustmentListener l) {
        adjustmentListeners.remove(l);
    }

    public AdjustmentListener[] getAdjustmentListeners() {
        return adjustmentListeners.toArray(new AdjustmentListener[0]);
    }

    protected void fireAdjustmentValueChanged(int id, int type, int value) {
        fireAdjustmentValueChanged(id, type, value, getValueIsAdjusting());
    }

    private void fireAdjustmentValueChanged(int id, int type, int value, boolean isAdjusting) {
        AdjustmentEvent e = new AdjustmentEvent(this, id, type, value, isAdjusting);
        for (AdjustmentListener l : adjustmentListeners) {
            l.adjustmentValueChanged(e);
        }
    }

    @Override
    public Dimension getMinimumSize() {
        Dimension pref = getPreferredSize();
        if (orientation == VERTICAL) {
            return new Dimension(pref.width, 5);
        }
        return new Dimension(5, pref.height);
    }

    @Override
    public Dimension getMaximumSize() {
        Dimension pref = getPreferredSize();
        if (getOrientation() == VERTICAL) {
            return new Dimension(pref.width, Short.MAX_VALUE);
        }
        return new Dimension(Short.MAX_VALUE, pref.height);
    }

    @Override
    public void setEnabled(boolean x) {
        super.setEnabled(x);
        for (awt.Component child : getComponents()) {
            child.setEnabled(x);
        }
    }
}
