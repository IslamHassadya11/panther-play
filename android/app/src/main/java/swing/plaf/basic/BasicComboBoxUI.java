package swing.plaf.basic;

import awt.Color;
import awt.Component;
import awt.Container;
import awt.Dimension;
import awt.Graphics;
import awt.Insets;
import awt.LayoutManager;
import awt.Rectangle;
import swing.CellRendererPane;
import swing.JButton;
import swing.JComboBox;
import swing.JComponent;
import swing.JList;
import swing.JPanel;
import swing.ListCellRenderer;
import swing.LookAndFeel;
import swing.UIManager;
import swing.plaf.ComboBoxUI;
import swing.plaf.ComponentUI;

/** Stands in for javax.swing.plaf.basic.BasicComboBoxUI on Android (Java's sizes, layout and drawing). */
public class BasicComboBoxUI extends ComboBoxUI {
    protected JComboBox<Object> comboBox;
    protected boolean hasFocus;
    protected JList<Object> listBox;
    protected CellRendererPane currentValuePane = new CellRendererPane();
    protected ComboPopup popup;
    protected Component editor;
    protected JButton arrowButton;
    protected Insets padding;
    protected boolean squareButton = true;
    protected Dimension cachedMinimumSize = new Dimension(0, 0);
    protected boolean isMinimumSizeDirty = true;

    public static ComponentUI createUI(JComponent c) {
        return new BasicComboBoxUI();
    }

    @SuppressWarnings("unchecked")
    @Override
    public void installUI(JComponent c) {
        comboBox = (JComboBox<Object>) c;
        installDefaults();
        popup = createPopup();
        listBox = popup.getList();
        if (comboBox.getRenderer() == null || comboBox.getRenderer() instanceof swing.plaf.UIResource) {
            comboBox.setRenderer(createRenderer());
        }
        comboBox.setLayout(createLayoutManager());
        comboBox.add(currentValuePane);
        installComponents();
        installListeners();
    }

    @Override
    public void uninstallUI(JComponent c) {
        setPopupVisible(comboBox, false);
        if (popup != null && popup.getMouseListener() != null) {
            comboBox.removeMouseListener(popup.getMouseListener());
        }
        if (arrowButton != null) {
            if (popup != null && popup.getMouseListener() != null) {
                arrowButton.removeMouseListener(popup.getMouseListener());
            }
            comboBox.remove(arrowButton);
        }
        comboBox.remove(currentValuePane);
        comboBox.setLayout(null);
        popup = null;
        arrowButton = null;
    }

    protected void installDefaults() {
        LookAndFeel.installColorsAndFont(comboBox, "ComboBox.background", "ComboBox.foreground", "ComboBox.font");
        LookAndFeel.installProperty(comboBox, "opaque", Boolean.TRUE);
        Object sq = UIManager.get("ComboBox.squareButton");
        squareButton = !(sq instanceof Boolean b) || b;
        padding = UIManager.getInsets("ComboBox.padding");
    }

    protected void installListeners() {
        if (popup.getMouseListener() != null) {
            comboBox.addMouseListener(popup.getMouseListener());
        }
        comboBox.addPropertyChangeListener(e -> {
            isMinimumSizeDirty = true;
            if ("renderer".equals(e.getPropertyName()) && listBox != null) {
                @SuppressWarnings("unchecked")
                ListCellRenderer<Object> r = (ListCellRenderer<Object>) comboBox.getRenderer();
                listBox.setCellRenderer(r);
            }
            comboBox.revalidate();
        });
    }

    protected ComboPopup createPopup() {
        return new BasicComboPopup(comboBox);
    }

    protected ListCellRenderer<Object> createRenderer() {
        return new BasicComboBoxRenderer.UIResource();
    }

    protected LayoutManager createLayoutManager() {
        return new ComboBoxLayoutManager();
    }

    protected void installComponents() {
        arrowButton = createArrowButton();
        if (arrowButton != null) {
            comboBox.add(arrowButton);
            configureArrowButton();
        }
    }

