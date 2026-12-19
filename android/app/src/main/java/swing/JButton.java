package swing;

/** Stands in for javax.swing.JButton on Android. */
public class JButton extends AbstractButton {
    public JButton() {
        this(null, null);
    }

    public JButton(Icon icon) {
        this(null, icon);
    }

    public JButton(String text) {
        this(text, null);
    }

    public JButton(Action a) {
        this();
        setAction(a);
    }

    public JButton(String text, Icon icon) {
        setModel(new DefaultButtonModel());
        init(text, icon);
    }

    @Override
    public String getUIClassID() {
        return "ButtonUI";
    }

    public boolean isDefaultButton() {
        JRootPane root = SwingUtilities.getRootPane(this);
        return root != null && root.getDefaultButton() == this;
    }

    public boolean isDefaultCapable() {
        return true;
    }

    public void setDefaultCapable(boolean defaultCapable) {
    }
}
