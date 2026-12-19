package swing.plaf.basic;

import awt.Component;
import awt.Dimension;
import awt.Insets;
import awt.Point;
import awt.Rectangle;
import awt.event.KeyListener;
import awt.event.MouseAdapter;
import awt.event.MouseEvent;
import awt.event.MouseListener;
import awt.event.MouseMotionListener;
import swing.BoxLayout;
import swing.JComboBox;
import swing.JList;
import swing.JPopupMenu;
import swing.JScrollPane;
import swing.ListSelectionModel;
import swing.ScrollPaneConstants;
import swing.SwingUtilities;
import swing.UIManager;
import swing.border.LineBorder;

/** Stands in for javax.swing.plaf.basic.BasicComboPopup on Android: the open list of a drop-down. */
public class BasicComboPopup extends JPopupMenu implements ComboPopup {
    protected JComboBox<Object> comboBox;
    protected JList<Object> list;
    protected JScrollPane scroller;
    protected boolean valueIsAdjusting;
    protected MouseListener mouseListener;
    private final MouseAdapter comboMouse = new MouseAdapter() {
        @Override
        public void mousePressed(MouseEvent e) {
            if (!SwingUtilities.isLeftMouseButton(e) || !comboBox.isEnabled()) {
                return;
            }
            if (comboBox.isRequestFocusEnabled()) {
                comboBox.requestFocus();
            }
            togglePopup();
        }
    };

    @SuppressWarnings("unchecked")
    public BasicComboPopup(JComboBox<?> combo) {
        super();
        setName("ComboPopup.popup");
        comboBox = (JComboBox<Object>) combo;
        setLightWeightPopupEnabled(comboBox.isLightWeightPopupEnabled());
        list = createList();
        list.setName("ComboBox.list");
        configureList();
        scroller = createScroller();
        scroller.setName("ComboBox.scrollPane");
        configureScroller();
        configurePopup();
        mouseListener = comboMouse;
    }

    protected JList<Object> createList() {
        return new JList<>(comboBox.getModel());
    }

