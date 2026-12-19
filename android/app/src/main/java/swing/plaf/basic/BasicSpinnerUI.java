package swing.plaf.basic;

import awt.Component;
import awt.Container;
import awt.Dimension;
import awt.Graphics;
import awt.Insets;
import awt.LayoutManager;
import awt.event.MouseAdapter;
import awt.event.MouseEvent;
import swing.JButton;
import swing.JComponent;
import swing.JSpinner;
import swing.LookAndFeel;
import swing.SwingConstants;
import swing.Timer;
import swing.UIManager;
import swing.plaf.ComponentUI;
import swing.plaf.SpinnerUI;

/** Stands in for javax.swing.plaf.basic.BasicSpinnerUI on Android (Java's layout of the arrows). */
public class BasicSpinnerUI extends SpinnerUI {
    protected JSpinner spinner;
    private Component nextButton;
    private Component previousButton;
    private Component editor;

    public static ComponentUI createUI(JComponent c) {
        return new BasicSpinnerUI();
    }

    @Override
    public void installUI(JComponent c) {
        this.spinner = (JSpinner) c;
        installDefaults();
        installListeners();
        nextButton = createNextButton();
        previousButton = createPreviousButton();
        editor = spinner.getEditor();
        spinner.setLayout(createLayout());
        if (nextButton != null) {
            spinner.add(nextButton, "Next");
        }
        if (previousButton != null) {
            spinner.add(previousButton, "Previous");
        }
        spinner.add(editor, "Editor");
        spinner.addPropertyChangeListener("editor", e -> {
            if (editor != null) {
                spinner.remove(editor);
            }
            editor = spinner.getEditor();
            spinner.add(editor, "Editor");
            spinner.revalidate();
        });
    }

    @Override
    public void uninstallUI(JComponent c) {
        spinner.removeAll();
        spinner.setLayout(null);
    }

    protected void installDefaults() {
        spinner.setLayout(createLayout());
        LookAndFeel.installColorsAndFont(spinner, "Spinner.background", "Spinner.foreground", "Spinner.font");
        LookAndFeel.installProperty(spinner, "opaque", Boolean.TRUE);
    }

    protected void installListeners() {
    }

    protected LayoutManager createLayout() {
        return new SpinnerLayout();
    }

    protected Component createPreviousButton() {
        Component c = createArrowButton(SwingConstants.SOUTH);
        c.setName("Spinner.previousButton");
        installPreviousButtonListeners(c);
        return c;
    }

    protected Component createNextButton() {
        Component c = createArrowButton(SwingConstants.NORTH);
        c.setName("Spinner.nextButton");
        installNextButtonListeners(c);
        return c;
    }

    private Component createArrowButton(int direction) {
        JButton b = new BasicArrowButton(direction);
        b.setInheritsPopupMenu(true);
        return b;
    }

    protected void installNextButtonListeners(Component c) {
        installButtonListeners(c, true);
    }

    protected void installPreviousButtonListeners(Component c) {
        installButtonListeners(c, false);
    }

    private void installButtonListeners(Component c, boolean next) {
        Timer repeat = new Timer(60, null);
        repeat.setInitialDelay(300);
        repeat.addActionListener(e -> step(next));
        c.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!spinner.isEnabled()) {
                    return;
                }
                step(next);
                repeat.start();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                repeat.stop();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                repeat.stop();
            }
        });
    }

    private void step(boolean next) {
        try {
            spinner.commitEdit();
        } catch (java.text.ParseException ignored) {
            // The value stays as it was.
        }
        Object value = next ? spinner.getNextValue() : spinner.getPreviousValue();
        if (value != null) {
            spinner.setValue(value);
        }
    }

    @Override
    public void paint(Graphics g, JComponent c) {
    }

    /** The layout of Java's spinner: the editor, and the two arrows above each other at the end. */
    private final class SpinnerLayout implements LayoutManager {
        @Override
        public void addLayoutComponent(String name, Component c) {
        }

        @Override
        public void removeLayoutComponent(Component c) {
        }

        private Dimension preferredSize(Component c) {
            return c == null ? new Dimension(0, 0) : c.getPreferredSize();
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Dimension nextD = preferredSize(nextButton);
            Dimension previousD = preferredSize(previousButton);
            Dimension editorD = preferredSize(editor);
            editorD.height = ((editorD.height + 1) / 2) * 2;
            Dimension size = new Dimension(editorD.width, editorD.height);
            size.width += Math.max(nextD.width, previousD.width);
            Insets insets = parent.getInsets();
            size.width += insets.left + insets.right;
            size.height += insets.top + insets.bottom;
            return size;
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return preferredLayoutSize(parent);
        }

        private void setBounds(Component c, int x, int y, int width, int height) {
            if (c != null) {
                c.setBounds(x, y, width, height);
            }
        }

        @Override
        public void layoutContainer(Container parent) {
            int width = parent.getWidth();
            int height = parent.getHeight();
            Insets insets = parent.getInsets();
            if (nextButton == null && previousButton == null) {
                setBounds(editor, insets.left, insets.top, width - insets.left - insets.right,
                        height - insets.top - insets.bottom);
                return;
            }
            Dimension nextD = preferredSize(nextButton);
            Dimension previousD = preferredSize(previousButton);
            int buttonsWidth = Math.max(nextD.width, previousD.width);
            int editorHeight = height - (insets.top + insets.bottom);
            Insets buttonInsets = UIManager.getInsets("Spinner.arrowButtonInsets");
            if (buttonInsets == null) {
                buttonInsets = insets;
            }
            int editorX, editorWidth, buttonsX;
            if (parent.getComponentOrientation().isLeftToRight()) {
                editorX = insets.left;
                editorWidth = width - insets.left - buttonsWidth - buttonInsets.right;
                buttonsX = width - buttonsWidth - buttonInsets.right;
            } else {
                buttonsX = buttonInsets.left;
                editorX = buttonsX + buttonsWidth;
                editorWidth = width - buttonInsets.left - buttonsWidth - insets.right;
            }
            int nextY = buttonInsets.top;
            int nextHeight = (height / 2) + (height % 2) - nextY;
            int previousY = buttonInsets.top + nextHeight;
            int previousHeight = height - previousY - buttonInsets.bottom;
            setBounds(editor, editorX, insets.top, editorWidth, editorHeight);
            setBounds(nextButton, buttonsX, nextY, buttonsWidth, nextHeight);
            setBounds(previousButton, buttonsX, previousY, buttonsWidth, previousHeight);
        }
    }
}
