package swing;

/** Stands in for javax.swing.JToolTip on Android. */
public class JToolTip extends JComponent {
    private String tipText;
    private JComponent component;

    public JToolTip() {
        setOpaque(true);
    }

    public void setTipText(String tipText) {
        this.tipText = tipText;
    }

    public String getTipText() {
        return tipText;
    }

    public void setComponent(JComponent c) {
        component = c;
    }

    public JComponent getComponent() {
        return component;
    }
}
