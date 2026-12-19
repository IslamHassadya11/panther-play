package swing.plaf.basic;

import awt.Color;
import awt.Component;
import awt.Container;
import awt.Dimension;
import awt.Graphics;
import awt.Insets;
import awt.LayoutManager;
import awt.Rectangle;
import awt.event.MouseAdapter;
import awt.event.MouseEvent;
import swing.JButton;
import swing.JComponent;
import swing.JScrollBar;
import swing.SwingConstants;
import swing.UIManager;
import swing.plaf.ComponentUI;
import swing.plaf.ScrollBarUI;

/** Stands in for javax.swing.plaf.basic.BasicScrollBarUI on Android (Java's layout of the thumb). */
public class BasicScrollBarUI extends ScrollBarUI implements LayoutManager, SwingConstants {
    protected Dimension minimumThumbSize;
    protected Dimension maximumThumbSize;
    protected Color thumbHighlightColor;
    protected Color thumbLightShadowColor;
    protected Color thumbDarkShadowColor;
    protected Color thumbColor;
    protected Color trackColor;
    protected Color trackHighlightColor;
    protected JScrollBar scrollbar;
    protected JButton incrButton;
    protected JButton decrButton;
    protected boolean isDragging;
    protected Rectangle thumbRect;
    protected Rectangle trackRect;
    protected int trackHighlight;
    protected static final int NO_HIGHLIGHT = 0;
    protected static final int DECREASE_HIGHLIGHT = 1;
    protected static final int INCREASE_HIGHLIGHT = 2;
    protected int decrGap;
    protected int incrGap;
    protected int scrollBarWidth;
    private final Drag drag = new Drag();

    public static ComponentUI createUI(JComponent c) {
        return new BasicScrollBarUI();
    }

    public BasicScrollBarUI() {
    }

    protected void configureScrollBarColors() {
        thumbHighlightColor = UIManager.getColor("ScrollBar.thumbHighlight");
        thumbLightShadowColor = UIManager.getColor("ScrollBar.thumbShadow");
        thumbDarkShadowColor = UIManager.getColor("ScrollBar.thumbDarkShadow");
        thumbColor = UIManager.getColor("ScrollBar.thumb");
        trackColor = UIManager.getColor("ScrollBar.track");
        trackHighlightColor = UIManager.getColor("ScrollBar.trackHighlight");
    }

    @Override
    public void installUI(JComponent c) {
        scrollbar = (JScrollBar) c;
        thumbRect = new Rectangle(0, 0, 0, 0);
        trackRect = new Rectangle(0, 0, 0, 0);
        installDefaults();
        installComponents();
        installListeners();
        installKeyboardActions();
    }

    @Override
    public void uninstallUI(JComponent c) {
        scrollbar.removeMouseListener(drag);
        scrollbar.removeMouseMotionListener(drag);
        if (incrButton != null) {
            scrollbar.remove(incrButton);
        }
        if (decrButton != null) {
            scrollbar.remove(decrButton);
        }
        c.setLayout(null);
        thumbRect = null;
        scrollbar = null;
        incrButton = null;
        decrButton = null;
    }

    protected void installDefaults() {
        scrollBarWidth = UIManager.getInt("ScrollBar.width");
        if (scrollBarWidth <= 0) {
            scrollBarWidth = 16;
        }
        minimumThumbSize = UIManager.getDimension("ScrollBar.minimumThumbSize");
        maximumThumbSize = UIManager.getDimension("ScrollBar.maximumThumbSize");
        trackHighlight = NO_HIGHLIGHT;
        if (scrollbar.getLayout() == null || (scrollbar.getLayout() instanceof swing.plaf.UIResource)) {
            scrollbar.setLayout(this);
        }
        configureScrollBarColors();
        swing.LookAndFeel.installColors(scrollbar, "ScrollBar.background", "ScrollBar.foreground");
        swing.LookAndFeel.installProperty(scrollbar, "opaque", Boolean.TRUE);
        incrGap = 0;
        decrGap = 0;
    }

