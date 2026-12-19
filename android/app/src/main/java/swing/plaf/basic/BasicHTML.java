package swing.plaf.basic;

import swing.JComponent;
import swing.text.View;

/** Stands in for javax.swing.plaf.basic.BasicHTML on Android: the simple HTML of labels. */
public class BasicHTML {
    public static final String propertyKey = "html";
    public static final String documentBaseKey = "html.base";

    public BasicHTML() {
    }

    public static boolean isHTMLString(String s) {
        if (s != null) {
            if ((s.length() >= 6) && (s.charAt(0) == '<') && (s.charAt(5) == '>')) {
                String tag = s.substring(1, 5);
                return tag.equalsIgnoreCase(propertyKey);
            }
        }
        return false;
    }

    public static View createHTMLView(JComponent c, String html) {
        return new swing.text.HtmlView(c, html);
    }

    public static void updateRenderer(JComponent c, String text) {
        View value = null;
        View oldValue = (View) c.getClientProperty(propertyKey);
        if (isHTMLString(text)) {
            value = createHTMLView(c, text);
        }
        if (value != oldValue && oldValue != null) {
            oldValue.removedFrom(c);
        }
        c.putClientProperty(propertyKey, value);
    }

    public static int getHTMLBaseline(View view, int w, int h) {
        return -1;
    }
}
