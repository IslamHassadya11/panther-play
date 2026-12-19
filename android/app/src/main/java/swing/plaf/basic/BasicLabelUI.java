package swing.plaf.basic;

import awt.Color;
import awt.Dimension;
import awt.FontMetrics;
import awt.Graphics;
import awt.Insets;
import awt.Rectangle;
import swing.Icon;
import swing.JComponent;
import swing.JLabel;
import swing.LookAndFeel;
import swing.SwingUtilities;
import swing.plaf.ComponentUI;
import swing.plaf.LabelUI;
import swing.text.View;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

/** Stands in for javax.swing.plaf.basic.BasicLabelUI on Android (the same layout and drawing as Java). */
public class BasicLabelUI extends LabelUI implements PropertyChangeListener {
    protected static BasicLabelUI labelUI = new BasicLabelUI();
    private final Rectangle paintIconR = new Rectangle();
    private final Rectangle paintTextR = new Rectangle();
    private final Rectangle paintViewR = new Rectangle();

    public static ComponentUI createUI(JComponent c) {
        return labelUI;
    }

    protected String layoutCL(JLabel label, FontMetrics fontMetrics, String text, Icon icon, Rectangle viewR,
                              Rectangle iconR, Rectangle textR) {
        return SwingUtilities.layoutCompoundLabel(label, fontMetrics, text, icon, label.getVerticalAlignment(),
                label.getHorizontalAlignment(), label.getVerticalTextPosition(), label.getHorizontalTextPosition(),
                viewR, iconR, textR, label.getIconTextGap());
    }

    protected void paintEnabledText(JLabel l, Graphics g, String s, int textX, int textY) {
        g.setColor(l.getForeground());
        g.drawString(s, textX, textY);
    }

    protected void paintDisabledText(JLabel l, Graphics g, String s, int textX, int textY) {
        Color background = l.getBackground();
        g.setColor(background.brighter());
        g.drawString(s, textX + 1, textY + 1);
        g.setColor(background.darker());
        g.drawString(s, textX, textY);
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        JLabel label = (JLabel) c;
        String text = label.getText();
        Icon icon = (label.isEnabled()) ? label.getIcon() : label.getDisabledIcon();
        if ((icon == null) && (text == null)) {
            return;
        }
        FontMetrics fm = label.getFontMetrics(g.getFont());
        String clippedText = layout(label, fm, c.getWidth(), c.getHeight());
        if (icon != null) {
            icon.paintIcon(c, g, paintIconR.x, paintIconR.y);
        }
        if (text != null) {
            View v = (View) c.getClientProperty(BasicHTML.propertyKey);
            if (v != null) {
                v.paint(g, paintTextR);
            } else {
                int textX = paintTextR.x;
                int textY = paintTextR.y + fm.getAscent();
                if (label.isEnabled()) {
                    paintEnabledText(label, g, clippedText, textX, textY);
                } else {
                    paintDisabledText(label, g, clippedText, textX, textY);
                }
            }
        }
    }

    private String layout(JLabel label, FontMetrics fm, int width, int height) {
        Insets insets = label.getInsets(null);
        String text = label.getText();
        Icon icon = (label.isEnabled()) ? label.getIcon() : label.getDisabledIcon();
        paintViewR.x = insets.left;
        paintViewR.y = insets.top;
        paintViewR.width = width - (insets.left + insets.right);
        paintViewR.height = height - (insets.top + insets.bottom);
        paintIconR.x = paintIconR.y = paintIconR.width = paintIconR.height = 0;
        paintTextR.x = paintTextR.y = paintTextR.width = paintTextR.height = 0;
        return layoutCL(label, fm, text, icon, paintViewR, paintIconR, paintTextR);
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        JLabel label = (JLabel) c;
        String text = label.getText();
        Icon icon = (label.isEnabled()) ? label.getIcon() : label.getDisabledIcon();
        Insets insets = label.getInsets(null);
        awt.Font font = label.getFont();
        int dx = insets.left + insets.right;
        int dy = insets.top + insets.bottom;
        if ((icon == null) && ((text == null) || (font == null))) {
            return new Dimension(dx, dy);
        } else if ((text == null) || ((icon != null) && (font == null))) {
            return new Dimension(icon.getIconWidth() + dx, icon.getIconHeight() + dy);
        } else {
            FontMetrics fm = label.getFontMetrics(font);
            Rectangle iconR = new Rectangle();
            Rectangle textR = new Rectangle();
            Rectangle viewR = new Rectangle();
            iconR.x = iconR.y = iconR.width = iconR.height = 0;
            textR.x = textR.y = textR.width = textR.height = 0;
            viewR.x = dx;
            viewR.y = dy;
            viewR.width = viewR.height = Short.MAX_VALUE;
            layoutCL(label, fm, text, icon, viewR, iconR, textR);
            int x1 = Math.min(iconR.x, textR.x);
            int x2 = Math.max(iconR.x + iconR.width, textR.x + textR.width);
            int y1 = Math.min(iconR.y, textR.y);
            int y2 = Math.max(iconR.y + iconR.height, textR.y + textR.height);
            Dimension rv = new Dimension(x2 - x1, y2 - y1);
            rv.width += dx;
            rv.height += dy;
            return rv;
        }
    }

    @Override
    public Dimension getMinimumSize(JComponent c) {
        Dimension d = getPreferredSize(c);
        View v = (View) c.getClientProperty(BasicHTML.propertyKey);
        if (v != null) {
            d.width -= v.getPreferredSpan(View.X_AXIS) - v.getMinimumSpan(View.X_AXIS);
        }
        return d;
    }

    @Override
    public Dimension getMaximumSize(JComponent c) {
        Dimension d = getPreferredSize(c);
        View v = (View) c.getClientProperty(BasicHTML.propertyKey);
        if (v != null) {
            d.width += v.getMaximumSpan(View.X_AXIS) - v.getPreferredSpan(View.X_AXIS);
        }
        return d;
    }

    @Override
    public void installUI(JComponent c) {
        installDefaults((JLabel) c);
        installListeners((JLabel) c);
        BasicHTML.updateRenderer(c, ((JLabel) c).getText());
    }

    @Override
    public void uninstallUI(JComponent c) {
        c.removePropertyChangeListener(this);
        BasicHTML.updateRenderer(c, "");
    }

    protected void installDefaults(JLabel c) {
        LookAndFeel.installColorsAndFont(c, "Label.background", "Label.foreground", "Label.font");
        LookAndFeel.installProperty(c, "opaque", Boolean.FALSE);
    }

    protected void installListeners(JLabel c) {
        c.removePropertyChangeListener(this);
        c.addPropertyChangeListener(this);
    }

    @Override
    public void propertyChange(PropertyChangeEvent e) {
        String name = e.getPropertyName();
        if ("text".equals(name) || "font".equals(name) || "foreground".equals(name)) {
            JLabel lbl = (JLabel) e.getSource();
            BasicHTML.updateRenderer(lbl, lbl.getText());
        }
    }
}
