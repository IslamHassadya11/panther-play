package awt;

import java.util.Hashtable;

/** Stands in for java.awt.GridBagLayout on Android, with Java's own arithmetic. */
public class GridBagLayout implements LayoutManager2, java.io.Serializable {
    protected static final int MAXGRIDSIZE = 512;
    protected static final int MINSIZE = 1;
    protected static final int PREFERREDSIZE = 2;

    protected Hashtable<Component, GridBagConstraints> comptable = new Hashtable<>();
    protected GridBagConstraints defaultConstraints = new GridBagConstraints();
    protected Object layoutInfo;
    public int[] columnWidths;
    public int[] rowHeights;
    public double[] columnWeights;
    public double[] rowWeights;
    private boolean rightToLeft;

    private static final class Info {
        int width;
        int height;
        int startx;
        int starty;
        int[] minWidth;
        int[] minHeight;
        double[] weightX;
        double[] weightY;
    }

    public GridBagLayout() {
    }

    public void setConstraints(Component comp, GridBagConstraints constraints) {
        comptable.put(comp, (GridBagConstraints) constraints.clone());
    }

    public GridBagConstraints getConstraints(Component comp) {
        GridBagConstraints constraints = comptable.get(comp);
        if (constraints == null) {
            setConstraints(comp, defaultConstraints);
            constraints = comptable.get(comp);
        }
        return (GridBagConstraints) constraints.clone();
    }

    protected GridBagConstraints lookupConstraints(Component comp) {
        GridBagConstraints constraints = comptable.get(comp);
        if (constraints == null) {
            setConstraints(comp, defaultConstraints);
            constraints = comptable.get(comp);
        }
        return constraints;
    }

    private void removeConstraints(Component comp) {
        comptable.remove(comp);
    }

    public Point getLayoutOrigin() {
        Point origin = new Point(0, 0);
        if (layoutInfo instanceof Info info) {
            origin.x = info.startx;
            origin.y = info.starty;
        }
        return origin;
    }

    public int[][] getLayoutDimensions() {
        if (!(layoutInfo instanceof Info info)) {
            return new int[2][0];
        }
        int[][] dim = new int[2][];
        dim[0] = new int[info.width];
        dim[1] = new int[info.height];
        System.arraycopy(info.minWidth, 0, dim[0], 0, info.width);
        System.arraycopy(info.minHeight, 0, dim[1], 0, info.height);
        return dim;
    }

    public double[][] getLayoutWeights() {
        if (!(layoutInfo instanceof Info info)) {
            return new double[2][0];
        }
        double[][] weights = new double[2][];
        weights[0] = new double[info.width];
        weights[1] = new double[info.height];
        System.arraycopy(info.weightX, 0, weights[0], 0, info.width);
        System.arraycopy(info.weightY, 0, weights[1], 0, info.height);
        return weights;
    }

    @Override
    public void addLayoutComponent(String name, Component comp) {
    }

    @Override
    public void addLayoutComponent(Component comp, Object constraints) {
        if (constraints instanceof GridBagConstraints gbc) {
            setConstraints(comp, gbc);
        } else if (constraints != null) {
            throw new IllegalArgumentException("cannot add to layout: constraints must be a GridBagConstraint");
        }
    }

    @Override
    public void removeLayoutComponent(Component comp) {
        removeConstraints(comp);
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        return getMinSize(parent, getLayoutInfo(parent, PREFERREDSIZE));
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return getMinSize(parent, getLayoutInfo(parent, MINSIZE));
    }

