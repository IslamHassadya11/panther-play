package swing;

import awt.Component;
import awt.Container;
import awt.EventQueue;
import awt.FontMetrics;
import awt.Graphics;
import awt.Point;
import awt.Rectangle;
import awt.Window;
import awt.event.ActionEvent;
import awt.event.InputEvent;
import awt.event.KeyEvent;
import awt.event.MouseEvent;
import awt.event.MouseWheelEvent;

import java.lang.reflect.InvocationTargetException;

/** Stands in for javax.swing.SwingUtilities on Android. */
public class SwingUtilities implements SwingConstants {
    private SwingUtilities() {
    }

    public static boolean isEventDispatchThread() {
        return EventQueue.isDispatchThread();
    }

    public static void invokeLater(Runnable doRun) {
        EventQueue.invokeLater(doRun);
    }

    public static void invokeAndWait(Runnable doRun) throws InterruptedException, InvocationTargetException {
        EventQueue.invokeAndWait(doRun);
    }

    public static boolean isLeftMouseButton(MouseEvent e) {
        return (e.getModifiersEx() & InputEvent.BUTTON1_DOWN_MASK) != 0 || e.getButton() == MouseEvent.BUTTON1;
    }

    public static boolean isMiddleMouseButton(MouseEvent e) {
        return e.getButton() == MouseEvent.BUTTON2;
    }

    public static boolean isRightMouseButton(MouseEvent e) {
        return e.getButton() == MouseEvent.BUTTON3;
    }

    // ------------------------------------------------------------------ tree

    public static Window getWindowAncestor(Component c) {
        for (Container p = c == null ? null : c.getParent(); p != null; p = p.getParent()) {
            if (p instanceof Window w) {
                return w;
            }
        }
        return null;
    }

    public static Window windowForComponent(Component c) {
        return getWindowAncestor(c);
    }

    public static Container getAncestorOfClass(Class<?> c, Component comp) {
        if (comp == null || c == null) {
            return null;
        }
        Container parent = comp.getParent();
        while (parent != null && !(c.isInstance(parent))) {
            parent = parent.getParent();
        }
        return parent;
    }

    public static Container getAncestorNamed(String name, Component comp) {
        if (comp == null || name == null) {
            return null;
        }
        Container parent = comp.getParent();
        while (parent != null && !(name.equals(parent.getName()))) {
            parent = parent.getParent();
        }
        return parent;
    }

    public static Component getRoot(Component c) {
        Component applet = null;
        for (Component p = c; p != null; p = p.getParent()) {
            if (p instanceof Window) {
                return p;
            }
            applet = p;
        }
        return applet;
    }

    public static JRootPane getRootPane(Component c) {
        if (c instanceof RootPaneContainer rpc) {
            return rpc.getRootPane();
        }
        for (; c != null; c = c.getParent()) {
            if (c instanceof JRootPane r) {
                return r;
            }
        }
        return null;
    }

    public static boolean isDescendingFrom(Component a, Component b) {
        if (a == b) {
            return true;
        }
        for (Container p = a.getParent(); p != null; p = p.getParent()) {
            if (p == b) {
                return true;
            }
        }
        return false;
    }

    public static Component getDeepestComponentAt(Component parent, int x, int y) {
        if (!parent.contains(x, y)) {
            return null;
        }
        if (parent instanceof Container k) {
            for (Component comp : k.getComponents()) {
                if (comp != null && comp.isVisible()) {
                    Point loc = comp.getLocation();
                    if (comp instanceof Container) {
                        comp = getDeepestComponentAt(comp, x - loc.x, y - loc.y);
                    } else {
                        comp = comp.getComponentAt(x - loc.x, y - loc.y);
                    }
                    if (comp != null && comp.isVisible()) {
                        return comp;
                    }
                }
            }
        }
        return parent;
    }

    public static Container getUnwrappedParent(Component component) {
        return component.getParent();
    }

