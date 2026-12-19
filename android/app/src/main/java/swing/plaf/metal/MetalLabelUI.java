package swing.plaf.metal;

import awt.Graphics;
import swing.JComponent;
import swing.JLabel;
import swing.UIManager;
import swing.plaf.ComponentUI;
import swing.plaf.basic.BasicLabelUI;

/** Stands in for javax.swing.plaf.metal.MetalLabelUI on Android. */
public class MetalLabelUI extends BasicLabelUI {
    protected static MetalLabelUI metalLabelUI = new MetalLabelUI();

    public static ComponentUI createUI(JComponent c) {
        return metalLabelUI;
    }

    @Override
    protected void paintDisabledText(JLabel l, Graphics g, String s, int textX, int textY) {
        g.setColor(UIManager.getColor("Label.disabledForeground"));
        g.drawString(s, textX, textY);
    }
}
