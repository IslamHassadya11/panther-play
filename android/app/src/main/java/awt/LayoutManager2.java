package awt;

/** Stands in for java.awt.LayoutManager2 on Android. */
public interface LayoutManager2 extends LayoutManager {
    void addLayoutComponent(Component comp, Object constraints);

    Dimension maximumLayoutSize(Container target);

    float getLayoutAlignmentX(Container target);

    float getLayoutAlignmentY(Container target);

    void invalidateLayout(Container target);

    @Override
    default void addLayoutComponent(String name, Component comp) {
        addLayoutComponent(comp, name);
    }
}