    public static void updateComponentTreeUI(Component c) {
        if (c instanceof JComponent jc) {
            jc.updateUI();
        }
        if (c instanceof Container k) {
            for (Component child : k.getComponents()) {
                updateComponentTreeUI(child);
            }
        }
        c.invalidate();
        c.repaint();
    }

    // ------------------------------------------------------------------ coordinates

    public static Point convertPoint(Component source, Point aPoint, Component destination) {
        return convertPoint(source, aPoint.x, aPoint.y, destination);
    }

    public static Point convertPoint(Component source, int x, int y, Component destination) {
        if (source == null && destination == null) {
            return new Point(x, y);
        }
        Point p = new Point(x, y);
        if (source != null) {
            Point s = screenOf(source);
            p.translate(s.x, s.y);
        }
        if (destination != null) {
            Point d = screenOf(destination);
            p.translate(-d.x, -d.y);
        }
        return p;
    }

    private static Point screenOf(Component c) {
        int x = 0, y = 0;
        for (Component at = c; at != null; at = at.getParent()) {
            x += at.getX();
            y += at.getY();
            if (at instanceof Window) {
                break;
            }
        }
        return new Point(x, y);
    }

    public static Rectangle convertRectangle(Component source, Rectangle aRectangle, Component destination) {
        Point point = convertPoint(source, new Point(aRectangle.x, aRectangle.y), destination);
        return new Rectangle(point.x, point.y, aRectangle.width, aRectangle.height);
    }

    public static void convertPointToScreen(Point p, Component c) {
        Point s = screenOf(c);
        p.translate(s.x, s.y);
    }

    public static void convertPointFromScreen(Point p, Component c) {
        Point s = screenOf(c);
        p.translate(-s.x, -s.y);
    }

    public static MouseEvent convertMouseEvent(Component source, MouseEvent sourceEvent, Component destination) {
        Point p = convertPoint(source, new Point(sourceEvent.getX(), sourceEvent.getY()), destination);
        Component newSource = destination != null ? destination : source;
        if (sourceEvent instanceof MouseWheelEvent we) {
            return new MouseWheelEvent(newSource, we.getID(), we.getWhen(), we.getModifiersEx() | we.getModifiers(), p.x,
                    p.y, we.getXOnScreen(), we.getYOnScreen(), we.getClickCount(), we.isPopupTrigger(),
                    we.getScrollType(), we.getScrollAmount(), we.getWheelRotation(), we.getPreciseWheelRotation());
        }
        return new MouseEvent(newSource, sourceEvent.getID(), sourceEvent.getWhen(),
                sourceEvent.getModifiersEx() | sourceEvent.getModifiers(), p.x, p.y, sourceEvent.getXOnScreen(),
                sourceEvent.getYOnScreen(), sourceEvent.getClickCount(), sourceEvent.isPopupTrigger(),
                sourceEvent.getButton());
    }

    public static Rectangle computeIntersection(int x, int y, int width, int height, Rectangle dest) {
        int x1 = Math.max(x, dest.x);
        int x2 = Math.min(x + width, dest.x + dest.width);
        int y1 = Math.max(y, dest.y);
        int y2 = Math.min(y + height, dest.y + dest.height);
        if (((x2 - x1) < 0) || ((y2 - y1) < 0)) {
            dest.x = dest.y = dest.width = dest.height = 0;
        } else {
            dest.x = x1;
            dest.y = y1;
            dest.width = x2 - x1;
            dest.height = y2 - y1;
        }
        return dest;
    }

    public static Rectangle computeUnion(int x, int y, int width, int height, Rectangle dest) {
        int x1 = Math.min(x, dest.x);
        int x2 = Math.max(x + width, dest.x + dest.width);
        int y1 = Math.min(y, dest.y);
        int y2 = Math.max(y + height, dest.y + dest.height);
        dest.x = x1;
        dest.y = y1;
        dest.width = x2 - x1;
        dest.height = y2 - y1;
        return dest;
    }

