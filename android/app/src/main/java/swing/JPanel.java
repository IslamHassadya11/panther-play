package swing;

import awt.FlowLayout;
import awt.LayoutManager;

/** Stands in for javax.swing.JPanel on Android. */
public class JPanel extends JComponent {
    public JPanel(LayoutManager layout, boolean isDoubleBuffered) {
        setLayout(layout);
        setDoubleBuffered(isDoubleBuffered);
        updateUI();
    }

    public JPanel(LayoutManager layout) {
        this(layout, true);
    }

    public JPanel(boolean isDoubleBuffered) {
        this(new FlowLayout(), isDoubleBuffered);
    }

    public JPanel() {
        this(true);
    }

    @Override
    public void updateUI() {
        LookAndFeel.installColorsAndFont(this, "Panel.background", "Panel.foreground", "Panel.font");
        LookAndFeel.installProperty(this, "opaque", Boolean.TRUE);
    }

    @Override
    public String getUIClassID() {
        return "PanelUI";
    }
}
