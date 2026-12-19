package swing;

import awt.AWTKeyStroke;
import awt.event.InputEvent;
import awt.event.KeyEvent;

import java.util.Locale;
import java.util.StringTokenizer;

/** Stands in for javax.swing.KeyStroke on Android. */
public class KeyStroke extends AWTKeyStroke {
    private KeyStroke(char keyChar, int keyCode, int modifiers, boolean onKeyRelease) {
        super(keyChar, keyCode, modifiers, onKeyRelease);
    }

    /** The modifiers in the newer ("down") form, whichever form they came in. */
    static int normalize(int m) {
        int out = m & ~0x3f;
        if ((m & InputEvent.SHIFT_MASK) != 0) {
            out |= InputEvent.SHIFT_DOWN_MASK;
        }
        if ((m & InputEvent.CTRL_MASK) != 0) {
            out |= InputEvent.CTRL_DOWN_MASK;
        }
        if ((m & InputEvent.META_MASK) != 0) {
            out |= InputEvent.META_DOWN_MASK;
        }
        if ((m & InputEvent.ALT_MASK) != 0) {
            out |= InputEvent.ALT_DOWN_MASK;
        }
        return out & (InputEvent.SHIFT_DOWN_MASK | InputEvent.CTRL_DOWN_MASK | InputEvent.META_DOWN_MASK
                | InputEvent.ALT_DOWN_MASK | InputEvent.ALT_GRAPH_DOWN_MASK);
    }

    public static KeyStroke getKeyStroke(char keyChar) {
        return new KeyStroke(keyChar, KeyEvent.VK_UNDEFINED, 0, false);
    }

    public static KeyStroke getKeyStroke(Character keyChar, int modifiers) {
        return new KeyStroke(keyChar, KeyEvent.VK_UNDEFINED, normalize(modifiers), false);
    }

    public static KeyStroke getKeyStroke(int keyCode, int modifiers, boolean onKeyRelease) {
        return new KeyStroke(KeyEvent.CHAR_UNDEFINED, keyCode, normalize(modifiers), onKeyRelease);
    }

    public static KeyStroke getKeyStroke(int keyCode, int modifiers) {
        return getKeyStroke(keyCode, modifiers, false);
    }

    public static KeyStroke getKeyStrokeForEvent(KeyEvent anEvent) {
        if (anEvent.getID() == KeyEvent.KEY_TYPED) {
            return getKeyStroke(anEvent.getKeyChar());
        }
        return getKeyStroke(anEvent.getKeyCode(), anEvent.getModifiers() | anEvent.getModifiersEx(),
                anEvent.getID() == KeyEvent.KEY_RELEASED);
    }

    public static KeyStroke getKeyStroke(String s) {
        if (s == null || s.isEmpty()) {
            return null;
        }
        StringTokenizer st = new StringTokenizer(s, " ");
        int mask = 0;
        boolean released = false;
        boolean typed = false;
        while (st.hasMoreTokens()) {
            String token = st.nextToken();
            if (typed) {
                return token.length() == 1 ? getKeyStroke(token.charAt(0)) : null;
            }
            switch (token.toLowerCase(Locale.ROOT)) {
                case "shift" -> mask |= InputEvent.SHIFT_DOWN_MASK;
                case "control", "ctrl" -> mask |= InputEvent.CTRL_DOWN_MASK;
                case "meta" -> mask |= InputEvent.META_DOWN_MASK;
                case "alt" -> mask |= InputEvent.ALT_DOWN_MASK;
                case "altgraph" -> mask |= InputEvent.ALT_GRAPH_DOWN_MASK;
                case "released" -> released = true;
                case "pressed" -> released = false;
                case "typed" -> typed = true;
                default -> {
                    try {
                        int code = KeyEvent.class.getField("VK_" + token).getInt(null);
                        return getKeyStroke(code, mask, released);
                    } catch (ReflectiveOperationException e) {
                        return null;
                    }
                }
            }
        }
        return null;
    }
}
