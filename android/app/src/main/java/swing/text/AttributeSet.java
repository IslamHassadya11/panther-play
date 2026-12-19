package swing.text;

/** Stands in for javax.swing.text.AttributeSet on Android. */
public interface AttributeSet {
    int getAttributeCount();

    boolean isDefined(Object attrName);

    Object getAttribute(Object key);

    boolean containsAttribute(Object name, Object value);
}
