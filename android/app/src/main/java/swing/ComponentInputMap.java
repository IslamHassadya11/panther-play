package swing;

/** Stands in for javax.swing.ComponentInputMap on Android. */
public class ComponentInputMap extends InputMap {
    private final JComponent component;

    public ComponentInputMap(JComponent component) {
        this.component = component;
    }

    public JComponent getComponent() {
        return component;
    }
}
