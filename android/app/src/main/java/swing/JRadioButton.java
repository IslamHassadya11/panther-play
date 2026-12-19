package swing;

/** Stands in for javax.swing.JRadioButton on Android. */
public class JRadioButton extends JToggleButton {
    public JRadioButton() {
        this(null, null, false);
    }

    public JRadioButton(String text) {
        this(text, null, false);
    }

    public JRadioButton(String text, boolean selected) {
        this(text, null, selected);
    }

    public JRadioButton(String text, Icon icon, boolean selected) {
        super(text, icon, selected);
        setBorderPainted(false);
        setHorizontalAlignment(LEADING);
    }

    @Override
    String prefix() {
        return "RadioButton";
    }
}
