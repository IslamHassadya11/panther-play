package swing;

import awt.Dimension;
import awt.Font;
import awt.FontMetrics;
import awt.Insets;
import awt.Rectangle;
import awt.event.ActionEvent;
import awt.event.ActionListener;
import awt.event.KeyEvent;
import swing.text.Document;
import swing.text.JTextComponent;
import swing.text.PlainDocument;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.JTextField on Android. */
public class JTextField extends JTextComponent implements SwingConstants {
    public static final String notifyAction = "notify-field-accept";
    private int horizontalAlignment = LEADING;
    private int columns;
    private int scrollOffset;
    private String command;
    private final CopyOnWriteArrayList<ActionListener> actionListeners = new CopyOnWriteArrayList<>();

    public JTextField() {
        this(null, null, 0);
    }

    public JTextField(String text) {
        this(null, text, 0);
    }

    public JTextField(int columns) {
        this(null, null, columns);
    }

    public JTextField(String text, int columns) {
        this(null, text, columns);
    }

    public JTextField(Document doc, String text, int columns) {
        if (columns < 0) {
            throw new IllegalArgumentException("columns less than zero.");
        }
        this.columns = columns;
        if (doc == null) {
            doc = createDefaultModel();
        }
        setDocument(doc);
        if (text != null) {
            setText(text);
        }
        updateUI();
    }

    @Override
    public void setDocument(Document doc) {
        if (doc != null) {
            doc.putProperty("filterNewlines", Boolean.TRUE);
        }
        super.setDocument(doc);
    }

    protected Document createDefaultModel() {
        return new PlainDocument();
    }

    @Override
    public String getUIClassID() {
        return "TextFieldUI";
    }

    public int getHorizontalAlignment() {
        return horizontalAlignment;
    }

    public void setHorizontalAlignment(int alignment) {
        int old = horizontalAlignment;
        horizontalAlignment = alignment;
        firePropertyChange("horizontalAlignment", old, alignment);
        repaint();
    }

    public int getColumns() {
        return columns;
    }

    public void setColumns(int columns) {
        int oldVal = this.columns;
        if (columns < 0) {
            throw new IllegalArgumentException("columns less than zero.");
        }
        if (columns != oldVal) {
            this.columns = columns;
            invalidate();
        }
    }

    protected int getColumnWidth() {
        FontMetrics metrics = getFontMetrics(getFont());
        return metrics.charWidth('m');
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        Font f = getFont();
        Insets insets = getInsets();
        if (f == null) {
            return new Dimension(insets.left + insets.right, insets.top + insets.bottom);
        }
        FontMetrics fm = getFontMetrics(f);
        Dimension size = new Dimension(fm.stringWidth(shownText()) + 1 + insets.left + insets.right,
                fm.getHeight() + insets.top + insets.bottom);
        if (columns != 0) {
            size.width = columns * getColumnWidth() + insets.left + insets.right;
        }
        return size;
    }

    @Override
    public Dimension getMinimumSize() {
        if (isMinimumSizeSet()) {
            return super.getMinimumSize();
        }
        Dimension d = getPreferredSize();
        Insets insets = getInsets();
        if (columns == 0) {
            d.width = insets.left + insets.right + 1;
        }
        return d;
    }

    @Override
    public Dimension getMaximumSize() {
        if (isMaximumSizeSet()) {
            return super.getMaximumSize();
        }
        Dimension d = getPreferredSize();
        d.width = Short.MAX_VALUE;
        return d;
    }

    @Override
    protected int lineX(FontMetrics fm, String line, int left, int width) {
        int textWidth = fm.stringWidth(line);
        boolean ltr = getComponentOrientation().isLeftToRight();
        int align = horizontalAlignment;
        if (align == LEADING) {
            align = ltr ? LEFT : RIGHT;
        } else if (align == TRAILING) {
            align = ltr ? RIGHT : LEFT;
        }
        if (textWidth > width) {
            // The text is wider than the field: it scrolls so the caret stays in view.
            int caretX = fm.stringWidth(line.substring(0, Math.min(getCaretPosition(), line.length())));
            if (caretX - scrollOffset > width - 2) {
                scrollOffset = caretX - width + 2;
            } else if (caretX - scrollOffset < 0) {
                scrollOffset = caretX;
            }
            scrollOffset = Math.max(0, Math.min(scrollOffset, textWidth - width + 2));
            return left - scrollOffset;
        }
        scrollOffset = 0;
        return switch (align) {
            case CENTER -> left + (width - textWidth) / 2;
            case RIGHT -> left + width - textWidth - 1;
            default -> left;
        };
    }

    @Override
    protected int topOfText(FontMetrics fm, Rectangle area, int lineCount) {
        int vspan = fm.getHeight();
        return area.y + (area.height - vspan) / 2;
    }

    public synchronized void addActionListener(ActionListener l) {
        if (l != null) {
            actionListeners.add(l);
        }
    }

    public synchronized void removeActionListener(ActionListener l) {
        actionListeners.remove(l);
    }

    public synchronized ActionListener[] getActionListeners() {
        return actionListeners.toArray(new ActionListener[0]);
    }

    public void setActionCommand(String command) {
        this.command = command;
    }

    protected void fireActionPerformed() {
        ActionEvent e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, (command != null) ? command : getText(),
                System.currentTimeMillis(), 0);
        for (ActionListener l : actionListeners) {
            l.actionPerformed(e);
        }
    }

    public void postActionEvent() {
        fireActionPerformed();
    }

    @Override
    protected void processComponentKeyEvent(KeyEvent e) {
        if (e.getID() == KeyEvent.KEY_PRESSED && e.getKeyCode() == KeyEvent.VK_ENTER && !actionListeners.isEmpty()) {
            fireActionPerformed();
            e.consume();
            return;
        }
        super.processComponentKeyEvent(e);
    }

    public int getScrollOffset() {
        return scrollOffset;
    }

    public void setScrollOffset(int scrollOffset) {
        this.scrollOffset = scrollOffset;
        repaint();
    }
}
