package swing;

import awt.Color;
import awt.Component;
import swing.border.Border;
import swing.border.EmptyBorder;

/** Stands in for javax.swing.DefaultListCellRenderer on Android. */
public class DefaultListCellRenderer extends JLabel implements ListCellRenderer<Object>, java.io.Serializable {
    protected static Border noFocusBorder = new EmptyBorder(1, 1, 1, 1);

    public DefaultListCellRenderer() {
        super();
        setOpaque(true);
        setBorder(noFocusBorder);
        setName("List.cellRenderer");
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                                                  boolean cellHasFocus) {
        setComponentOrientation(list.getComponentOrientation());
        Color bg;
        Color fg;
        if (isSelected) {
            bg = list.getSelectionBackground();
            fg = list.getSelectionForeground();
        } else {
            bg = list.getBackground();
            fg = list.getForeground();
        }
        setBackground(bg);
        setForeground(fg);
        if (value instanceof Icon icon) {
            setIcon(icon);
            setText("");
        } else {
            setIcon(null);
            setText((value == null) ? "" : value.toString());
        }
        setEnabled(list.isEnabled());
        setFont(list.getFont());
        setBorder(noFocusBorder);
        return this;
    }

    @Override
    public void validate() {
    }

    @Override
    public void invalidate() {
    }

    @Override
    public void revalidate() {
    }

    @Override
    public void repaint() {
    }

    /** Stands in for javax.swing.DefaultListCellRenderer.UIResource on Android. */
    public static class UIResource extends DefaultListCellRenderer implements swing.plaf.UIResource {
    }
}
