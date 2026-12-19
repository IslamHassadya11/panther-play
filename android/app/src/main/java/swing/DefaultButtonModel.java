package swing;

import awt.event.ActionEvent;
import awt.event.ActionListener;
import awt.event.ItemEvent;
import awt.event.ItemListener;
import swing.event.ChangeEvent;
import swing.event.ChangeListener;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.DefaultButtonModel on Android. */
public class DefaultButtonModel implements ButtonModel, java.io.Serializable {
    public static final int ARMED = 1;
    public static final int SELECTED = 1 << 1;
    public static final int PRESSED = 1 << 2;
    public static final int ENABLED = 1 << 3;
    public static final int ROLLOVER = 1 << 4;
    protected int stateMask;
    protected String actionCommand;
    protected ButtonGroup group;
    protected int mnemonic;
    protected transient ChangeEvent changeEvent;
    private final CopyOnWriteArrayList<ChangeListener> changeListeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<ActionListener> actionListeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<ItemListener> itemListeners = new CopyOnWriteArrayList<>();

    public DefaultButtonModel() {
        stateMask = ENABLED;
    }

    @Override
    public void setActionCommand(String actionCommand) {
        this.actionCommand = actionCommand;
    }

    @Override
    public String getActionCommand() {
        return actionCommand;
    }

    @Override
    public boolean isArmed() {
        return (stateMask & ARMED) != 0;
    }

    @Override
    public boolean isSelected() {
        return (stateMask & SELECTED) != 0;
    }

    @Override
    public boolean isEnabled() {
        return (stateMask & ENABLED) != 0;
    }

    @Override
    public boolean isPressed() {
        return (stateMask & PRESSED) != 0;
    }

    @Override
    public boolean isRollover() {
        return (stateMask & ROLLOVER) != 0;
    }

    @Override
    public void setArmed(boolean b) {
        if (isArmed() == b || !isEnabled()) {
            return;
        }
        stateMask = b ? stateMask | ARMED : stateMask & ~ARMED;
        fireStateChanged();
    }

    @Override
    public void setEnabled(boolean b) {
        if (isEnabled() == b) {
            return;
        }
        if (b) {
            stateMask |= ENABLED;
        } else {
            stateMask &= ~ENABLED;
            stateMask &= ~ARMED;
            stateMask &= ~PRESSED;
        }
        fireStateChanged();
    }

    @Override
    public void setSelected(boolean b) {
        if (this.isSelected() == b) {
            return;
        }
        stateMask = b ? stateMask | SELECTED : stateMask & ~SELECTED;
        fireItemStateChanged(new ItemEvent(this, ItemEvent.ITEM_STATE_CHANGED, this,
                b ? ItemEvent.SELECTED : ItemEvent.DESELECTED));
        fireStateChanged();
    }

    @Override
    public void setPressed(boolean b) {
        if ((isPressed() == b) || !isEnabled()) {
            return;
        }
        stateMask = b ? stateMask | PRESSED : stateMask & ~PRESSED;
        if (!isPressed() && isArmed()) {
            fireActionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, getActionCommand(),
                    System.currentTimeMillis(), 0));
        }
        fireStateChanged();
    }

    @Override
    public void setRollover(boolean b) {
        if ((isRollover() == b) || !isEnabled()) {
            return;
        }
        stateMask = b ? stateMask | ROLLOVER : stateMask & ~ROLLOVER;
        fireStateChanged();
    }

    @Override
    public void setMnemonic(int key) {
        mnemonic = key;
        fireStateChanged();
    }

    @Override
    public int getMnemonic() {
        return mnemonic;
    }

    @Override
    public void addChangeListener(ChangeListener l) {
        if (l != null) {
            changeListeners.add(l);
        }
    }

    @Override
    public void removeChangeListener(ChangeListener l) {
        changeListeners.remove(l);
    }

    public ChangeListener[] getChangeListeners() {
        return changeListeners.toArray(new ChangeListener[0]);
    }

    protected void fireStateChanged() {
        if (changeEvent == null) {
            changeEvent = new ChangeEvent(this);
        }
        for (ChangeListener l : changeListeners) {
            l.stateChanged(changeEvent);
        }
    }

    @Override
    public void addActionListener(ActionListener l) {
        if (l != null) {
            actionListeners.add(l);
        }
    }

    @Override
    public void removeActionListener(ActionListener l) {
        actionListeners.remove(l);
    }

    public ActionListener[] getActionListeners() {
        return actionListeners.toArray(new ActionListener[0]);
    }

    protected void fireActionPerformed(ActionEvent e) {
        for (ActionListener l : actionListeners) {
            l.actionPerformed(e);
        }
    }

    @Override
    public void addItemListener(ItemListener l) {
        if (l != null) {
            itemListeners.add(l);
        }
    }

    @Override
    public void removeItemListener(ItemListener l) {
        itemListeners.remove(l);
    }

    public ItemListener[] getItemListeners() {
        return itemListeners.toArray(new ItemListener[0]);
    }

    protected void fireItemStateChanged(ItemEvent e) {
        for (ItemListener l : itemListeners) {
            l.itemStateChanged(e);
        }
    }

    @Override
    public Object[] getSelectedObjects() {
        return null;
    }

    @Override
    public void setGroup(ButtonGroup group) {
        this.group = group;
    }

    @Override
    public ButtonGroup getGroup() {
        return group;
    }
}
