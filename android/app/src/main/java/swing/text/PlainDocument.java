package swing.text;

/** Stands in for javax.swing.text.PlainDocument on Android. */
public class PlainDocument extends AbstractDocument {
    public static final String tabSizeAttribute = "tabSize";
    public static final String lineLimitAttribute = "lineLimit";

    public PlainDocument() {
        putProperty(tabSizeAttribute, 8);
    }
}
