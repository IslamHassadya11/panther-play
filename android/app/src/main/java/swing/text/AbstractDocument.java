package swing.text;

import swing.event.DocumentEvent;
import swing.event.DocumentListener;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.text.AbstractDocument on Android: plain text, with its filter and listeners. */
public abstract class AbstractDocument implements Document, java.io.Serializable {
    protected final StringBuilder content = new StringBuilder();
    private final CopyOnWriteArrayList<DocumentListener> listeners = new CopyOnWriteArrayList<>();
    private final Map<Object, Object> properties = new HashMap<>();
    private DocumentFilter filter;
    private final DocumentFilter.FilterBypass bypass = new DocumentFilter.FilterBypass() {
        @Override
        public Document getDocument() {
            return AbstractDocument.this;
        }

        @Override
        public void remove(int offset, int length) throws BadLocationException {
            handleRemove(offset, length);
        }

        @Override
        public void insertString(int offset, String string, AttributeSet attr) throws BadLocationException {
            handleInsertString(offset, string, attr);
        }

        @Override
        public void replace(int offset, int length, String text, AttributeSet attrs) throws BadLocationException {
            handleRemove(offset, length);
            handleInsertString(offset, text, attrs);
        }
    };

    private final class Event implements DocumentEvent {
        private final int offset;
        private final int length;
        private final EventType type;

        Event(int offset, int length, EventType type) {
            this.offset = offset;
            this.length = length;
            this.type = type;
        }

        @Override
        public int getOffset() {
            return offset;
        }

        @Override
        public int getLength() {
            return length;
        }

        @Override
        public Document getDocument() {
            return AbstractDocument.this;
        }

        @Override
        public EventType getType() {
            return type;
        }
    }

    public void setDocumentFilter(DocumentFilter filter) {
        this.filter = filter;
    }

    public DocumentFilter getDocumentFilter() {
        return filter;
    }

    @Override
    public int getLength() {
        return content.length();
    }

    @Override
    public void addDocumentListener(DocumentListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    @Override
    public void removeDocumentListener(DocumentListener listener) {
        listeners.remove(listener);
    }

    public DocumentListener[] getDocumentListeners() {
        return listeners.toArray(new DocumentListener[0]);
    }

    @Override
    public Object getProperty(Object key) {
        return properties.get(key);
    }

    @Override
    public void putProperty(Object key, Object value) {
        if (value == null) {
            properties.remove(key);
        } else {
            properties.put(key, value);
        }
    }

    @Override
    public void remove(int offs, int len) throws BadLocationException {
        if (len > 0) {
            if (filter != null) {
                filter.remove(bypass, offs, len);
            } else {
                handleRemove(offs, len);
            }
        }
    }

    public void replace(int offset, int length, String text, AttributeSet attrs) throws BadLocationException {
        if (length == 0 && (text == null || text.isEmpty())) {
            return;
        }
        if (filter != null) {
            filter.replace(bypass, offset, length, text, attrs);
        } else {
            if (length > 0) {
                remove(offset, length);
            }
            if (text != null && !text.isEmpty()) {
                insertString(offset, text, attrs);
            }
        }
    }

    @Override
    public void insertString(int offs, String str, AttributeSet a) throws BadLocationException {
        if (str == null || str.isEmpty()) {
            return;
        }
        if (filter != null) {
            filter.insertString(bypass, offs, str, a);
        } else {
            handleInsertString(offs, str, a);
        }
    }

    void handleRemove(int offs, int len) throws BadLocationException {
        if (len <= 0) {
            return;
        }
        if (offs < 0 || offs + len > content.length()) {
            throw new BadLocationException("Invalid remove", offs);
        }
        content.delete(offs, offs + len);
        Event e = new Event(offs, len, DocumentEvent.EventType.REMOVE);
        for (DocumentListener l : listeners) {
            l.removeUpdate(e);
        }
    }

    void handleInsertString(int offs, String str, AttributeSet a) throws BadLocationException {
        if (str == null || str.isEmpty()) {
            return;
        }
        if (offs < 0 || offs > content.length()) {
            throw new BadLocationException("Invalid insert", offs);
        }
        if (Boolean.TRUE.equals(getProperty("filterNewlines"))) {
            str = str.replace('\n', ' ');
        }
        content.insert(offs, str);
        Event e = new Event(offs, str.length(), DocumentEvent.EventType.INSERT);
        for (DocumentListener l : listeners) {
            l.insertUpdate(e);
        }
    }

    @Override
    public String getText(int offset, int length) throws BadLocationException {
        if (offset < 0 || length < 0 || offset + length > content.length()) {
            throw new BadLocationException("Invalid range", offset);
        }
        return content.substring(offset, offset + length);
    }

    /** The whole text. */
    public String text() {
        return content.toString();
    }

    @Override
    public Element getDefaultRootElement() {
        return new Lines();
    }

    /** The lines of the text, as the root element of a plain document. */
    private final class Lines implements Element {
        private final java.util.List<int[]> ranges = new java.util.ArrayList<>();

        Lines() {
            int start = 0;
            for (int i = 0; i < content.length(); i++) {
                if (content.charAt(i) == '\n') {
                    ranges.add(new int[]{start, i + 1});
                    start = i + 1;
                }
            }
            ranges.add(new int[]{start, content.length() + 1});
        }

        @Override
        public Document getDocument() {
            return AbstractDocument.this;
        }

        @Override
        public Element getParentElement() {
            return null;
        }

        @Override
        public String getName() {
            return "paragraph";
        }

        @Override
        public AttributeSet getAttributes() {
            return SimpleAttributeSet.EMPTY;
        }

        @Override
        public int getStartOffset() {
            return 0;
        }

        @Override
        public int getEndOffset() {
            return content.length() + 1;
        }

        @Override
        public int getElementIndex(int offset) {
            for (int i = 0; i < ranges.size(); i++) {
                if (offset < ranges.get(i)[1]) {
                    return i;
                }
            }
            return ranges.size() - 1;
        }

        @Override
        public int getElementCount() {
            return ranges.size();
        }

        @Override
        public Element getElement(int index) {
            int[] r = ranges.get(index);
            return new Element() {
                @Override
                public Document getDocument() {
                    return AbstractDocument.this;
                }

                @Override
                public Element getParentElement() {
                    return Lines.this;
                }

                @Override
                public String getName() {
                    return "content";
                }

                @Override
                public AttributeSet getAttributes() {
                    return SimpleAttributeSet.EMPTY;
                }

                @Override
                public int getStartOffset() {
                    return r[0];
                }

                @Override
                public int getEndOffset() {
                    return r[1];
                }

                @Override
                public int getElementIndex(int offset) {
                    return -1;
                }

                @Override
                public int getElementCount() {
                    return 0;
                }

                @Override
                public Element getElement(int index) {
                    return null;
                }

                @Override
                public boolean isLeaf() {
                    return true;
                }
            };
        }

        @Override
        public boolean isLeaf() {
            return false;
        }
    }
}
