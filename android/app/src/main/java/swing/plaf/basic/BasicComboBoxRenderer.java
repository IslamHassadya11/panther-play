package swing.plaf.basic;

import awt.Component;
import awt.Dimension;
import swing.Icon;
import swing.JLabel;
import swing.JList;
import swing.ListCellRenderer;
import swing.border.Border;
import swing.border.EmptyBorder;

/** Stands in for javax.swing.plaf.basic.BasicComboBoxRenderer on Android. */
public class BasicComboBoxRenderer extends JLabel implements ListCellRenderer<Object>, java.io.Serializable {
    protected static Border noFocusBorder = new EmptyBorder(1, 1, 1, 1);

    public BasicComboBoxRenderer() {
        super();
        setOpaque(true);
        setBorder(noFocusBorder);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size;
        if ((this.getText() == null) || (this.getText().equals(""))) {
            setText(" ");
            size = super.getPreferredSize();
            setText("");
        } else {
            size = super.getPreferredSize();
        }
        return size;
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                                                  boolean cellHasFocus) {
        if (isSelected) {
            setBackground(list.getSelectionBackground());
            setForeground(list.getSelectionForeground());
        } else {
            setBackground(list.getBackground());
            setForeground(list.getForeground());
        }
        setFont(list.getFont());
        if (value instanceof Icon icon) {
            setIcon(icon);
        } else {
            setText((value == null) ? "" : value.toString());
        }
        return this;
    }

    /** Stands in for javax.swing.plaf.basic.BasicComboBoxRenderer.UIResource on Android. */
    public static class UIResource extends BasicComboBoxRenderer implements swing.plaf.UIResource {
    }
}
