package swing.text;

import awt.Color;
import awt.Dimension;
import awt.Font;
import awt.FontMetrics;
import awt.Graphics;
import awt.Insets;
import awt.Point;
import awt.Rectangle;
import awt.event.FocusEvent;
import awt.event.FocusListener;
import awt.event.KeyEvent;
import awt.event.MouseAdapter;
import awt.event.MouseEvent;
import swing.JComponent;
import swing.Scrollable;
import swing.SwingConstants;
import swing.Timer;
import swing.UIManager;
import swing.event.CaretEvent;
import swing.event.CaretListener;
import swing.event.DocumentEvent;
import swing.event.DocumentListener;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Stands in for javax.swing.text.JTextComponent on Android: the text, the caret and typing (from the phone's keyboard
 * or a real one), drawn the way Java's standard text fields draw it.
 */
public abstract class JTextComponent extends JComponent implements Scrollable, awt.Display.TextInput {
    public static final String FOCUS_ACCELERATOR_KEY = "focusAcceleratorKey";
    private Document model;
    private Color caretColor;
    private Color selectionColor;
    private Color selectedTextColor;
    private Color disabledTextColor;
    private boolean editable = true;
    private Insets margin;
    int dot;
    int mark;
    private boolean caretOn;
    private final Timer blink = new Timer(500, e -> {
        caretOn = !caretOn;
        repaint();
    });
    private final CopyOnWriteArrayList<CaretListener> caretListeners = new CopyOnWriteArrayList<>();
    private final DocumentListener follow = new DocumentListener() {
        @Override
        public void insertUpdate(DocumentEvent e) {
            if (dot >= e.getOffset()) {
                dot += e.getLength();
            }
            if (mark >= e.getOffset()) {
                mark += e.getLength();
            }
            if (!typing) {
                dot = mark = Math.min(dot, model.getLength());
            }
            textChanged();
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            int end = e.getOffset() + e.getLength();
            dot = dot >= end ? dot - e.getLength() : Math.min(dot, e.getOffset());
            mark = mark >= end ? mark - e.getLength() : Math.min(mark, e.getOffset());
            textChanged();
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            textChanged();
        }
    };
    boolean typing;

