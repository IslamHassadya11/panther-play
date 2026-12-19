package swing;

/** Stands in for javax.swing.JToggleButton on Android. */
public class JToggleButton extends AbstractButton {
    public JToggleButton() {
        this(null, null, false);
    }

    public JToggleButton(Icon icon) {
        this(null, icon, false);
    }

    public JToggleButton(Icon icon, boolean selected) {
        this(null, icon, selected);
    }

    public JToggleButton(String text) {
        this(text, null, false);
    }

    public JToggleButton(String text, boolean selected) {
        this(text, null, selected);
    }

    public JToggleButton(Action a) {
        this();
        setAction(a);
    }

    public JToggleButton(String text, Icon icon) {
        this(text, icon, false);
    }

    public JToggleButton(String text, Icon icon, boolean selected) {
        setModel(new ToggleButtonModel());
        model.setSelected(selected);
        init(text, icon);
    }

    @Override
    String prefix() {
        return "ToggleButton";
    }

    @Override
    public String getUIClassID() {
        return "ToggleButtonUI";
    }

    /** Stands in for javax.swing.JToggleButton.ToggleButtonModel on Android. */
    public static class ToggleButtonModel extends DefaultButtonModel {
        public ToggleButtonModel() {
        }

        @Override
        public boolean isSelected() {
            return (stateMask & SELECTED) != 0;
        }

        @Override
        public void setSelected(boolean b) {
            ButtonGroup g = getGroup();
            if (g != null) {
                g.setSelected(this, b);
                b = g.isSelected(this);
            }
            if (isSelected() == b) {
                return;
            }
            if (b) {
                stateMask |= SELECTED;
            } else {
                stateMask &= ~SELECTED;
            }
            fireStateChanged();
            fireItemStateChanged(new awt.event.ItemEvent(this, awt.event.ItemEvent.ITEM_STATE_CHANGED, this,
                    this.isSelected() ? awt.event.ItemEvent.SELECTED : awt.event.ItemEvent.DESELECTED));
        }

        @Override
        public void setPressed(boolean b) {
            if ((isPressed() == b) || !isEnabled()) {
                return;
            }
            if (!b && isArmed()) {
                setSelected(!this.isSelected());
            }
            if (b) {
                stateMask |= PRESSED;
            } else {
                stateMask &= ~PRESSED;
            }
            fireStateChanged();
            if (!isPressed() && isArmed()) {
                fireActionPerformed(new awt.event.ActionEvent(this, awt.event.ActionEvent.ACTION_PERFORMED,
                        getActionCommand(), System.currentTimeMillis(), 0));
            }
        }
    }
}
