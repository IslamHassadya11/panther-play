package swing;

import awt.Component;
import awt.Image;
import swing.plaf.LabelUI;

/** Stands in for javax.swing.JLabel on Android. */
public class JLabel extends JComponent implements SwingConstants {
    private String text = "";
    private Icon defaultIcon;
    private Icon disabledIcon;
    private int verticalAlignment = CENTER;
    private int horizontalAlignment = LEADING;
    private int verticalTextPosition = CENTER;
    private int horizontalTextPosition = TRAILING;
    private int iconTextGap = 4;
    private int mnemonic = awt.event.KeyEvent.VK_UNDEFINED;
    private int mnemonicIndex = -1;
    protected Component labelFor;

    public JLabel(String text, Icon icon, int horizontalAlignment) {
        setText(text);
        setIcon(icon);
        setHorizontalAlignment(horizontalAlignment);
        updateUI();
        setAlignmentX(LEFT_ALIGNMENT);
    }

    public JLabel(String text, int horizontalAlignment) {
        this(text, null, horizontalAlignment);
    }

    public JLabel(String text) {
        this(text, null, LEADING);
    }

    public JLabel(Icon image, int horizontalAlignment) {
        this(null, image, horizontalAlignment);
    }

    public JLabel(Icon image) {
        this(null, image, CENTER);
    }

    public JLabel() {
        this("", null, LEADING);
    }

    public LabelUI getUI() {
        return (LabelUI) ui;
    }

    public void setUI(LabelUI ui) {
        super.setUI(ui);
    }

    @Override
    public void updateUI() {
        setUI((LabelUI) UIManager.getUI(this));
    }

    @Override
    public String getUIClassID() {
        return "LabelUI";
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        String oldValue = this.text;
        this.text = text;
        firePropertyChange("text", oldValue, text);
        if (text == null || oldValue == null || !text.equals(oldValue)) {
            revalidate();
            repaint();
        }
    }

    public Icon getIcon() {
        return defaultIcon;
    }

    public void setIcon(Icon icon) {
        Icon oldValue = defaultIcon;
        defaultIcon = icon;
        if ((defaultIcon != oldValue) && !(disabledIcon instanceof ImageIcon)) {
            disabledIcon = null;
        }
        firePropertyChange("icon", oldValue, defaultIcon);
        if (defaultIcon != oldValue) {
            revalidate();
            repaint();
        }
    }

    public Icon getDisabledIcon() {
        return disabledIcon != null ? disabledIcon : defaultIcon;
    }

    public void setDisabledIcon(Icon disabledIcon) {
        this.disabledIcon = disabledIcon;
        repaint();
    }

    public void setDisplayedMnemonic(int key) {
        mnemonic = key;
    }

    public void setDisplayedMnemonic(char aChar) {
        mnemonic = Character.toUpperCase(aChar);
    }

    public int getDisplayedMnemonic() {
        return mnemonic;
    }

    public void setDisplayedMnemonicIndex(int index) {
        mnemonicIndex = index;
    }

    public int getDisplayedMnemonicIndex() {
        return mnemonicIndex;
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
            repaint();
        }
    }

    public int getVerticalAlignment() {
        return verticalAlignment;
    }

    public void setVerticalAlignment(int alignment) {
        if (alignment == verticalAlignment) {
            return;
        }
        int old = verticalAlignment;
        verticalAlignment = alignment;
        firePropertyChange("verticalAlignment", old, alignment);
        repaint();
    }

    public int getHorizontalAlignment() {
        return horizontalAlignment;
    }

    public void setHorizontalAlignment(int alignment) {
        if (alignment == horizontalAlignment) {
            return;
        }
        int old = horizontalAlignment;
        horizontalAlignment = alignment;
        firePropertyChange("horizontalAlignment", old, alignment);
        repaint();
    }

    public int getVerticalTextPosition() {
        return verticalTextPosition;
    }

    public void setVerticalTextPosition(int textPosition) {
        if (textPosition == verticalTextPosition) {
            return;
        }
        int old = verticalTextPosition;
        verticalTextPosition = textPosition;
        firePropertyChange("verticalTextPosition", old, textPosition);
        revalidate();
        repaint();
    }

    public int getHorizontalTextPosition() {
        return horizontalTextPosition;
    }

    public void setHorizontalTextPosition(int textPosition) {
        int old = horizontalTextPosition;
        horizontalTextPosition = textPosition;
        firePropertyChange("horizontalTextPosition", old, textPosition);
        revalidate();
        repaint();
    }

    public Component getLabelFor() {
        return labelFor;
    }

    public void setLabelFor(Component c) {
        Component old = labelFor;
        labelFor = c;
        firePropertyChange("labelFor", old, c);
    }

    @Override
    public boolean imageUpdate(Image img, int infoflags, int x, int y, int w, int h) {
        return false;
    }
}