    public JTextComponent() {
        super();
        enableEvents(awt.AWTEvent.KEY_EVENT_MASK | awt.AWTEvent.INPUT_METHOD_EVENT_MASK);
        setFocusable(true);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled()) {
                    return;
                }
                if (!hasFocus() && isRequestFocusEnabled()) {
                    requestFocusInWindow();
                } else if (hasFocus() && isEditable() && awt.Display.host() != null) {
                    awt.Display.host().showKeyboard(true);
                }
                int at = viewToModel(e.getPoint());
                if (at >= 0) {
                    setCaretPosition(at);
                }
            }
        });
        addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) {
                caretOn = true;
                if (isEditable()) {
                    blink.start();
                }
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                blink.stop();
                caretOn = false;
                repaint();
            }
        });
    }

    void textChanged() {
        fireCaretUpdate();
        revalidate();
        repaint();
    }

    @Override
    public boolean wantsKeyboard() {
        return isEditable() && isEnabled();
    }

    @Override
    protected boolean takesFocus() {
        return true;
    }

    /** The UIManager prefix of this kind of field ("TextField", "TextArea" ...). */
    protected String prefix() {
        return "TextField";
    }

    @Override
    public void updateUI() {
        String p = prefix();
        swing.LookAndFeel.installColorsAndFont(this, p + ".background", p + ".foreground", p + ".font");
        if (caretColor == null || caretColor instanceof swing.plaf.UIResource) {
            caretColor = UIManager.getColor(p + ".caretForeground");
        }
        if (selectionColor == null || selectionColor instanceof swing.plaf.UIResource) {
            selectionColor = UIManager.getColor(p + ".selectionBackground");
            if (selectionColor == null) {
                selectionColor = UIManager.getColor("TextField.selectionBackground");
            }
        }
        if (selectedTextColor == null || selectedTextColor instanceof swing.plaf.UIResource) {
            selectedTextColor = UIManager.getColor("TextField.selectionForeground");
        }
        if (disabledTextColor == null || disabledTextColor instanceof swing.plaf.UIResource) {
            disabledTextColor = UIManager.getColor("TextField.inactiveForeground");
        }
        swing.LookAndFeel.installProperty(this, "opaque", Boolean.TRUE);
        if (getBorder() == null || getBorder() instanceof swing.plaf.UIResource) {
            setBorder(defaultBorder());
        }
    }

    /** The border of Java's standard field: a thin frame with two pixels of room. */
    protected swing.border.Border defaultBorder() {
        return new FieldBorder();
    }

    private static final class FieldBorder extends swing.border.AbstractBorder implements swing.plaf.UIResource {
        @Override
        public Insets getBorderInsets(awt.Component c, Insets insets) {
            insets.set(2, 2, 2, 2);
            return insets;
        }

        @Override
        public void paintBorder(awt.Component c, Graphics g, int x, int y, int w, int h) {
            g.setColor(new Color(0x7A8A99));
            g.drawRect(x, y, w - 2, h - 2);
            g.setColor(Color.WHITE);
            g.drawRect(x + 1, y + 1, w - 2, h - 2);
        }
    }

    // ------------------------------------------------------------------ model

    public Document getDocument() {
        return model;
    }

    public void setDocument(Document doc) {
        Document old = model;
        if (old != null) {
            old.removeDocumentListener(follow);
        }
        model = doc;
        if (doc != null) {
            doc.addDocumentListener(follow);
        }
        dot = mark = 0;
        firePropertyChange("document", old, doc);
        revalidate();
        repaint();
    }

    public String getText() {
        Document doc = getDocument();
        try {
            return doc == null ? null : doc.getText(0, doc.getLength());
        } catch (BadLocationException e) {
            return null;
        }
    }

    public String getText(int offs, int len) throws BadLocationException {
        return getDocument().getText(offs, len);
    }

    public void setText(String t) {
        try {
            Document doc = getDocument();
            if (doc instanceof AbstractDocument ad) {
                ad.replace(0, doc.getLength(), t, null);
            } else {
                doc.remove(0, doc.getLength());
                doc.insertString(0, t, null);
            }
        } catch (BadLocationException e) {
            // A text the filter refuses is left out, as in Swing.
        }
        dot = mark = getDocument().getLength();
        repaint();
    }

    public String getSelectedText() {
        int start = getSelectionStart();
        int end = getSelectionEnd();
        if (start == end) {
            return null;
        }
        try {
            return getDocument().getText(start, end - start);
        } catch (BadLocationException e) {
            return null;
        }
    }

    public void replaceSelection(String content) {
        Document doc = getDocument();
        if (doc == null) {
            return;
        }
        try {
            int p0 = Math.min(dot, mark);
            int p1 = Math.max(dot, mark);
            typing = true;
            if (doc instanceof AbstractDocument ad) {
                ad.replace(p0, p1 - p0, content, null);
            } else {
                if (p0 != p1) {
                    doc.remove(p0, p1 - p0);
                }
                if (content != null && !content.isEmpty()) {
                    doc.insertString(p0, content, null);
                }
            }
        } catch (BadLocationException e) {
            // Refused by the filter: nothing changes.
        } finally {
            typing = false;
        }
        mark = dot;
    }

    // ------------------------------------------------------------------ caret and selection

    public void setCaretPosition(int position) {
        Document doc = getDocument();
        if (doc != null) {
            if (position > doc.getLength() || position < 0) {
                throw new IllegalArgumentException("bad position: " + position);
            }
            dot = mark = position;
            fireCaretUpdate();
            repaint();
        }
    }

    public int getCaretPosition() {
        return dot;
    }

    public void moveCaretPosition(int pos) {
        dot = Math.max(0, Math.min(pos, getDocument().getLength()));
        fireCaretUpdate();
        repaint();
    }

    public int getSelectionStart() {
        return Math.min(dot, mark);
    }

    public void setSelectionStart(int selectionStart) {
        select(selectionStart, getSelectionEnd());
    }

    public int getSelectionEnd() {
        return Math.max(dot, mark);
    }

    public void setSelectionEnd(int selectionEnd) {
        select(getSelectionStart(), selectionEnd);
    }

    public void select(int selectionStart, int selectionEnd) {
        int docLength = getDocument().getLength();
        selectionStart = Math.max(0, Math.min(selectionStart, docLength));
        selectionEnd = Math.max(selectionStart, Math.min(selectionEnd, docLength));
        mark = selectionStart;
        dot = selectionEnd;
        fireCaretUpdate();
        repaint();
    }

    public void selectAll() {
        Document doc = getDocument();
        if (doc != null) {
            mark = 0;
            dot = doc.getLength();
            repaint();
        }
    }

    public void addCaretListener(CaretListener listener) {
        if (listener != null) {
            caretListeners.add(listener);
        }
    }

    public void removeCaretListener(CaretListener listener) {
        caretListeners.remove(listener);
    }

    protected void fireCaretUpdate() {
        if (caretListeners.isEmpty()) {
            return;
        }
        int d = dot, m = mark;
        CaretEvent e = new CaretEvent(this) {
            @Override
            public int getDot() {
                return d;
            }

            @Override
            public int getMark() {
                return m;
            }
        };
        for (CaretListener l : caretListeners) {
            l.caretUpdate(e);
        }
    }

    public Color getCaretColor() {
        return caretColor;
    }

    public void setCaretColor(Color c) {
        caretColor = c;
        repaint();
    }

    public Color getSelectionColor() {
        return selectionColor;
    }

    public void setSelectionColor(Color c) {
        selectionColor = c;
        repaint();
    }

    public Color getSelectedTextColor() {
        return selectedTextColor;
    }

    public void setSelectedTextColor(Color c) {
        selectedTextColor = c;
        repaint();
    }

    public Color getDisabledTextColor() {
        return disabledTextColor;
    }

    public void setDisabledTextColor(Color c) {
        disabledTextColor = c;
        repaint();
    }

    public boolean isEditable() {
        return editable;
    }

    public void setEditable(boolean b) {
        if (b != editable) {
            boolean old = editable;
            editable = b;
            firePropertyChange("editable", old, b);
            repaint();
        }
    }

    public Insets getMargin() {
        return margin;
    }

    public void setMargin(Insets m) {
        Insets old = margin;
        margin = m;
        firePropertyChange("margin", old, m);
        revalidate();
    }

    @Override
    public Insets getInsets() {
        Insets i = super.getInsets();
        if (margin != null) {
            i.top += margin.top;
            i.left += margin.left;
            i.bottom += margin.bottom;
            i.right += margin.right;
        }
        return i;
    }

    public void setDragEnabled(boolean b) {
    }

    public void setHighlighter(Object h) {
    }

    public void copy() {
        String s = getSelectedText();
        if (s != null && awt.Display.host() != null) {
            awt.Display.host().setClipboard(s);
        }
    }

    public void cut() {
        copy();
        if (isEditable()) {
            replaceSelection("");
        }
    }

    public void paste() {
        if (isEditable() && awt.Display.host() != null) {
            String s = awt.Display.host().getClipboard();
            if (s != null) {
                replaceSelection(s);
            }
        }
    }

    // ------------------------------------------------------------------ keys

    @Override
    protected void processComponentKeyEvent(KeyEvent e) {
        if (!isEnabled()) {
            return;
        }
        if (e.getID() == KeyEvent.KEY_TYPED) {
            char c = e.getKeyChar();
            if (isEditable() && c != KeyEvent.CHAR_UNDEFINED && c >= ' ' && c != 127 && !e.isControlDown()) {
                replaceSelection(String.valueOf(c));
                e.consume();
            } else if (isEditable() && c == '\n' && acceptsNewlines()) {
                replaceSelection("\n");
                e.consume();
            }
            return;
        }
        if (e.getID() != KeyEvent.KEY_PRESSED) {
            return;
        }
        int len = getDocument().getLength();
        switch (e.getKeyCode()) {
            case KeyEvent.VK_BACK_SPACE -> {
                if (isEditable()) {
                    if (dot != mark) {
                        replaceSelection("");
                    } else if (dot > 0) {
                        try {
                            int count = dot > 1 && Character.isLowSurrogate(getDocument().getText(dot - 1, 1).charAt(0))
                                    ? 2 : 1;
                            getDocument().remove(dot - count, count);
                        } catch (BadLocationException ignored) {
                            // Refused by the filter.
                        }
                    }
                    e.consume();
                }
            }
            case KeyEvent.VK_DELETE -> {
                if (isEditable()) {
                    if (dot != mark) {
                        replaceSelection("");
                    } else if (dot < len) {
                        try {
                            getDocument().remove(dot, 1);
                        } catch (BadLocationException ignored) {
                            // Refused by the filter.
                        }
                    }
                    e.consume();
                }
            }
            case KeyEvent.VK_LEFT -> {
                setCaretPosition(Math.max(0, Math.min(dot, mark) - (dot == mark ? 1 : 0)));
                e.consume();
            }
            case KeyEvent.VK_RIGHT -> {
                setCaretPosition(Math.min(len, Math.max(dot, mark) + (dot == mark ? 1 : 0)));
                e.consume();
            }
            case KeyEvent.VK_HOME -> {
                setCaretPosition(0);
                e.consume();
            }
            case KeyEvent.VK_END -> {
                setCaretPosition(len);
                e.consume();
            }
            default -> {
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_A) {
                    selectAll();
                    e.consume();
                } else if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_C) {
                    copy();
                    e.consume();
                } else if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_V) {
                    paste();
                    e.consume();
                } else if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_X) {
                    cut();
                    e.consume();
                }
            }
        }
    }

    /** Whether Enter puts a new line into this field (a text area) instead of pressing it. */
    protected boolean acceptsNewlines() {
        return false;
    }

    // ------------------------------------------------------------------ drawing

    /** The text as it is drawn (the echo characters of a password field). */
    protected String shownText() {
        return getText();
    }

    /** The lines of the text as they are drawn, with the offset in the text where each starts. */
    protected java.util.List<int[]> lines(FontMetrics fm, int width) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        String t = shownText();
        out.add(new int[]{0, t.length()});
        return out;
    }

    /** Where the text starts horizontally in a line of the given width (for the alignment of single-line fields). */
    protected int lineX(FontMetrics fm, String line, int left, int width) {
        boolean ltr = getComponentOrientation().isLeftToRight();
        return ltr ? left : left + width - fm.stringWidth(line);
    }

    protected int topOfText(FontMetrics fm, Rectangle area, int lineCount) {
        return area.y;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (ui != null) {
            super.paintComponent(g);
            return;
        }
        if (isOpaque()) {
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        Font f = getFont();
        if (f == null) {
            return;
        }
        g.setFont(f);
        FontMetrics fm = getFontMetrics(f);
        Insets in = getInsets();
        Rectangle area = new Rectangle(in.left, in.top, getWidth() - in.left - in.right, getHeight() - in.top - in.bottom);
        String t = shownText();
        java.util.List<int[]> ls = lines(fm, area.width);
        int y = topOfText(fm, area, ls.size());
        Graphics clip = g.create(area.x, area.y, area.width, area.height);
        clip.translate(-area.x, -area.y);
        int selStart = getSelectionStart();
        int selEnd = getSelectionEnd();
        for (int[] line : ls) {
            String s = t.substring(line[0], line[1]);
            String drawn = s.endsWith("\n") ? s.substring(0, s.length() - 1) : s;
            int x = lineX(fm, drawn, area.x, area.width);
            if (selStart != selEnd && hasFocus()) {
                int a = Math.max(selStart, line[0]) - line[0];
                int b = Math.min(selEnd, line[0] + drawn.length()) - line[0];
                if (a < b) {
                    int sx = x + fm.stringWidth(drawn.substring(0, a));
                    int sw = fm.stringWidth(drawn.substring(a, b));
                    clip.setColor(selectionColor);
                    clip.fillRect(sx, y, sw, fm.getHeight());
                }
            }
            clip.setColor(isEnabled() ? getForeground() : disabledTextColor);
            clip.drawString(drawn, x, y + fm.getAscent());
            if (caretOn && hasFocus() && isEditable() && dot >= line[0] && dot <= line[0] + drawn.length()) {
                int cx = x + fm.stringWidth(drawn.substring(0, dot - line[0]));
                clip.setColor(caretColor != null ? caretColor : getForeground());
                clip.fillRect(cx, y, 1, fm.getHeight());
            }
            y += fm.getHeight();
        }
        clip.dispose();
    }

    public int viewToModel(Point pt) {
        Font f = getFont();
        if (f == null) {
            return -1;
        }
        FontMetrics fm = getFontMetrics(f);
        Insets in = getInsets();
        Rectangle area = new Rectangle(in.left, in.top, getWidth() - in.left - in.right, getHeight() - in.top - in.bottom);
        String t = shownText();
        java.util.List<int[]> ls = lines(fm, area.width);
        int y = topOfText(fm, area, ls.size());
        int index = Math.max(0, Math.min(ls.size() - 1, (pt.y - y) / Math.max(1, fm.getHeight())));
        int[] line = ls.get(index);
        String s = t.substring(line[0], line[1]);
        String drawn = s.endsWith("\n") ? s.substring(0, s.length() - 1) : s;
        int x = lineX(fm, drawn, area.x, area.width);
        int best = 0;
        for (int i = 0; i <= drawn.length(); i++) {
            if (fm.stringWidth(drawn.substring(0, i)) <= pt.x - x) {
                best = i;
            }
        }
        return line[0] + best;
    }

    public int viewToModel2D(awt.geom.Point2D pt) {
        return viewToModel(new Point((int) pt.getX(), (int) pt.getY()));
    }

    public Rectangle modelToView(int pos) {
        Font f = getFont();
        FontMetrics fm = getFontMetrics(f);
        Insets in = getInsets();
        return new Rectangle(in.left + fm.stringWidth(shownText().substring(0, Math.min(pos, shownText().length()))),
                in.top, 1, fm.getHeight());
    }

    // ------------------------------------------------------------------ scrolling

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? visibleRect.height / 10 : visibleRect.width / 10;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        awt.Container parent = getParent();
        return parent instanceof swing.JViewport && parent.getWidth() > getPreferredSize().width;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        awt.Container parent = getParent();
        return parent instanceof swing.JViewport && parent.getHeight() > getPreferredSize().height;
    }
}
