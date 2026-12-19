package swing;

import awt.Color;
import awt.Dimension;
import awt.Font;
import awt.FontMetrics;
import awt.Graphics;
import awt.Insets;
import awt.Rectangle;
import awt.event.ActionEvent;
import awt.event.ActionListener;
import awt.event.ItemEvent;
import awt.event.ItemListener;
import awt.event.KeyEvent;
import awt.event.MouseEvent;
import awt.event.MouseListener;
import awt.event.MouseMotionListener;
import swing.event.ChangeEvent;
import swing.event.ChangeListener;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.AbstractButton on Android, with the mouse and drawing of Java's standard buttons. */
public abstract class AbstractButton extends JComponent implements SwingConstants {
    public static final String MODEL_CHANGED_PROPERTY = "model";
    public static final String TEXT_CHANGED_PROPERTY = "text";
    public static final String MNEMONIC_CHANGED_PROPERTY = "mnemonic";
    public static final String MARGIN_CHANGED_PROPERTY = "margin";
    public static final String VERTICAL_ALIGNMENT_CHANGED_PROPERTY = "verticalAlignment";
    public static final String HORIZONTAL_ALIGNMENT_CHANGED_PROPERTY = "horizontalAlignment";
    public static final String VERTICAL_TEXT_POSITION_CHANGED_PROPERTY = "verticalTextPosition";
    public static final String HORIZONTAL_TEXT_POSITION_CHANGED_PROPERTY = "horizontalTextPosition";
    public static final String BORDER_PAINTED_CHANGED_PROPERTY = "borderPainted";
    public static final String FOCUS_PAINTED_CHANGED_PROPERTY = "focusPainted";
    public static final String ROLLOVER_ENABLED_CHANGED_PROPERTY = "rolloverEnabled";
    public static final String CONTENT_AREA_FILLED_CHANGED_PROPERTY = "contentAreaFilled";
    public static final String ICON_CHANGED_PROPERTY = "icon";
    public static final String PRESSED_ICON_CHANGED_PROPERTY = "pressedIcon";
    public static final String SELECTED_ICON_CHANGED_PROPERTY = "selectedIcon";
    public static final String ROLLOVER_ICON_CHANGED_PROPERTY = "rolloverIcon";
    public static final String ROLLOVER_SELECTED_ICON_CHANGED_PROPERTY = "rolloverSelectedIcon";
    public static final String DISABLED_ICON_CHANGED_PROPERTY = "disabledIcon";
    public static final String DISABLED_SELECTED_ICON_CHANGED_PROPERTY = "disabledSelectedIcon";

    protected ButtonModel model;
    private String text = "";
    private Insets margin;
    private Insets defaultMargin;
    private Icon defaultIcon;
    private Icon pressedIcon;
    private Icon disabledIcon;
    private Icon selectedIcon;
    private Icon disabledSelectedIcon;
    private Icon rolloverIcon;
    private Icon rolloverSelectedIcon;
    private boolean paintBorder = true;
    private boolean paintFocus = true;
    private boolean rolloverEnabled;
    private boolean contentAreaFilled = true;
    private int verticalAlignment = CENTER;
    private int horizontalAlignment = CENTER;
    private int verticalTextPosition = CENTER;
    private int horizontalTextPosition = TRAILING;
    private int iconTextGap = 4;
    private int mnemonic;
    private int mnemonicIndex = -1;
    private long multiClickThreshhold;
    private boolean hideActionText;
    private Action action;
    private final CopyOnWriteArrayList<ActionListener> actionListeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<ItemListener> itemListeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<ChangeListener> changeListeners = new CopyOnWriteArrayList<>();
    protected ChangeListener changeListener;
    protected ActionListener actionListener;
    protected ItemListener itemListener;
    private final Mouse mouse = new Mouse();
    private long lastPressedTimestamp = -1;