    protected void installComponents() {
        switch (scrollbar.getOrientation()) {
            case JScrollBar.VERTICAL -> {
                incrButton = createIncreaseButton(SOUTH);
                decrButton = createDecreaseButton(NORTH);
            }
            default -> {
                if (scrollbar.getComponentOrientation().isLeftToRight()) {
                    incrButton = createIncreaseButton(EAST);
                    decrButton = createDecreaseButton(WEST);
                } else {
                    incrButton = createIncreaseButton(WEST);
                    decrButton = createDecreaseButton(EAST);
                }
            }
        }
        scrollbar.add(incrButton);
        scrollbar.add(decrButton);
        scrollbar.setEnabled(scrollbar.isEnabled());
    }

    protected void installListeners() {
        scrollbar.addMouseListener(drag);
        scrollbar.addMouseMotionListener(drag);
    }

    protected void installKeyboardActions() {
    }

    protected JButton createDecreaseButton(int orientation) {
        return new BasicArrowButton(orientation);
    }

    protected JButton createIncreaseButton(int orientation) {
        return new BasicArrowButton(orientation);
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        paintTrack(g, c, getTrackBounds());
        Rectangle thumbBounds = getThumbBounds();
        Rectangle clip = g.getClipBounds();
        if (clip == null || thumbBounds.intersects(clip)) {
            paintThumb(g, c, thumbBounds);
        }
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        return (scrollbar.getOrientation() == JScrollBar.VERTICAL) ? new Dimension(scrollBarWidth, 48)
                : new Dimension(48, scrollBarWidth);
    }

    @Override
    public Dimension getMaximumSize(JComponent c) {
        return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
        g.setColor(trackColor != null ? trackColor : c.getBackground());
        g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
    }

    protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
        if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        int w = thumbBounds.width;
        int h = thumbBounds.height;
        g.translate(thumbBounds.x, thumbBounds.y);
        g.setColor(thumbDarkShadowColor != null ? thumbDarkShadowColor : new Color(0x7A8A99));
        g.drawRect(0, 0, w - 1, h - 1);
        g.setColor(thumbColor != null ? thumbColor : new Color(0xB8CFE5));
        g.fillRect(1, 1, w - 2, h - 2);
        g.translate(-thumbBounds.x, -thumbBounds.y);
    }

    protected Dimension getMinimumThumbSize() {
        return minimumThumbSize != null ? minimumThumbSize : new Dimension(8, 8);
    }

    protected Dimension getMaximumThumbSize() {
        return maximumThumbSize != null ? maximumThumbSize : new Dimension(4096, 4096);
    }

    @Override
    public void addLayoutComponent(String name, Component child) {
    }

    @Override
    public void removeLayoutComponent(Component child) {
    }

    @Override
    public Dimension preferredLayoutSize(Container scrollbarContainer) {
        return getPreferredSize((JComponent) scrollbarContainer);
    }

    @Override
    public Dimension minimumLayoutSize(Container scrollbarContainer) {
        return getMinimumSize((JComponent) scrollbarContainer);
    }

    private int getValue(JScrollBar sb) {
        return sb.getValue();
    }

    protected void layoutVScrollbar(JScrollBar sb) {
        Dimension sbSize = sb.getSize();
        Insets sbInsets = sb.getInsets();
        int itemW = sbSize.width - (sbInsets.left + sbInsets.right);
        int itemX = sbInsets.left;
        int decrButtonH = decrButton.getPreferredSize().height;
        int decrButtonY = sbInsets.top;
        int incrButtonH = incrButton.getPreferredSize().height;
        int incrButtonY = sbSize.height - (sbInsets.bottom + incrButtonH);
        int sbInsetsH = sbInsets.top + sbInsets.bottom;
        int sbButtonsH = decrButtonH + incrButtonH;
        int gaps = decrGap + incrGap;
        float trackH = sbSize.height - (sbInsetsH + sbButtonsH) - gaps;
        float min = sb.getMinimum();
        float extent = sb.getVisibleAmount();
        float range = sb.getMaximum() - min;
        float value = getValue(sb);
        int thumbH = (range <= 0) ? getMaximumThumbSize().height : (int) (trackH * (extent / range));
        thumbH = Math.max(thumbH, getMinimumThumbSize().height);
        thumbH = Math.min(thumbH, getMaximumThumbSize().height);
        int thumbY = incrButtonY - incrGap - thumbH;
        if (value < (sb.getMaximum() - sb.getVisibleAmount())) {
            float thumbRange = trackH - thumbH;
            thumbY = (int) (0.5f + (thumbRange * ((value - min) / (range - extent))));
            thumbY += decrButtonY + decrButtonH + decrGap;
        }
        int sbAvailButtonH = (sbSize.height - sbInsetsH);
        if (sbAvailButtonH < sbButtonsH) {
            incrButtonH = decrButtonH = sbAvailButtonH / 2;
            incrButtonY = sbSize.height - (sbInsets.bottom + incrButtonH);
        }
        decrButton.setBounds(itemX, decrButtonY, itemW, decrButtonH);
        incrButton.setBounds(itemX, incrButtonY, itemW, incrButtonH);
        int itrackY = decrButtonY + decrButtonH + decrGap;
        int itrackH = incrButtonY - incrGap - itrackY;
        trackRect.setBounds(itemX, itrackY, itemW, itrackH);
        if (thumbH >= (int) trackH) {
            setThumbBounds(0, 0, 0, 0);
        } else {
            if ((thumbY + thumbH) > incrButtonY - incrGap) {
                thumbY = incrButtonY - incrGap - thumbH;
            }
            if (thumbY < (decrButtonY + decrButtonH + decrGap)) {
                thumbY = decrButtonY + decrButtonH + decrGap + 1;
            }
            setThumbBounds(itemX, thumbY, itemW, thumbH);
        }
    }

    protected void layoutHScrollbar(JScrollBar sb) {
        Dimension sbSize = sb.getSize();
        Insets sbInsets = sb.getInsets();
        int itemH = sbSize.height - (sbInsets.top + sbInsets.bottom);
        int itemY = sbInsets.top;
        boolean ltr = sb.getComponentOrientation().isLeftToRight();
        int leftButtonW = (ltr ? decrButton : incrButton).getPreferredSize().width;
        int rightButtonW = (ltr ? incrButton : decrButton).getPreferredSize().width;
        int leftGap = ltr ? decrGap : incrGap;
        int rightGap = ltr ? incrGap : decrGap;
        int leftButtonX = sbInsets.left;
        int rightButtonX = sbSize.width - (sbInsets.right + rightButtonW);
        int sbInsetsW = sbInsets.left + sbInsets.right;
        int sbButtonsW = leftButtonW + rightButtonW;
        float trackW = sbSize.width - (sbInsetsW + sbButtonsW) - (leftGap + rightGap);
        float min = sb.getMinimum();
        float max = sb.getMaximum();
        float extent = sb.getVisibleAmount();
        float range = max - min;
        float value = getValue(sb);
        int thumbW = (range <= 0) ? getMaximumThumbSize().width : (int) (trackW * (extent / range));
        thumbW = Math.max(thumbW, getMinimumThumbSize().width);
        thumbW = Math.min(thumbW, getMaximumThumbSize().width);
        int thumbX = ltr ? rightButtonX - rightGap - thumbW : leftButtonX + leftButtonW + leftGap;
        if (value < (max - sb.getVisibleAmount())) {
            float thumbRange = trackW - thumbW;
            if (ltr) {
                thumbX = (int) (0.5f + (thumbRange * ((value - min) / (range - extent))));
            } else {
                thumbX = (int) (0.5f + (thumbRange * ((max - extent - value) / (range - extent))));
            }
            thumbX += leftButtonX + leftButtonW + leftGap;
        }
        int sbAvailButtonW = (sbSize.width - sbInsetsW);
        if (sbAvailButtonW < sbButtonsW) {
            rightButtonW = leftButtonW = sbAvailButtonW / 2;
            rightButtonX = sbSize.width - (sbInsets.right + rightButtonW + rightGap);
        }
        (ltr ? decrButton : incrButton).setBounds(leftButtonX, itemY, leftButtonW, itemH);
        (ltr ? incrButton : decrButton).setBounds(rightButtonX, itemY, rightButtonW, itemH);
        int itrackX = leftButtonX + leftButtonW + leftGap;
        int itrackW = rightButtonX - rightGap - itrackX;
        trackRect.setBounds(itrackX, itemY, itrackW, itemH);
        if (thumbW >= (int) trackW) {
            setThumbBounds(0, 0, 0, 0);
        } else {
            if (thumbX + thumbW > rightButtonX - rightGap) {
                thumbX = rightButtonX - rightGap - thumbW;
            }
            if (thumbX < leftButtonX + leftButtonW + leftGap) {
                thumbX = leftButtonX + leftButtonW + leftGap + 1;
            }
            setThumbBounds(thumbX, itemY, thumbW, itemH);
        }
    }

    @Override
    public void layoutContainer(Container scrollbarContainer) {
        if (isDragging) {
            return;
        }
        JScrollBar sb = (JScrollBar) scrollbarContainer;
        if (sb.getOrientation() == JScrollBar.VERTICAL) {
            layoutVScrollbar(sb);
        } else {
            layoutHScrollbar(sb);
        }
    }

    protected void setThumbBounds(int x, int y, int width, int height) {
        thumbRect.setBounds(x, y, width, height);
        scrollbar.repaint();
    }

    protected Rectangle getThumbBounds() {
        if (scrollbar != null && !isDragging) {
            layoutContainer(scrollbar);
        }
        return thumbRect;
    }

    protected Rectangle getTrackBounds() {
        return trackRect;
    }

    public boolean isThumbRollover() {
        return false;
    }

    /** Dragging the thumb moves the value; a press on the track pages toward it. */
    private final class Drag extends MouseAdapter {
        private int offset;

        @Override
        public void mousePressed(MouseEvent e) {
            if (!scrollbar.isEnabled()) {
                return;
            }
            Rectangle t = getThumbBounds();
            boolean vertical = scrollbar.getOrientation() == JScrollBar.VERTICAL;
            if (t.contains(e.getX(), e.getY())) {
                isDragging = true;
                offset = vertical ? e.getY() - t.y : e.getX() - t.x;
                scrollbar.setValueIsAdjusting(true);
            } else {
                int dir = vertical ? (e.getY() < t.y ? -1 : 1) : (e.getX() < t.x ? -1 : 1);
                scrollbar.setValue(scrollbar.getValue() + dir * scrollbar.getBlockIncrement(dir));
            }
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (!isDragging) {
                return;
            }
            boolean vertical = scrollbar.getOrientation() == JScrollBar.VERTICAL;
            Rectangle track = trackRect;
            int thumbSize = vertical ? thumbRect.height : thumbRect.width;
            int trackStart = vertical ? track.y : track.x;
            int trackLength = (vertical ? track.height : track.width) - thumbSize;
            int pos = (vertical ? e.getY() : e.getX()) - offset - trackStart;
            pos = Math.max(0, Math.min(trackLength, pos));
            if (vertical) {
                thumbRect.y = trackStart + pos;
            } else {
                thumbRect.x = trackStart + pos;
            }
            int range = scrollbar.getMaximum() - scrollbar.getMinimum() - scrollbar.getVisibleAmount();
            int value = trackLength <= 0 ? scrollbar.getMinimum()
                    : scrollbar.getMinimum() + Math.round((float) pos * range / trackLength);
            scrollbar.setValue(value);
            scrollbar.repaint();
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            if (isDragging) {
                isDragging = false;
                scrollbar.setValueIsAdjusting(false);
                scrollbar.revalidate();
                scrollbar.repaint();
            }
        }
    }
}
