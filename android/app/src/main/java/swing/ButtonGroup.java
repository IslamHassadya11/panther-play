package swing;

import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

/** Stands in for javax.swing.ButtonGroup on Android. */
public class ButtonGroup implements java.io.Serializable {
    protected List<AbstractButton> buttons = new ArrayList<>();
    private ButtonModel selection;

    public ButtonGroup() {
    }

    public void add(AbstractButton b) {
        if (b == null) {
            return;
        }
        buttons.add(b);
        if (b.isSelected()) {
            if (selection == null) {
                selection = b.getModel();
            } else {
                b.setSelected(false);
            }
        }
        b.getModel().setGroup(this);
    }

    public void remove(AbstractButton b) {
        if (b == null) {
            return;
        }
        buttons.remove(b);
        if (b.getModel() == selection) {
            selection = null;
        }
        b.getModel().setGroup(null);
    }

    public void clearSelection() {
        if (selection != null) {
            ButtonModel oldSelection = selection;
            selection = null;
            oldSelection.setSelected(false);
        }
    }

    public Enumeration<AbstractButton> getElements() {
        return java.util.Collections.enumeration(buttons);
    }

    public ButtonModel getSelection() {
        return selection;
    }

    public void setSelected(ButtonModel m, boolean b) {
        if (b && m != null && m != selection) {
            ButtonModel oldSelection = selection;
            selection = m;
            if (oldSelection != null) {
                oldSelection.setSelected(false);
            }
            m.setSelected(true);
        }
    }

    public boolean isSelected(ButtonModel m) {
        return (m == selection);
    }

    public int getButtonCount() {
        return buttons.size();
    }
}
