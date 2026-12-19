package swing;

import awt.event.ActionListener;
import awt.event.ItemListener;
import swing.event.ChangeListener;

/** Stands in for javax.swing.ButtonModel on Android. */
public interface ButtonModel {
    boolean isArmed();

    boolean isSelected();

    boolean isEnabled();

    boolean isPressed();

    boolean isRollover();

    void setArmed(boolean b);

    void setSelected(boolean b);

    void setEnabled(boolean b);

    void setPressed(boolean b);

    void setRollover(boolean b);

    void setMnemonic(int key);

    int getMnemonic();

    void setActionCommand(String s);

    String getActionCommand();

    void setGroup(ButtonGroup group);

    default ButtonGroup getGroup() {
        return null;
    }

    void addActionListener(ActionListener l);

    void removeActionListener(ActionListener l);

    void addItemListener(ItemListener l);

    void removeItemListener(ItemListener l);

    void addChangeListener(ChangeListener l);

    void removeChangeListener(ChangeListener l);

    Object[] getSelectedObjects();
}