    /** The mouse of Java's standard buttons: press arms the button, letting go inside presses it. */
    private final class Mouse implements MouseListener, MouseMotionListener, awt.Component.QuietDrags {
        @Override
        public void mousePressed(MouseEvent e) {
            if (!SwingUtilities.isLeftMouseButton(e) || !contains(e.getX(), e.getY())) {
                return;
            }
            long lastTime = lastPressedTimestamp;
            long currentTime = lastPressedTimestamp = e.getWhen();
            if (lastTime != -1 && currentTime - lastTime < multiClickThreshhold) {
                return;
            }
            ButtonModel m = getModel();
            if (!m.isEnabled()) {
                return;
            }
            if (!m.isArmed()) {
                m.setArmed(true);
            }
            m.setPressed(true);
            if (!hasFocus() && isRequestFocusEnabled()) {
                requestFocus();
            }
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            if (SwingUtilities.isLeftMouseButton(e)) {
                ButtonModel m = getModel();
                if (!contains(e.getX(), e.getY())) {
                    m.setArmed(false);
                }
                m.setPressed(false);
                m.setArmed(false);
            }
        }

        @Override
        public void mouseEntered(MouseEvent e) {
            ButtonModel m = getModel();
            if (isRolloverEnabled() && !SwingUtilities.isLeftMouseButton(e)) {
                m.setRollover(true);
            }
            if (m.isPressed()) {
                m.setArmed(true);
            }
        }

        @Override
        public void mouseExited(MouseEvent e) {
            ButtonModel m = getModel();
            if (isRolloverEnabled()) {
                m.setRollover(false);
            }
            m.setArmed(false);
        }

        @Override
        public void mouseClicked(MouseEvent e) {
        }

        @Override
        public void mouseDragged(MouseEvent e) {
        }

        @Override
        public void mouseMoved(MouseEvent e) {
        }
    }

    protected AbstractButton() {
    }

