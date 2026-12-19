package swing.text;

import swing.event.DocumentListener;

/** Stands in for javax.swing.text.Document on Android. */
public interface Document {
    String StreamDescriptionProperty = "stream";
    String TitleProperty = "title";

    int getLength();

    void addDocumentListener(DocumentListener listener);

    void removeDocumentListener(DocumentListener listener);

    Object getProperty(Object key);

    void putProperty(Object key, Object value);

    void remove(int offs, int len) throws BadLocationException;

    void insertString(int offset, String str, AttributeSet a) throws BadLocationException;

    String getText(int offset, int length) throws BadLocationException;

    Element getDefaultRootElement();
}
