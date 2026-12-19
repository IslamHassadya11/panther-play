package swing;

import awt.Dimension;
import awt.Font;
import awt.FontMetrics;
import awt.Insets;
import awt.Rectangle;
import swing.text.Document;
import swing.text.JTextComponent;
import swing.text.PlainDocument;

import java.util.ArrayList;
import java.util.List;

/** Stands in for javax.swing.JTextArea on Android: text over several lines, wrapped as asked. */
public class JTextArea extends JTextComponent {
    private int rows;
    private int columns;
    private int columnWidth;
    private int rowHeight;
    private boolean wrap;
    private boolean word;

    public JTextArea() {
        this(null, null, 0, 0);
    }

    public JTextArea(String text) {
        this(null, text, 0, 0);
    }

    public JTextArea(int rows, int columns) {
        this(null, null, rows, columns);
    }

    public JTextArea(String text, int rows, int columns) {
        this(null, text, rows, columns);
    }

    public JTextArea(Document doc) {
        this(doc, null, 0, 0);
    }

    public JTextArea(Document doc, String text, int rows, int columns) {
        super();
        this.rows = rows;
        this.columns = columns;
        if (doc == null) {
            doc = createDefaultModel();
        }
        setDocument(doc);
        if (text != null) {
            setText(text);
            select(0, 0);
        }
        updateUI();
    }

    protected Document createDefaultModel() {
        return new PlainDocument();
    }

    @Override
    protected String prefix() {
        return "TextArea";
    }

    @Override
    protected swing.border.Border defaultBorder() {
        return null;
    }

    @Override
    public String getUIClassID() {
        return "TextAreaUI";
    }

    @Override
    protected boolean acceptsNewlines() {
        return true;
    }

    public void setLineWrap(boolean wrap) {
        boolean old = this.wrap;
        this.wrap = wrap;
        firePropertyChange("lineWrap", old, wrap);
        revalidate();
        repaint();
    }

    public boolean getLineWrap() {
        return wrap;
    }

    public void setWrapStyleWord(boolean word) {
        boolean old = this.word;
        this.word = word;
        firePropertyChange("wrapStyleWord", old, word);
        revalidate();
        repaint();
    }

    public boolean getWrapStyleWord() {
        return word;
    }

    public void setTabSize(int size) {
    }

    public int getRows() {
        return rows;
    }

    public void setRows(int rows) {
        this.rows = rows;
        invalidate();
    }

    public int getColumns() {
        return columns;
    }

    public void setColumns(int columns) {
        this.columns = columns;
        invalidate();
    }

    protected int getColumnWidth() {
        if (columnWidth == 0) {
            columnWidth = getFontMetrics(getFont()).charWidth('m');
        }
        return columnWidth;
    }

    protected int getRowHeight() {
        if (rowHeight == 0) {
            rowHeight = getFontMetrics(getFont()).getHeight();
        }
        return rowHeight;
    }

    @Override
    public void setFont(Font f) {
        super.setFont(f);
        rowHeight = 0;
        columnWidth = 0;
    }

    public void append(String str) {
        Document doc = getDocument();
        if (doc != null) {
            try {
                doc.insertString(doc.getLength(), str, null);
            } catch (swing.text.BadLocationException ignored) {
                // Refused by the filter.
            }
        }
    }

    public void insert(String str, int pos) {
        try {
            getDocument().insertString(pos, str, null);
        } catch (swing.text.BadLocationException e) {
            throw new IllegalArgumentException(e.getMessage());
        }
    }

    public int getLineCount() {
        return getDocument().getDefaultRootElement().getElementCount();
    }

    @Override
    protected List<int[]> lines(FontMetrics fm, int width) {
        String t = shownText();
        List<int[]> out = new ArrayList<>();
        int start = 0;
        while (true) {
            int nl = t.indexOf('\n', start);
            int end = nl < 0 ? t.length() : nl;
            wrapLine(fm, t, start, end, width, out, nl >= 0);
            if (nl < 0) {
                break;
            }
            start = nl + 1;
        }
        return out;
    }

    private void wrapLine(FontMetrics fm, String t, int start, int end, int width, List<int[]> out, boolean newline) {
        if (!wrap || width <= 0) {
            out.add(new int[]{start, newline ? end + 1 : end});
            return;
        }
        int lineStart = start;
        while (lineStart < end) {
            int fit = lineStart;
            while (fit < end && fm.stringWidth(t.substring(lineStart, fit + 1)) <= width) {
                fit++;
            }
            if (fit >= end) {
                out.add(new int[]{lineStart, newline ? end + 1 : end});
                return;
            }
            int breakAt = fit;
            if (word) {
                int space = t.lastIndexOf(' ', fit);
                if (space > lineStart) {
                    breakAt = space + 1;
                }
            }
            if (breakAt <= lineStart) {
                breakAt = lineStart + 1;
            }
            out.add(new int[]{lineStart, breakAt});
            lineStart = breakAt;
        }
        if (lineStart == end) {
            out.add(new int[]{start == end ? start : end, newline ? end + 1 : end});
        }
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
        int width = getWidth() > 0 && wrap ? getWidth() - insets.left - insets.right : -1;
        List<int[]> ls = lines(fm, width);
        String t = shownText();
        int w = 0;
        for (int[] l : ls) {
            w = Math.max(w, fm.stringWidth(t.substring(l[0], l[1]).replace("\n", "")));
        }
        Dimension d = new Dimension(w + 1 + insets.left + insets.right, ls.size() * fm.getHeight() + insets.top + insets.bottom);
        d.width = Math.max(d.width, (columns == 0) ? d.width : columns * getColumnWidth() + insets.left + insets.right);
        d.height = Math.max(d.height, (rows == 0) ? d.height : rows * getRowHeight() + insets.top + insets.bottom);
        return d;
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        Dimension size = super.getPreferredScrollableViewportSize();
        size = (size == null) ? new Dimension(400, 400) : size;
        Insets insets = getInsets();
        size.width = (columns == 0) ? size.width : columns * getColumnWidth() + insets.left + insets.right;
        size.height = (rows == 0) ? size.height : rows * getRowHeight() + insets.top + insets.bottom;
        return size;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return wrap || super.getScrollableTracksViewportWidth();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? getRowHeight() : getColumnWidth();
    }
}