    public void configureArrowButton() {
        if (arrowButton != null) {
            arrowButton.setEnabled(comboBox.isEnabled());
            arrowButton.setFocusable(comboBox.isFocusable());
            arrowButton.setRequestFocusEnabled(false);
            if (popup.getMouseListener() != null) {
                arrowButton.addMouseListener(popup.getMouseListener());
            }
            arrowButton.resetKeyboardActions();
        }
    }

    protected JButton createArrowButton() {
        JButton button = new BasicArrowButton(BasicArrowButton.SOUTH);
        button.setName("ComboBox.arrowButton");
        return button;
    }

    @Override
    public boolean isPopupVisible(JComboBox<?> c) {
        return popup != null && popup.isVisible();
    }

    @Override
    public void setPopupVisible(JComboBox<?> c, boolean v) {
        if (popup == null) {
            return;
        }
        if (v) {
            popup.show();
        } else {
            popup.hide();
        }
    }

    @Override
    public boolean isFocusTraversable(JComboBox<?> c) {
        return !comboBox.isEditable();
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        hasFocus = comboBox.hasFocus();
        if (!comboBox.isEditable()) {
            Rectangle r = rectangleForCurrentValue();
            paintCurrentValueBackground(g, r, hasFocus);
            paintCurrentValue(g, r, hasFocus);
        }
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        return getMinimumSize(c);
    }

    @Override
    public Dimension getMinimumSize(JComponent c) {
        Dimension size = getDisplaySize();
        Insets insets = getInsets();
        int buttonHeight = size.height;
        int buttonWidth = squareButton ? buttonHeight : (arrowButton == null ? 0 : arrowButton.getPreferredSize().width);
        size.height += insets.top + insets.bottom;
        size.width += insets.left + insets.right + buttonWidth;
        cachedMinimumSize.setSize(size.width, size.height);
        isMinimumSizeDirty = false;
        return new Dimension(size);
    }

    @Override
    public Dimension getMaximumSize(JComponent c) {
        return new Dimension(Short.MAX_VALUE, Short.MAX_VALUE);
    }

    protected Rectangle rectangleForCurrentValue() {
        int width = comboBox.getWidth();
        int height = comboBox.getHeight();
        Insets insets = getInsets();
        int buttonSize = height - (insets.top + insets.bottom);
        if (arrowButton != null) {
            buttonSize = arrowButton.getWidth();
        }
        if (comboBox.getComponentOrientation().isLeftToRight()) {
            return new Rectangle(insets.left, insets.top, width - (insets.left + insets.right + buttonSize),
                    height - (insets.top + insets.bottom));
        }
        return new Rectangle(insets.left + buttonSize, insets.top, width - (insets.left + insets.right + buttonSize),
                height - (insets.top + insets.bottom));
    }

    protected Insets getInsets() {
        return comboBox.getInsets();
    }