    public static Rectangle calculateInnerArea(JComponent c, Rectangle r) {
        if (c == null) {
            return null;
        }
        Rectangle rect = r == null ? new Rectangle() : r;
        awt.Insets insets = c.getInsets();
        rect.x = insets.left;
        rect.y = insets.top;
        rect.width = c.getWidth() - insets.left - insets.right;
        rect.height = c.getHeight() - insets.top - insets.bottom;
        return rect;
    }

    // ------------------------------------------------------------------ actions

    public static boolean notifyAction(Action action, KeyStroke ks, KeyEvent event, Object sender, int modifiers) {
        if (action == null || !action.accept(sender)) {
            return false;
        }
        Object commandO = action.getValue(Action.ACTION_COMMAND_KEY);
        String command;
        if (commandO == null && !(action instanceof JComponentActionStandin)) {
            command = event.getKeyChar() != KeyEvent.CHAR_UNDEFINED ? String.valueOf(event.getKeyChar()) : null;
        } else {
            command = commandO == null ? null : commandO.toString();
        }
        action.actionPerformed(new ActionEvent(sender, ActionEvent.ACTION_PERFORMED, command, event.getWhen(), modifiers));
        return true;
    }

    /** Marks the actions made by registerKeyboardAction. */
    interface JComponentActionStandin {
    }

    // ------------------------------------------------------------------ text and labels

    public static int computeStringWidth(FontMetrics fm, String str) {
        return fm.stringWidth(str);
    }

    public static String layoutCompoundLabel(JComponent c, FontMetrics fm, String text, Icon icon,
                                             int verticalAlignment, int horizontalAlignment,
                                             int verticalTextPosition, int horizontalTextPosition, Rectangle viewR,
                                             Rectangle iconR, Rectangle textR, int textIconGap) {
        boolean orientationIsLeftToRight = true;
        int hAlign = horizontalAlignment;
        int hTextPos = horizontalTextPosition;
        if (c != null) {
            if (!(c.getComponentOrientation().isLeftToRight())) {
                orientationIsLeftToRight = false;
            }
        }
        switch (horizontalAlignment) {
            case LEADING -> hAlign = (orientationIsLeftToRight) ? LEFT : RIGHT;
            case TRAILING -> hAlign = (orientationIsLeftToRight) ? RIGHT : LEFT;
            default -> {
            }
        }
        switch (horizontalTextPosition) {
            case LEADING -> hTextPos = (orientationIsLeftToRight) ? LEFT : RIGHT;
            case TRAILING -> hTextPos = (orientationIsLeftToRight) ? RIGHT : LEFT;
            default -> {
            }
        }
        return layoutCompoundLabelImpl(c, fm, text, icon, verticalAlignment, hAlign, verticalTextPosition, hTextPos,
                viewR, iconR, textR, textIconGap);
    }

    public static String layoutCompoundLabel(FontMetrics fm, String text, Icon icon, int verticalAlignment,
                                             int horizontalAlignment, int verticalTextPosition,
                                             int horizontalTextPosition, Rectangle viewR, Rectangle iconR,
                                             Rectangle textR, int textIconGap) {
        return layoutCompoundLabelImpl(null, fm, text, icon, verticalAlignment, horizontalAlignment,
                verticalTextPosition, horizontalTextPosition, viewR, iconR, textR, textIconGap);
    }

