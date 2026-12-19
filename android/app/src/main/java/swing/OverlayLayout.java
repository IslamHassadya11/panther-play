package swing;

import awt.Component;
import awt.Container;
import awt.Dimension;
import awt.Insets;
import awt.LayoutManager2;

/** Stands in for javax.swing.OverlayLayout on Android (the same arithmetic as Java). */
public class OverlayLayout implements LayoutManager2, java.io.Serializable {
    private final Container target;
    private SizeRequirements[] xChildren;
    private SizeRequirements[] yChildren;
    private SizeRequirements xTotal;
    private SizeRequirements yTotal;

    public OverlayLayout(Container target) {
        this.target = target;
    }

    public final Container getTarget() {
        return target;
    }

    @Override
    public void invalidateLayout(Container target) {
        xChildren = null;
        yChildren = null;
        xTotal = null;
        yTotal = null;
    }

    @Override
    public void addLayoutComponent(String name, Component comp) {
        invalidateLayout(comp.getParent());
    }

    @Override
    public void removeLayoutComponent(Component comp) {
        invalidateLayout(comp.getParent());
    }

    @Override
    public void addLayoutComponent(Component comp, Object constraints) {
        invalidateLayout(comp.getParent());
    }

    private Dimension total(Container target, int which) {
        checkRequests();
        Dimension size = which == 0 ? new Dimension(xTotal.preferred, yTotal.preferred)
                : which == 1 ? new Dimension(xTotal.minimum, yTotal.minimum) : new Dimension(xTotal.maximum, yTotal.maximum);
        Insets insets = target.getInsets();
        size.width = (int) Math.min((long) size.width + insets.left + insets.right, Integer.MAX_VALUE);
        size.height = (int) Math.min((long) size.height + insets.top + insets.bottom, Integer.MAX_VALUE);
        return size;
    }

    @Override
    public Dimension preferredLayoutSize(Container target) {
        return total(target, 0);
    }

    @Override
    public Dimension minimumLayoutSize(Container target) {
        return total(target, 1);
    }

    @Override
    public Dimension maximumLayoutSize(Container target) {
        return total(target, 2);
    }

    @Override
    public float getLayoutAlignmentX(Container target) {
        checkRequests();
        return xTotal.alignment;
    }

    @Override
    public float getLayoutAlignmentY(Container target) {
        checkRequests();
        return yTotal.alignment;
    }

    @Override
    public void layoutContainer(Container target) {
        checkRequests();
        int nChildren = target.getComponentCount();
        int[] xOffsets = new int[nChildren];
        int[] xSpans = new int[nChildren];
        int[] yOffsets = new int[nChildren];
        int[] ySpans = new int[nChildren];
        Dimension alloc = target.getSize();
        Insets in = target.getInsets();
        alloc.width -= in.left + in.right;
        alloc.height -= in.top + in.bottom;
        SizeRequirements.calculateAlignedPositions(alloc.width, xTotal, xChildren, xOffsets, xSpans);
        SizeRequirements.calculateAlignedPositions(alloc.height, yTotal, yChildren, yOffsets, ySpans);
        for (int i = 0; i < nChildren; i++) {
            target.getComponent(i).setBounds(in.left + xOffsets[i], in.top + yOffsets[i], xSpans[i], ySpans[i]);
        }
    }

    private void checkRequests() {
        if (xChildren == null || yChildren == null) {
            int n = target.getComponentCount();
            xChildren = new SizeRequirements[n];
            yChildren = new SizeRequirements[n];
            for (int i = 0; i < n; i++) {
                Component c = target.getComponent(i);
                Dimension min = c.getMinimumSize();
                Dimension typ = c.getPreferredSize();
                Dimension max = c.getMaximumSize();
                xChildren[i] = new SizeRequirements(min.width, typ.width, max.width, c.getAlignmentX());
                yChildren[i] = new SizeRequirements(min.height, typ.height, max.height, c.getAlignmentY());
            }
            xTotal = SizeRequirements.getAlignedSizeRequirements(xChildren);
            yTotal = SizeRequirements.getAlignedSizeRequirements(yChildren);
        }
    }
}