    protected void init(String text, Icon icon) {
        if (text != null) {
            setText(text);
        }
        if (icon != null) {
            setIcon(icon);
        }
        updateUI();
        setAlignmentX(LEFT_ALIGNMENT);
        setAlignmentY(CENTER_ALIGNMENT);
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0, false), "pressed");
        getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0, true), "released");
        getActionMap().put("pressed", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ButtonModel m = getModel();
                m.setArmed(true);
                m.setPressed(true);
                if (!hasFocus()) {
                    requestFocus();
                }
            }
        });
        getActionMap().put("released", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ButtonModel m = getModel();
                m.setPressed(false);
                m.setArmed(false);
            }
        });
    }

    @Override
    public void updateUI() {
        LookAndFeel.installColorsAndFont(this, prefix() + ".background", prefix() + ".foreground", prefix() + ".font");
        if (getBorder() == null || getBorder() instanceof swing.plaf.UIResource) {
            setBorder(defaultBorder());
        }
        Insets m = UIManager.getInsets(prefix() + ".margin");
        if (m != null && (margin == null || margin == defaultMargin)) {
            defaultMargin = new swing.plaf.InsetsUIResource(m.top, m.left, m.bottom, m.right);
            margin = defaultMargin;
        }
        LookAndFeel.installProperty(this, "opaque", Boolean.TRUE);
    }

    /** The UIManager prefix of this kind of button ("Button", "ToggleButton", "MenuItem"). */
    String prefix() {
        return "Button";
    }

    /** The border of Java's standard button: a line with room around the text (the margin). */
    swing.border.Border defaultBorder() {
        return new ButtonBorder();
    }

    final class ButtonBorder extends swing.border.AbstractBorder implements swing.plaf.UIResource {
        @Override
        public Insets getBorderInsets(awt.Component c, Insets insets) {
            Insets m = getMargin();
            int top = 3, left = 3, bottom = 3, right = 3;
            if (m != null && !(m instanceof swing.plaf.UIResource && false)) {
                top += m.top;
                left += m.left;
                bottom += m.bottom;
                right += m.right;
            }
            insets.set(top, left, bottom, right);
            return insets;
        }

        @Override
        public void paintBorder(awt.Component c, Graphics g, int x, int y, int w, int h) {
            if (!isBorderPainted()) {
                return;
            }
            g.setColor(isEnabled() ? new Color(0x7A8A99) : new Color(0xB8CFE5));
            g.drawRect(x, y, w - 2, h - 2);
            g.setColor(Color.WHITE);
            g.drawRect(x + 1, y + 1, w - 2, h - 2);
        }
    }

    // ------------------------------------------------------------------ model and listeners

    public ButtonModel getModel() {
        return model;
    }

    public void setModel(ButtonModel newModel) {
        ButtonModel oldModel = getModel();
        if (oldModel != null) {
            oldModel.removeChangeListener(changeListener);
            oldModel.removeActionListener(actionListener);
            oldModel.removeItemListener(itemListener);
        }
        model = newModel;
        if (newModel != null) {
            changeListener = e -> {
                fireStateChanged();
                repaint();
            };
            actionListener = e -> fireActionPerformed(e);
            itemListener = e -> fireItemStateChanged(e);
            newModel.addChangeListener(changeListener);
            newModel.addActionListener(actionListener);
            newModel.addItemListener(itemListener);
            if (!isEnabled()) {
                newModel.setEnabled(false);
            }
        }
        firePropertyChange(MODEL_CHANGED_PROPERTY, oldModel, newModel);
        repaint();
    }

    public void addActionListener(ActionListener l) {
        if (l != null) {
            actionListeners.add(l);
        }
    }

    public void removeActionListener(ActionListener l) {
        actionListeners.remove(l);
    }

    public ActionListener[] getActionListeners() {
        return actionListeners.toArray(new ActionListener[0]);
    }

    public void addItemListener(ItemListener l) {
        if (l != null) {
            itemListeners.add(l);
        }
    }

    public void removeItemListener(ItemListener l) {
        itemListeners.remove(l);
    }

    public ItemListener[] getItemListeners() {
        return itemListeners.toArray(new ItemListener[0]);
    }

    public void addChangeListener(ChangeListener l) {
        if (l != null) {
            changeListeners.add(l);
        }
    }

    public void removeChangeListener(ChangeListener l) {
        changeListeners.remove(l);
    }

    public ChangeListener[] getChangeListeners() {
        return changeListeners.toArray(new ChangeListener[0]);
    }

    protected void fireStateChanged() {
        ChangeEvent e = new ChangeEvent(this);
        for (ChangeListener l : changeListeners) {
            l.stateChanged(e);
        }
    }

    protected void fireActionPerformed(ActionEvent event) {
        String actionCommand = event.getActionCommand();
        if (actionCommand == null) {
            actionCommand = getActionCommand();
        }
        ActionEvent e = new ActionEvent(AbstractButton.this, ActionEvent.ACTION_PERFORMED, actionCommand,
                event.getWhen(), event.getModifiers());
        for (ActionListener l : actionListeners) {
            l.actionPerformed(e);
        }
        if (action != null) {
            action.actionPerformed(e);
        }
    }

    protected void fireItemStateChanged(ItemEvent event) {
        ItemEvent e = new ItemEvent(AbstractButton.this, ItemEvent.ITEM_STATE_CHANGED, AbstractButton.this,
                event.getStateChange());
        for (ItemListener l : itemListeners) {
            l.itemStateChanged(e);
        }
    }

    public void doClick() {
        doClick(68);
    }

    public void doClick(int pressTime) {
        ButtonModel m = getModel();
        m.setArmed(true);
        m.setPressed(true);
        m.setPressed(false);
        m.setArmed(false);
    }

    // ------------------------------------------------------------------ properties

    public String getText() {
        return text;
    }

    public void setText(String text) {
        String oldValue = this.text;
        this.text = text;
        firePropertyChange(TEXT_CHANGED_PROPERTY, oldValue, text);
        if (text == null || oldValue == null || !text.equals(oldValue)) {
            revalidate();
            repaint();
        }
    }

    @Deprecated
    public String getLabel() {
        return getText();
    }

    @Deprecated
    public void setLabel(String label) {
        setText(label);
    }

    public boolean isSelected() {
        return model.isSelected();
    }

    public void setSelected(boolean b) {
        model.setSelected(b);
    }

    public Insets getMargin() {
        return (margin == null) ? null : (Insets) margin.clone();
    }

    public void setMargin(Insets m) {
        Insets old = margin;
        margin = m;
        firePropertyChange(MARGIN_CHANGED_PROPERTY, old, m);
        revalidate();
        repaint();
    }

    public Icon getIcon() {
        return defaultIcon;
    }

    public void setIcon(Icon defaultIcon) {
        Icon oldValue = this.defaultIcon;
        this.defaultIcon = defaultIcon;
        firePropertyChange(ICON_CHANGED_PROPERTY, oldValue, defaultIcon);
        if (defaultIcon != oldValue) {
            revalidate();
            repaint();
        }
    }

    public Icon getPressedIcon() {
        return pressedIcon;
    }

    public void setPressedIcon(Icon pressedIcon) {
        this.pressedIcon = pressedIcon;
        repaint();
    }

    public Icon getSelectedIcon() {
        return selectedIcon;
    }

    public void setSelectedIcon(Icon selectedIcon) {
        this.selectedIcon = selectedIcon;
        repaint();
    }

    public Icon getRolloverIcon() {
        return rolloverIcon;
    }

    public void setRolloverIcon(Icon rolloverIcon) {
        this.rolloverIcon = rolloverIcon;
        setRolloverEnabled(true);
        repaint();
    }

    public Icon getRolloverSelectedIcon() {
        return rolloverSelectedIcon;
    }

    public void setRolloverSelectedIcon(Icon rolloverSelectedIcon) {
        this.rolloverSelectedIcon = rolloverSelectedIcon;
        setRolloverEnabled(true);
        repaint();
    }

    public Icon getDisabledIcon() {
        return disabledIcon != null ? disabledIcon : defaultIcon;
    }

    public void setDisabledIcon(Icon disabledIcon) {
        this.disabledIcon = disabledIcon;
        repaint();
    }

    public Icon getDisabledSelectedIcon() {
        return disabledSelectedIcon != null ? disabledSelectedIcon : getDisabledIcon();
    }

    public void setDisabledSelectedIcon(Icon disabledSelectedIcon) {
        this.disabledSelectedIcon = disabledSelectedIcon;
        repaint();
    }

    public int getVerticalAlignment() {
        return verticalAlignment;
    }

    public void setVerticalAlignment(int alignment) {
        int old = verticalAlignment;
        verticalAlignment = alignment;
        firePropertyChange(VERTICAL_ALIGNMENT_CHANGED_PROPERTY, old, alignment);
        repaint();
    }

    public int getHorizontalAlignment() {
        return horizontalAlignment;
    }

    public void setHorizontalAlignment(int alignment) {
        int old = horizontalAlignment;
        horizontalAlignment = alignment;
        firePropertyChange(HORIZONTAL_ALIGNMENT_CHANGED_PROPERTY, old, alignment);
        repaint();
    }

    public int getVerticalTextPosition() {
        return verticalTextPosition;
    }

    public void setVerticalTextPosition(int textPosition) {
        int old = verticalTextPosition;
        verticalTextPosition = textPosition;
        firePropertyChange(VERTICAL_TEXT_POSITION_CHANGED_PROPERTY, old, textPosition);
        revalidate();
        repaint();
    }

    public int getHorizontalTextPosition() {
        return horizontalTextPosition;
    }

    public void setHorizontalTextPosition(int textPosition) {
        int old = horizontalTextPosition;
        horizontalTextPosition = textPosition;
        firePropertyChange(HORIZONTAL_TEXT_POSITION_CHANGED_PROPERTY, old, textPosition);
        revalidate();
        repaint();
    }

    public int getIconTextGap() {
        return iconTextGap;
    }

    public void setIconTextGap(int iconTextGap) {
        int old = this.iconTextGap;
        this.iconTextGap = iconTextGap;
        firePropertyChange("iconTextGap", old, iconTextGap);
        if (iconTextGap != old) {
            revalidate();
        }
        repaint();
    }

    public void setActionCommand(String actionCommand) {
        getModel().setActionCommand(actionCommand);
    }

    public String getActionCommand() {
        String ac = getModel().getActionCommand();
        if (ac == null) {
            ac = getText();
        }
        return ac;
    }

    public void setAction(Action a) {
        Action old = action;
        action = a;
        if (a != null) {
            Object name = a.getValue(Action.NAME);
            if (name != null && !hideActionText) {
                setText(name.toString());
            }
            Object icon = a.getValue(Action.SMALL_ICON);
            if (icon instanceof Icon i) {
                setIcon(i);
            }
            setEnabled(a.isEnabled());
            Object tip = a.getValue(Action.SHORT_DESCRIPTION);
            if (tip != null) {
                setToolTipText(tip.toString());
            }
        }
        firePropertyChange("action", old, a);
    }

    public Action getAction() {
        return action;
    }

    public void setHideActionText(boolean hideActionText) {
        this.hideActionText = hideActionText;
    }

    public boolean getHideActionText() {
        return hideActionText;
    }

    public boolean isBorderPainted() {
        return paintBorder;
    }

    public void setBorderPainted(boolean b) {
        boolean old = paintBorder;
        paintBorder = b;
        firePropertyChange(BORDER_PAINTED_CHANGED_PROPERTY, old, b);
        if (b != old) {
            revalidate();
            repaint();
        }
    }

    @Override
    protected void paintBorder(Graphics g) {
        if (isBorderPainted()) {
            super.paintBorder(g);
        }
    }

    public boolean isFocusPainted() {
        return paintFocus;
    }

    public void setFocusPainted(boolean b) {
        boolean old = paintFocus;
        paintFocus = b;
        firePropertyChange(FOCUS_PAINTED_CHANGED_PROPERTY, old, b);
        repaint();
    }

    public boolean isContentAreaFilled() {
        return contentAreaFilled;
    }

    public void setContentAreaFilled(boolean b) {
        boolean old = contentAreaFilled;
        contentAreaFilled = b;
        firePropertyChange(CONTENT_AREA_FILLED_CHANGED_PROPERTY, old, b);
        repaint();
    }

    public boolean isRolloverEnabled() {
        return rolloverEnabled;
    }

    public void setRolloverEnabled(boolean b) {
        boolean old = rolloverEnabled;
        rolloverEnabled = b;
        firePropertyChange(ROLLOVER_ENABLED_CHANGED_PROPERTY, old, b);
    }

    public int getMnemonic() {
        return mnemonic;
    }

    public void setMnemonic(int mnemonic) {
        this.mnemonic = mnemonic;
        if (model != null) {
            model.setMnemonic(mnemonic);
        }
    }

    public void setMnemonic(char mnemonic) {
        setMnemonic((int) Character.toUpperCase(mnemonic));
    }

    public void setDisplayedMnemonicIndex(int index) {
        mnemonicIndex = index;
    }

    public int getDisplayedMnemonicIndex() {
        return mnemonicIndex;
    }

    public void setMultiClickThreshhold(long threshhold) {
        multiClickThreshhold = threshhold;
    }

    public long getMultiClickThreshhold() {
        return multiClickThreshhold;
    }

    @Override
    public void setEnabled(boolean b) {
        if (!b && model.isRollover()) {
            model.setRollover(false);
        }
        super.setEnabled(b);
        model.setEnabled(b);
    }

    public Object[] getSelectedObjects() {
        if (!isSelected()) {
            return null;
        }
        return new Object[]{getText()};
    }

    @Override
    protected boolean takesFocus() {
        return true;
    }

    // ------------------------------------------------------------------ size and drawing (Java's standard button)

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        if (ui != null) {
            Dimension d = ui.getPreferredSize(this);
            if (d != null) {
                return d;
            }
        }
        if (getComponentCount() > 0) {
            return super.getPreferredSize();
        }
        Icon icon = getIcon();
        String t = getText();
        Font font = getFont();
        if (font == null) {
            return super.getPreferredSize();
        }
        FontMetrics fm = getFontMetrics(font);
        Rectangle iconR = new Rectangle();
        Rectangle textR = new Rectangle();
        Rectangle viewR = new Rectangle(Short.MAX_VALUE, Short.MAX_VALUE);
        SwingUtilities.layoutCompoundLabel(this, fm, t, icon, getVerticalAlignment(), getHorizontalAlignment(),
                getVerticalTextPosition(), getHorizontalTextPosition(), viewR, iconR, textR,
                (t == null ? 0 : getIconTextGap()));
        Rectangle r = iconR.union(textR);
        Insets insets = getInsets();
        r.width += insets.left + insets.right;
        r.height += insets.top + insets.bottom;
        return r.getSize();
    }

    @Override
    public Dimension getMinimumSize() {
        if (isMinimumSizeSet()) {
            return super.getMinimumSize();
        }
        if (ui == null && getComponentCount() == 0) {
            return getPreferredSize();
        }
        return super.getMinimumSize();
    }

    @Override
    public Dimension getMaximumSize() {
        if (isMaximumSizeSet()) {
            return super.getMaximumSize();
        }
        if (ui == null && getComponentCount() == 0) {
            return getPreferredSize();
        }
        return super.getMaximumSize();
    }

    /** The icon for the state the button is in now. */
    Icon currentIcon() {
        ButtonModel m = getModel();
        Icon icon = getIcon();
        if (!m.isEnabled()) {
            return m.isSelected() ? getDisabledSelectedIcon() : getDisabledIcon();
        }
        if (m.isPressed() && m.isArmed() && getPressedIcon() != null) {
            return getPressedIcon();
        }
        if (isRolloverEnabled() && m.isRollover()) {
            if (m.isSelected() && getRolloverSelectedIcon() != null) {
                return getRolloverSelectedIcon();
            }
            if (getRolloverIcon() != null) {
                return getRolloverIcon();
            }
        }
        if (m.isSelected() && getSelectedIcon() != null) {
            return getSelectedIcon();
        }
        return icon;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (ui != null) {
            super.paintComponent(g);
            return;
        }
        ButtonModel m = getModel();
        if (isContentAreaFilled() && isOpaque()) {
            g.setColor(m.isArmed() && m.isPressed() || m.isSelected() && this instanceof JToggleButton
                    ? UIManager.getColor("Button.select") : getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        paintLabel(g);
    }

    /** Draws the icon and text of the button as Java's standard buttons do. */
    void paintLabel(Graphics g) {
        Font f = getFont();
        if (f == null) {
            return;
        }
        FontMetrics fm = getFontMetrics(f);
        Insets i = getInsets();
        Rectangle viewR = new Rectangle(i.left, i.top, getWidth() - (i.right + i.left), getHeight() - (i.bottom + i.top));
        Rectangle textR = new Rectangle();
        Rectangle iconR = new Rectangle();
        Icon icon = currentIcon();
        String t = SwingUtilities.layoutCompoundLabel(this, fm, getText(), icon, getVerticalAlignment(),
                getHorizontalAlignment(), getVerticalTextPosition(), getHorizontalTextPosition(), viewR, iconR, textR,
                getText() == null ? 0 : getIconTextGap());
        if (icon != null) {
            icon.paintIcon(this, g, iconR.x, iconR.y);
        }
        if (t != null && !t.isEmpty()) {
            g.setFont(f);
            g.setColor(getModel().isEnabled() ? getForeground() : UIManager.getColor(prefix() + ".disabledText") != null
                    ? UIManager.getColor(prefix() + ".disabledText") : UIManager.getColor("Button.disabledText"));
            g.drawString(t, textR.x, textR.y + fm.getAscent());
        }
    }

    @Override
    protected String paramString() {
        return super.paramString() + ",text=" + text;
    }
}