    private static String layoutCompoundLabelImpl(JComponent c, FontMetrics fm, String text, Icon icon,
                                                  int verticalAlignment, int horizontalAlignment,
                                                  int verticalTextPosition, int horizontalTextPosition,
                                                  Rectangle viewR, Rectangle iconR, Rectangle textR,
                                                  int textIconGap) {
        if (icon != null) {
            iconR.width = icon.getIconWidth();
            iconR.height = icon.getIconHeight();
        } else {
            iconR.width = iconR.height = 0;
        }
        boolean textIsEmpty = (text == null) || text.equals("");
        int gap;
        swing.text.View v;
        if (textIsEmpty) {
            textR.width = textR.height = 0;
            text = "";
            gap = 0;
        } else {
            int availTextWidth;
            gap = (icon == null) ? 0 : textIconGap;
            if (horizontalTextPosition == CENTER) {
                availTextWidth = viewR.width;
            } else {
                availTextWidth = viewR.width - (iconR.width + gap);
            }
            v = (c != null) ? (swing.text.View) c.getClientProperty("html") : null;
            if (v != null) {
                textR.width = Math.min(availTextWidth, (int) v.getPreferredSpan(swing.text.View.X_AXIS));
                textR.height = (int) v.getPreferredSpan(swing.text.View.Y_AXIS);
            } else {
                textR.width = fm.stringWidth(text);
                if (textR.width > availTextWidth) {
                    text = clipString(fm, text, availTextWidth);
                    textR.width = fm.stringWidth(text);
                }
                textR.height = fm.getHeight();
            }
        }
        if (verticalTextPosition == TOP) {
            if (horizontalTextPosition != CENTER) {
                textR.y = 0;
            } else {
                textR.y = -(textR.height + gap);
            }
        } else if (verticalTextPosition == CENTER) {
            textR.y = (iconR.height / 2) - (textR.height / 2);
        } else {
            if (horizontalTextPosition != CENTER) {
                textR.y = iconR.height - textR.height;
            } else {
                textR.y = (iconR.height + gap);
            }
        }
        if (horizontalTextPosition == LEFT) {
            textR.x = -(textR.width + gap);
        } else if (horizontalTextPosition == CENTER) {
            textR.x = (iconR.width / 2) - (textR.width / 2);
        } else {
            textR.x = (iconR.width + gap);
        }
        int labelRx = Math.min(iconR.x, textR.x);
        int labelRwidth = Math.max(iconR.x + iconR.width, textR.x + textR.width) - labelRx;
        int labelRy = Math.min(iconR.y, textR.y);
        int labelRheight = Math.max(iconR.y + iconR.height, textR.y + textR.height) - labelRy;
        int dx, dy;
        if (verticalAlignment == TOP) {
            dy = viewR.y - labelRy;
        } else if (verticalAlignment == CENTER) {
            dy = (viewR.y + (viewR.height / 2)) - (labelRy + (labelRheight / 2));
        } else {
            dy = (viewR.y + viewR.height) - (labelRy + labelRheight);
        }
        if (horizontalAlignment == LEFT) {
            dx = viewR.x - labelRx;
        } else if (horizontalAlignment == RIGHT) {
            dx = (viewR.x + viewR.width) - (labelRx + labelRwidth);
        } else {
            dx = (viewR.x + (viewR.width / 2)) - (labelRx + (labelRwidth / 2));
        }
        textR.x += dx;
        textR.y += dy;
        iconR.x += dx;
        iconR.y += dy;
        return text;
    }

    /** The text cut to fit, ending in "...", as Swing does. */
    public static String clipString(FontMetrics fm, String string, int availTextWidth) {
        String clipString = "...";
        availTextWidth -= fm.stringWidth(clipString);
        if (availTextWidth <= 0) {
            return clipString;
        }
        int width = 0;
        int i = 0;
        for (; i < string.length(); i++) {
            width = fm.stringWidth(string.substring(0, i + 1));
            if (width > availTextWidth) {
                break;
            }
        }
        return string.substring(0, i) + clipString;
    }

    public static void paintComponent(Graphics g, Component c, Container p, int x, int y, int w, int h) {
        getCellRendererPane(c, p).paintComponent(g, c, p, x, y, w, h, false);
    }

    public static void paintComponent(Graphics g, Component c, Container p, Rectangle r) {
        paintComponent(g, c, p, r.x, r.y, r.width, r.height);
    }

    private static CellRendererPane getCellRendererPane(Component c, Container p) {
        Container shell = c.getParent();
        if (shell instanceof CellRendererPane crp) {
            if (crp.getParent() != p) {
                p.add(crp);
            }
            return crp;
        }
        CellRendererPane crp = new CellRendererPane();
        crp.add(c);
        p.add(crp);
        return crp;
    }
}