    @SuppressWarnings("unchecked")
    public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
        ListCellRenderer<Object> renderer = (ListCellRenderer<Object>) comboBox.getRenderer();
        Component c;
        if (hasFocus && !isPopupVisible(comboBox)) {
            c = renderer.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, true, false);
        } else {
            c = renderer.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
            c.setBackground(UIManager.getColor("ComboBox.background"));
        }
        c.setFont(comboBox.getFont());
        if (hasFocus && !isPopupVisible(comboBox)) {
            c.setForeground(listBox.getSelectionForeground());
            c.setBackground(listBox.getSelectionBackground());
        } else {
            if (comboBox.isEnabled()) {
                c.setForeground(comboBox.getForeground());
                c.setBackground(comboBox.getBackground());
            } else {
                c.setForeground(UIManager.getColor("ComboBox.disabledForeground"));
                c.setBackground(UIManager.getColor("ComboBox.disabledBackground"));
            }
        }
        boolean shouldValidate = c instanceof JPanel;
        int x = bounds.x, y = bounds.y, w = bounds.width, h = bounds.height;
        if (padding != null) {
            x = bounds.x + padding.left;
            y = bounds.y + padding.top;
            w = bounds.width - (padding.left + padding.right);
            h = bounds.height - (padding.top + padding.bottom);
        }
        currentValuePane.paintComponent(g, c, comboBox, x, y, w, h, shouldValidate);
    }

    public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
        Color t = g.getColor();
        if (comboBox.isEnabled()) {
            g.setColor(UIManager.getColor("ComboBox.background"));
        } else {
            g.setColor(UIManager.getColor("ComboBox.disabledBackground"));
        }
        g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        g.setColor(t);
    }

    protected Dimension getDefaultSize() {
        @SuppressWarnings("unchecked")
        Component c = new BasicComboBoxRenderer.UIResource().getListCellRendererComponent(listBox, " ", -1, false,
                false);
        return getSizeForComponent(c);
    }

    @SuppressWarnings("unchecked")
    protected Dimension getDisplaySize() {
        Dimension result = new Dimension();
        ListCellRenderer<Object> renderer = (ListCellRenderer<Object>) comboBox.getRenderer();
        if (renderer == null) {
            renderer = new BasicComboBoxRenderer.UIResource();
        }
        Object prototypeValue = comboBox.getPrototypeDisplayValue();
        if (prototypeValue != null) {
            result = getSizeForComponent(renderer.getListCellRendererComponent(listBox, prototypeValue, -1, false,
                    false));
        } else {
            int modelSize = comboBox.getModel().getSize();
            if (modelSize > 0) {
                for (int i = 0; i < modelSize; i++) {
                    Object value = comboBox.getModel().getElementAt(i);
                    Component c = renderer.getListCellRendererComponent(listBox, value, -1, false, false);
                    Dimension d = getSizeForComponent(c);
                    result.width = Math.max(result.width, d.width);
                    result.height = Math.max(result.height, d.height);
                }
            } else {
                result = getDefaultSize();
                if (comboBox.isEditable()) {
                    result.width = 100;
                }
            }
        }
        if (padding != null) {
            result.width += padding.left + padding.right;
            result.height += padding.top + padding.bottom;
        }
        return result;
    }

    protected Dimension getSizeForComponent(Component comp) {
        currentValuePane.add(comp);
        comp.setFont(comboBox.getFont());
        Dimension d = comp.getPreferredSize();
        currentValuePane.remove(comp);
        return d;
    }

    /** Stands in for javax.swing.plaf.basic.BasicComboBoxUI.ComboBoxLayoutManager on Android. */
    public class ComboBoxLayoutManager implements LayoutManager {
        @Override
        public void addLayoutComponent(String name, Component comp) {
        }

        @Override
        public void removeLayoutComponent(Component comp) {
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return parent.getPreferredSize();
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return parent.getMinimumSize();
        }

        @Override
        public void layoutContainer(Container parent) {
            JComboBox<?> cb = (JComboBox<?>) parent;
            int width = cb.getWidth();
            int height = cb.getHeight();
            Insets insets = getInsets();
            int buttonHeight = height - (insets.top + insets.bottom);
            int buttonWidth = buttonHeight;
            if (arrowButton != null) {
                Insets arrowInsets = arrowButton.getInsets();
                buttonWidth = squareButton ? buttonHeight
                        : arrowButton.getPreferredSize().width + arrowInsets.left + arrowInsets.right;
            }
            if (arrowButton != null) {
                if (cb.getComponentOrientation().isLeftToRight()) {
                    arrowButton.setBounds(width - (insets.right + buttonWidth), insets.top, buttonWidth, buttonHeight);
                } else {
                    arrowButton.setBounds(insets.left, insets.top, buttonWidth, buttonHeight);
                }
            }
            if (editor != null) {
                editor.setBounds(rectangleForCurrentValue());
            }
        }
    }
}
