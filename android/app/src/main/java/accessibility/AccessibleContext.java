package accessibility;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Stands in for javax.accessibility.AccessibleContext on Android: the name and role read aloud for a control. */
public class AccessibleContext {
    public static final String ACCESSIBLE_NAME_PROPERTY = "AccessibleName";
    public static final String ACCESSIBLE_DESCRIPTION_PROPERTY = "AccessibleDescription";
    public static final String ACCESSIBLE_STATE_PROPERTY = "AccessibleState";
    public static final String ACCESSIBLE_VALUE_PROPERTY = "AccessibleValue";
    protected String accessibleName;
    protected String accessibleDescription;
    protected Accessible accessibleParent;
    private final Object owner;
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);

    public AccessibleContext(Object owner) {
        this.owner = owner;
    }

    protected AccessibleContext() {
        this(null);
    }

    public String getAccessibleName() {
        if (accessibleName != null) {
            return accessibleName;
        }
        if (owner instanceof swing.JLabel l) {
            return l.getText();
        }
        if (owner instanceof swing.AbstractButton b) {
            return b.getText();
        }
        return null;
    }

    public void setAccessibleName(String s) {
        String old = accessibleName;
        accessibleName = s;
        changes.firePropertyChange(ACCESSIBLE_NAME_PROPERTY, old, s);
    }

    public String getAccessibleDescription() {
        if (accessibleDescription != null) {
            return accessibleDescription;
        }
        if (owner instanceof swing.JComponent c) {
            return c.getToolTipText();
        }
        return null;
    }

    public void setAccessibleDescription(String s) {
        String old = accessibleDescription;
        accessibleDescription = s;
        changes.firePropertyChange(ACCESSIBLE_DESCRIPTION_PROPERTY, old, s);
    }

    public AccessibleRole getAccessibleRole() {
        if (owner instanceof swing.JLabel) {
            return AccessibleRole.LABEL;
        }
        if (owner instanceof swing.JToggleButton) {
            return AccessibleRole.TOGGLE_BUTTON;
        }
        if (owner instanceof swing.AbstractButton) {
            return AccessibleRole.PUSH_BUTTON;
        }
        if (owner instanceof swing.JComboBox) {
            return AccessibleRole.COMBO_BOX;
        }
        if (owner instanceof swing.text.JTextComponent) {
            return AccessibleRole.TEXT;
        }
        if (owner instanceof swing.JTable) {
            return AccessibleRole.TABLE;
        }
        if (owner instanceof swing.JPanel) {
            return AccessibleRole.PANEL;
        }
        return AccessibleRole.UNKNOWN;
    }

    public Accessible getAccessibleParent() {
        if (accessibleParent != null) {
            return accessibleParent;
        }
        if (owner instanceof awt.Component c && c.getParent() instanceof Accessible a) {
            return a;
        }
        return null;
    }

    public void setAccessibleParent(Accessible a) {
        accessibleParent = a;
    }

    public int getAccessibleIndexInParent() {
        if (owner instanceof awt.Component c && c.getParent() != null) {
            awt.Component[] all = c.getParent().getComponents();
            for (int i = 0; i < all.length; i++) {
                if (all[i] == c) {
                    return i;
                }
            }
        }
        return -1;
    }

    public int getAccessibleChildrenCount() {
        return owner instanceof awt.Container c ? c.getComponentCount() : 0;
    }

    public Accessible getAccessibleChild(int i) {
        if (owner instanceof awt.Container c && i >= 0 && i < c.getComponentCount()) {
            awt.Component child = c.getComponent(i);
            return child instanceof Accessible a ? a : () -> child.getAccessibleContext();
        }
        return null;
    }

    public java.util.Locale getLocale() {
        return owner instanceof awt.Component c ? c.getLocale() : java.util.Locale.getDefault();
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    public void firePropertyChange(String propertyName, Object oldValue, Object newValue) {
        changes.firePropertyChange(propertyName, oldValue, newValue);
    }

    public Object getAccessibleText() {
        return null;
    }

    public Object getAccessibleValue() {
        return null;
    }

    public Object getAccessibleAction() {
        return null;
    }
}