    @SuppressWarnings("unchecked")
    protected void configureList() {
        list.setFont(comboBox.getFont());
        list.setForeground(comboBox.getForeground());
        list.setBackground(comboBox.getBackground());
        list.setSelectionForeground(UIManager.getColor("ComboBox.selectionForeground"));
        list.setSelectionBackground(UIManager.getColor("ComboBox.selectionBackground"));
        list.setBorder(null);
        list.setCellRenderer((swing.ListCellRenderer<Object>) comboBox.getRenderer());
        list.setFocusable(false);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setListSelection(comboBox.getSelectedIndex());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getX() < 0 || e.getY() < 0 || e.getX() >= list.getWidth() || e.getY() >= list.getHeight()) {
                    return;
                }
                int index = list.locationToIndex(e.getPoint());
                if (index >= 0) {
                    comboBox.setSelectedIndex(index);
                }
                comboBox.setPopupVisible(false);
            }
        });
    }

    protected JScrollPane createScroller() {
        JScrollPane sp = new JScrollPane(list, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setHorizontalScrollBar(null);
        return sp;
    }

    protected void configureScroller() {
        scroller.setFocusable(false);
        scroller.getVerticalScrollBar().setFocusable(false);
        scroller.setBorder(null);
    }

    protected void configurePopup() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorderPainted(true);
        setBorder(new LineBorder(new awt.Color(0x7A8A99), 1));
        setOpaque(false);
        add(scroller);
        setDoubleBuffered(true);
        setFocusable(false);
    }

    private void setBorderPainted(boolean b) {
    }

    private void setListSelection(int selectedIndex) {
        if (selectedIndex == -1) {
            list.clearSelection();
        } else {
            list.setSelectedIndex(selectedIndex);
            list.ensureIndexIsVisible(selectedIndex);
        }
    }

    protected void togglePopup() {
        if (isVisible()) {
            hide();
        } else {
            show();
        }
    }

    @Override
    protected boolean keepsOpenAt(int screenX, int screenY) {
        if (!comboBox.isShowing()) {
            return false;
        }
        Point p = comboBox.getLocationOnScreen();
        return new Rectangle(p.x, p.y, comboBox.getWidth(), comboBox.getHeight()).contains(screenX, screenY);
    }

    @Override
    public void show() {
        for (swing.event.PopupMenuListener l : comboBox.getPopupMenuListeners()) {
            l.popupMenuWillBecomeVisible(new swing.event.PopupMenuEvent(comboBox));
        }
        setListSelection(comboBox.getSelectedIndex());
        Point location = getPopupLocation();
        show(comboBox, location.x, location.y);
    }

    @Override
    public void hide() {
        for (swing.event.PopupMenuListener l : comboBox.getPopupMenuListeners()) {
            l.popupMenuWillBecomeInvisible(new swing.event.PopupMenuEvent(comboBox));
        }
        setVisible(false);
        comboBox.repaint();
    }

    @Override
    protected void firePopupMenuCanceled() {
        super.firePopupMenuCanceled();
        for (swing.event.PopupMenuListener l : comboBox.getPopupMenuListeners()) {
            l.popupMenuCanceled(new swing.event.PopupMenuEvent(comboBox));
        }
    }

    @Override
    public JList<Object> getList() {
        return list;
    }

    @Override
    public MouseListener getMouseListener() {
        return mouseListener;
    }

    @Override
    public MouseMotionListener getMouseMotionListener() {
        return null;
    }

    @Override
    public KeyListener getKeyListener() {
        return null;
    }

    @Override
    public void uninstallingUI() {
    }

    protected int getPopupHeightForRowCount(int maxRowCount) {
        int minRowCount = Math.min(maxRowCount, comboBox.getItemCount());
        int height = 0;
        @SuppressWarnings("unchecked")
        swing.ListCellRenderer<Object> renderer = (swing.ListCellRenderer<Object>) list.getCellRenderer();
        for (int i = 0; i < minRowCount; ++i) {
            Object value = list.getModel().getElementAt(i);
            Component c = renderer.getListCellRendererComponent(list, value, i, false, false);
            height += list.getFixedCellHeight() > 0 ? list.getFixedCellHeight() : c.getPreferredSize().height;
        }
        if (height == 0) {
            height = comboBox.getHeight();
        }
        swing.border.Border border = scroller.getViewportBorder();
        if (border != null) {
            Insets insets = border.getBorderInsets(null);
            height += insets.top + insets.bottom;
        }
        border = scroller.getBorder();
        if (border != null) {
            Insets insets = border.getBorderInsets(null);
            height += insets.top + insets.bottom;
        }
        return height;
    }

    protected Rectangle computePopupBounds(int px, int py, int pw, int ph) {
        Rectangle screenBounds = new Rectangle(awt.Display.screenSize());
        Point p = comboBox.getLocationOnScreen();
        Rectangle rect = new Rectangle(px, py, pw, ph);
        if (p.y + py + ph > screenBounds.height && p.y - ph >= 0) {
            rect.y = -ph;
        }
        return rect;
    }

    private Point getPopupLocation() {
        Dimension popupSize = comboBox.getSize();
        Insets insets = getInsets();
        popupSize.setSize(popupSize.width - (insets.right + insets.left),
                getPopupHeightForRowCount(comboBox.getMaximumRowCount()));
        Rectangle popupBounds = computePopupBounds(0, comboBox.getBounds().height, popupSize.width, popupSize.height);
        Dimension scrollSize = popupBounds.getSize();
        Point popupLocation = popupBounds.getLocation();
        scroller.setMaximumSize(scrollSize);
        scroller.setPreferredSize(scrollSize);
        scroller.setMinimumSize(scrollSize);
        list.revalidate();
        return popupLocation;
    }
}