    @Override
    public Dimension maximumLayoutSize(Container target) {
        return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    @Override
    public float getLayoutAlignmentX(Container parent) {
        return 0.5f;
    }

    @Override
    public float getLayoutAlignmentY(Container parent) {
        return 0.5f;
    }

    @Override
    public void invalidateLayout(Container target) {
    }

    @Override
    public void layoutContainer(Container parent) {
        arrangeGrid(parent);
    }

    private static int[] grow(int[] a, int n) {
        if (a.length >= n) {
            return a;
        }
        int[] b = new int[Math.max(n, a.length * 2)];
        System.arraycopy(a, 0, b, 0, a.length);
        return b;
    }

    private Info getLayoutInfo(Container parent, int sizeflag) {
        synchronized (parent.getTreeLock()) {
            Info r;
            Component comp;
            GridBagConstraints constraints;
            Dimension d;
            Component[] components = parent.getComponents();
            int layoutWidth, layoutHeight;
            int[] xMaxArray = new int[16];
            int[] yMaxArray = new int[16];
            int compindex, i, k, px, py, pixelsDiff, nextSize;
            int curX = 0;
            int curY = 0;
            int curWidth = 1;
            int curHeight = 1;
            int curRow, curCol;
            double weightDiff, weight;
            int maximumArrayXIndex = 0;
            int maximumArrayYIndex = 0;

            layoutWidth = layoutHeight = 0;
            curRow = curCol = -1;
            for (compindex = 0; compindex < components.length; compindex++) {
                comp = components[compindex];
                if (!comp.isVisible()) {
                    continue;
                }
                constraints = lookupConstraints(comp);
                curX = constraints.gridx;
                curY = constraints.gridy;
                curWidth = constraints.gridwidth;
                if (curWidth <= 0) {
                    curWidth = 1;
                }
                curHeight = constraints.gridheight;
                if (curHeight <= 0) {
                    curHeight = 1;
                }
                if (curX < 0 && curY < 0) {
                    if (curRow >= 0) {
                        curY = curRow;
                    } else if (curCol >= 0) {
                        curX = curCol;
                    } else {
                        curY = 0;
                    }
                }
                if (curX < 0) {
                    px = 0;
                    yMaxArray = grow(yMaxArray, curY + curHeight + 1);
                    xMaxArray = grow(xMaxArray, curY + curHeight + 1);
                    for (i = curY; i < (curY + curHeight); i++) {
                        px = Math.max(px, xMaxArray[i]);
                    }
                    curX = px - curX - 1;
                    if (curX < 0) {
                        curX = 0;
                    }
                } else if (curY < 0) {
                    py = 0;
                    yMaxArray = grow(yMaxArray, curX + curWidth + 1);
                    for (i = curX; i < (curX + curWidth); i++) {
                        py = Math.max(py, yMaxArray[i]);
                    }
                    curY = py - curY - 1;
                    if (curY < 0) {
                        curY = 0;
                    }
                }
                px = curX + curWidth;
                py = curY + curHeight;
                yMaxArray = grow(yMaxArray, px + 1);
                xMaxArray = grow(xMaxArray, py + 1);
                for (i = curX; i < px; i++) {
                    yMaxArray[i] = py;
                }
                for (i = curY; i < py; i++) {
                    xMaxArray[i] = px;
                }
                if (layoutWidth < px) {
                    layoutWidth = px;
                }
                if (layoutHeight < py) {
                    layoutHeight = py;
                }
                maximumArrayXIndex = Math.max(maximumArrayXIndex, px);
                maximumArrayYIndex = Math.max(maximumArrayYIndex, py);
                if (sizeflag == PREFERREDSIZE) {
                    d = comp.getPreferredSize();
                } else {
                    d = comp.getMinimumSize();
                }
                constraints.minWidth = d.width;
                constraints.minHeight = d.height;
                if (constraints.gridheight == 0 && constraints.gridwidth == 0) {
                    curRow = curCol = -1;
                }
                if (constraints.gridheight == 0 && curRow < 0) {
                    curCol = curX + curWidth;
                } else if (constraints.gridwidth == 0 && curCol < 0) {
                    curRow = curY + curHeight;
                }
            }

            if (columnWidths != null && layoutWidth < columnWidths.length) {
                layoutWidth = columnWidths.length;
            }
            if (rowHeights != null && layoutHeight < rowHeights.length) {
                layoutHeight = rowHeights.length;
            }

            r = new Info();
            r.width = layoutWidth;
            r.height = layoutHeight;
            r.minWidth = new int[layoutWidth];
            r.minHeight = new int[layoutHeight];
            r.weightX = new double[layoutWidth];
            r.weightY = new double[layoutHeight];

            curRow = curCol = -1;
            xMaxArray = new int[Math.max(16, layoutHeight + 1)];
            yMaxArray = new int[Math.max(16, layoutWidth + 1)];
            for (compindex = 0; compindex < components.length; compindex++) {
                comp = components[compindex];
                if (!comp.isVisible()) {
                    continue;
                }
                constraints = lookupConstraints(comp);
                curX = constraints.gridx;
                curY = constraints.gridy;
                curWidth = constraints.gridwidth;
                curHeight = constraints.gridheight;
                if (curX < 0 && curY < 0) {
                    if (curRow >= 0) {
                        curY = curRow;
                    } else if (curCol >= 0) {
                        curX = curCol;
                    } else {
                        curY = 0;
                    }
                }
                if (curX < 0) {
                    if (curHeight <= 0) {
                        curHeight += r.height - curY;
                        if (curHeight < 1) {
                            curHeight = 1;
                        }
                    }
                    px = 0;
                    xMaxArray = grow(xMaxArray, curY + curHeight + 1);
                    for (i = curY; i < (curY + curHeight); i++) {
                        px = Math.max(px, xMaxArray[i]);
                    }
                    curX = px - curX - 1;
                    if (curX < 0) {
                        curX = 0;
                    }
                } else if (curY < 0) {
                    if (curWidth <= 0) {
                        curWidth += r.width - curX;
                        if (curWidth < 1) {
                            curWidth = 1;
                        }
                    }
                    py = 0;
                    yMaxArray = grow(yMaxArray, curX + curWidth + 1);
                    for (i = curX; i < (curX + curWidth); i++) {
                        py = Math.max(py, yMaxArray[i]);
                    }
                    curY = py - curY - 1;
                    if (curY < 0) {
                        curY = 0;
                    }
                }
                if (curWidth <= 0) {
                    curWidth += r.width - curX;
                    if (curWidth < 1) {
                        curWidth = 1;
                    }
                }
                if (curHeight <= 0) {
                    curHeight += r.height - curY;
                    if (curHeight < 1) {
                        curHeight = 1;
                    }
                }
                px = curX + curWidth;
                py = curY + curHeight;
                yMaxArray = grow(yMaxArray, px + 1);
                xMaxArray = grow(xMaxArray, py + 1);
                for (i = curX; i < px; i++) {
                    yMaxArray[i] = py;
                }
                for (i = curY; i < py; i++) {
                    xMaxArray[i] = px;
                }
                if (constraints.gridheight == 0 && constraints.gridwidth == 0) {
                    curRow = curCol = -1;
                }
                if (constraints.gridheight == 0 && curRow < 0) {
                    curCol = curX + curWidth;
                } else if (constraints.gridwidth == 0 && curCol < 0) {
                    curRow = curY + curHeight;
                }
                constraints.tempX = curX;
                constraints.tempY = curY;
                constraints.tempWidth = curWidth;
                constraints.tempHeight = curHeight;
            }

            if (columnWidths != null) {
                System.arraycopy(columnWidths, 0, r.minWidth, 0, Math.min(columnWidths.length, r.minWidth.length));
            }
            if (rowHeights != null) {
                System.arraycopy(rowHeights, 0, r.minHeight, 0, Math.min(rowHeights.length, r.minHeight.length));
            }
            if (columnWeights != null) {
                System.arraycopy(columnWeights, 0, r.weightX, 0, Math.min(r.weightX.length, columnWeights.length));
            }
            if (rowWeights != null) {
                System.arraycopy(rowWeights, 0, r.weightY, 0, Math.min(r.weightY.length, rowWeights.length));
            }

            nextSize = Integer.MAX_VALUE;
            for (i = 1; i != Integer.MAX_VALUE; i = nextSize, nextSize = Integer.MAX_VALUE) {
                for (compindex = 0; compindex < components.length; compindex++) {
                    comp = components[compindex];
                    if (!comp.isVisible()) {
                        continue;
                    }
                    constraints = lookupConstraints(comp);
                    if (constraints.tempWidth == i) {
                        px = constraints.tempX + constraints.tempWidth;
                        weightDiff = constraints.weightx;
                        for (k = constraints.tempX; k < px; k++) {
                            weightDiff -= r.weightX[k];
                        }
                        if (weightDiff > 0.0) {
                            weight = 0.0;
                            for (k = constraints.tempX; k < px; k++) {
                                weight += r.weightX[k];
                            }
                            for (k = constraints.tempX; weight > 0.0 && k < px; k++) {
                                double wt = r.weightX[k];
                                double dx = (wt * weightDiff) / weight;
                                r.weightX[k] += dx;
                                weightDiff -= dx;
                                weight -= wt;
                            }
                            r.weightX[px - 1] += weightDiff;
                        }
                        pixelsDiff = constraints.minWidth + constraints.ipadx + constraints.insets.left
                                + constraints.insets.right;
                        for (k = constraints.tempX; k < px; k++) {
                            pixelsDiff -= r.minWidth[k];
                        }
                        if (pixelsDiff > 0) {
                            weight = 0.0;
                            for (k = constraints.tempX; k < px; k++) {
                                weight += r.weightX[k];
                            }
                            for (k = constraints.tempX; weight > 0.0 && k < px; k++) {
                                double wt = r.weightX[k];
                                int dx = (int) ((wt * ((double) pixelsDiff)) / weight);
                                r.minWidth[k] += dx;
                                pixelsDiff -= dx;
                                weight -= wt;
                            }
                            r.minWidth[px - 1] += pixelsDiff;
                        }
                    } else if (constraints.tempWidth > i && constraints.tempWidth < nextSize) {
                        nextSize = constraints.tempWidth;
                    }

                    if (constraints.tempHeight == i) {
                        py = constraints.tempY + constraints.tempHeight;
                        weightDiff = constraints.weighty;
                        for (k = constraints.tempY; k < py; k++) {
                            weightDiff -= r.weightY[k];
                        }
                        if (weightDiff > 0.0) {
                            weight = 0.0;
                            for (k = constraints.tempY; k < py; k++) {
                                weight += r.weightY[k];
                            }
                            for (k = constraints.tempY; weight > 0.0 && k < py; k++) {
                                double wt = r.weightY[k];
                                double dy = (wt * weightDiff) / weight;
                                r.weightY[k] += dy;
                                weightDiff -= dy;
                                weight -= wt;
                            }
                            r.weightY[py - 1] += weightDiff;
                        }
                        pixelsDiff = constraints.minHeight + constraints.ipady + constraints.insets.top
                                + constraints.insets.bottom;
                        for (k = constraints.tempY; k < py; k++) {
                            pixelsDiff -= r.minHeight[k];
                        }
                        if (pixelsDiff > 0) {
                            weight = 0.0;
                            for (k = constraints.tempY; k < py; k++) {
                                weight += r.weightY[k];
                            }
                            for (k = constraints.tempY; weight > 0.0 && k < py; k++) {
                                double wt = r.weightY[k];
                                int dy = (int) ((wt * ((double) pixelsDiff)) / weight);
                                r.minHeight[k] += dy;
                                pixelsDiff -= dy;
                                weight -= wt;
                            }
                            r.minHeight[py - 1] += pixelsDiff;
                        }
                    } else if (constraints.tempHeight > i && constraints.tempHeight < nextSize) {
                        nextSize = constraints.tempHeight;
                    }
                }
            }
            return r;
        }
    }

    private void adjustForGravity(GridBagConstraints constraints, Rectangle r) {
        int diffx, diffy;
        if (!rightToLeft) {
            r.x += constraints.insets.left;
        } else {
            r.x -= r.width - constraints.insets.right;
        }
        r.width -= (constraints.insets.left + constraints.insets.right);
        r.y += constraints.insets.top;
        r.height -= (constraints.insets.top + constraints.insets.bottom);
        diffx = 0;
        if ((constraints.fill != GridBagConstraints.HORIZONTAL && constraints.fill != GridBagConstraints.BOTH)
                && (r.width > (constraints.minWidth + constraints.ipadx))) {
            diffx = r.width - (constraints.minWidth + constraints.ipadx);
            r.width = constraints.minWidth + constraints.ipadx;
        }
        diffy = 0;
        if ((constraints.fill != GridBagConstraints.VERTICAL && constraints.fill != GridBagConstraints.BOTH)
                && (r.height > (constraints.minHeight + constraints.ipady))) {
            diffy = r.height - (constraints.minHeight + constraints.ipady);
            r.height = constraints.minHeight + constraints.ipady;
        }
        int anchor = constraints.anchor;
        if (anchor >= GridBagConstraints.BASELINE) {
            anchor = switch (anchor & 0xf00) {
                case GridBagConstraints.ABOVE_BASELINE, GridBagConstraints.ABOVE_BASELINE_LEADING,
                        GridBagConstraints.ABOVE_BASELINE_TRAILING -> GridBagConstraints.NORTH;
                case GridBagConstraints.BELOW_BASELINE, GridBagConstraints.BELOW_BASELINE_LEADING,
                        GridBagConstraints.BELOW_BASELINE_TRAILING -> GridBagConstraints.SOUTH;
                default -> GridBagConstraints.CENTER;
            };
        }
        switch (anchor) {
            case GridBagConstraints.CENTER -> {
                r.x += diffx / 2;
                r.y += diffy / 2;
            }
            case GridBagConstraints.PAGE_START, GridBagConstraints.NORTH -> r.x += diffx / 2;
            case GridBagConstraints.NORTHEAST -> r.x += diffx;
            case GridBagConstraints.EAST -> {
                r.x += diffx;
                r.y += diffy / 2;
            }
            case GridBagConstraints.SOUTHEAST -> {
                r.x += diffx;
                r.y += diffy;
            }
            case GridBagConstraints.PAGE_END, GridBagConstraints.SOUTH -> {
                r.x += diffx / 2;
                r.y += diffy;
            }
            case GridBagConstraints.SOUTHWEST -> r.y += diffy;
            case GridBagConstraints.WEST -> r.y += diffy / 2;
            case GridBagConstraints.NORTHWEST -> {
            }
            case GridBagConstraints.LINE_START -> {
                if (rightToLeft) {
                    r.x += diffx;
                }
                r.y += diffy / 2;
            }
            case GridBagConstraints.LINE_END -> {
                if (!rightToLeft) {
                    r.x += diffx;
                }
                r.y += diffy / 2;
            }
            case GridBagConstraints.FIRST_LINE_START -> {
                if (rightToLeft) {
                    r.x += diffx;
                }
            }
            case GridBagConstraints.FIRST_LINE_END -> {
                if (!rightToLeft) {
                    r.x += diffx;
                }
            }
            case GridBagConstraints.LAST_LINE_START -> {
                if (rightToLeft) {
                    r.x += diffx;
                }
                r.y += diffy;
            }
            case GridBagConstraints.LAST_LINE_END -> {
                if (!rightToLeft) {
                    r.x += diffx;
                }
                r.y += diffy;
            }
            default -> throw new IllegalArgumentException("illegal anchor value");
        }
    }

    private Dimension getMinSize(Container parent, Info info) {
        Dimension d = new Dimension();
        int i, t;
        Insets insets = parent.getInsets();
        t = 0;
        for (i = 0; i < info.width; i++) {
            t += info.minWidth[i];
        }
        d.width = t + insets.left + insets.right;
        t = 0;
        for (i = 0; i < info.height; i++) {
            t += info.minHeight[i];
        }
        d.height = t + insets.top + insets.bottom;
        return d;
    }

    private void arrangeGrid(Container parent) {
        Component comp;
        int compindex;
        GridBagConstraints constraints;
        Insets insets = parent.getInsets();
        Component[] components = parent.getComponents();
        Dimension d;
        Rectangle r = new Rectangle();
        int i, diffw, diffh;
        double weight;
        Info info;
        rightToLeft = !parent.getComponentOrientation().isLeftToRight();
        if (components.length == 0 && (columnWidths == null || columnWidths.length == 0)
                && (rowHeights == null || rowHeights.length == 0)) {
            return;
        }
        info = getLayoutInfo(parent, PREFERREDSIZE);
        d = getMinSize(parent, info);
        if (parent.width < d.width || parent.height < d.height) {
            info = getLayoutInfo(parent, MINSIZE);
            d = getMinSize(parent, info);
        }
        layoutInfo = info;
        r.width = d.width;
        r.height = d.height;

        diffw = parent.width - r.width;
        if (diffw != 0) {
            weight = 0.0;
            for (i = 0; i < info.width; i++) {
                weight += info.weightX[i];
            }
            if (weight > 0.0) {
                for (i = 0; i < info.width; i++) {
                    int dx = (int) ((((double) diffw) * info.weightX[i]) / weight);
                    info.minWidth[i] += dx;
                    r.width += dx;
                    if (info.minWidth[i] < 0) {
                        r.width -= info.minWidth[i];
                        info.minWidth[i] = 0;
                    }
                }
            }
            diffw = parent.width - r.width;
        } else {
            diffw = 0;
        }

        diffh = parent.height - r.height;
        if (diffh != 0) {
            weight = 0.0;
            for (i = 0; i < info.height; i++) {
                weight += info.weightY[i];
            }
            if (weight > 0.0) {
                for (i = 0; i < info.height; i++) {
                    int dy = (int) ((((double) diffh) * info.weightY[i]) / weight);
                    info.minHeight[i] += dy;
                    r.height += dy;
                    if (info.minHeight[i] < 0) {
                        r.height -= info.minHeight[i];
                        info.minHeight[i] = 0;
                    }
                }
            }
            diffh = parent.height - r.height;
        } else {
            diffh = 0;
        }

        info.startx = diffw / 2 + insets.left;
        info.starty = diffh / 2 + insets.top;

        for (compindex = 0; compindex < components.length; compindex++) {
            comp = components[compindex];
            if (!comp.isVisible()) {
                continue;
            }
            constraints = lookupConstraints(comp);
            if (!rightToLeft) {
                r.x = info.startx;
                for (i = 0; i < constraints.tempX; i++) {
                    r.x += info.minWidth[i];
                }
            } else {
                r.x = parent.width - (diffw / 2 + insets.right);
                for (i = 0; i < constraints.tempX; i++) {
                    r.x -= info.minWidth[i];
                }
            }
            r.y = info.starty;
            for (i = 0; i < constraints.tempY; i++) {
                r.y += info.minHeight[i];
            }
            r.width = 0;
            for (i = constraints.tempX; i < (constraints.tempX + constraints.tempWidth); i++) {
                r.width += info.minWidth[i];
            }
            r.height = 0;
            for (i = constraints.tempY; i < (constraints.tempY + constraints.tempHeight); i++) {
                r.height += info.minHeight[i];
            }
            adjustForGravity(constraints, r);
            if (r.x < 0) {
                r.width += r.x;
                r.x = 0;
            }
            if (r.y < 0) {
                r.height += r.y;
                r.y = 0;
            }
            if ((r.width <= 0) || (r.height <= 0)) {
                comp.setBounds(0, 0, 0, 0);
            } else if (comp.x != r.x || comp.y != r.y || comp.width != r.width || comp.height != r.height) {
                comp.setBounds(r.x, r.y, r.width, r.height);
            }
        }
    }
}
