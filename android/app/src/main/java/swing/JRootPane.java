package swing;

import awt.BorderLayout;
import awt.Component;
import awt.Container;
import awt.Dimension;
import awt.Insets;
import awt.LayoutManager2;

/** Stands in for javax.swing.JRootPane on Android: the layered pane with the content pane, and the glass pane. */
public class JRootPane extends JComponent {
    public static final int NONE = 0;
    public static final int FRAME = 1;
    public static final int PLAIN_DIALOG = 2;
    protected Container contentPane;
    protected JLayeredPane layeredPane;
    protected Component glassPane;
    protected JButton defaultButton;
    private int windowDecorationStyle;

    public JRootPane() {
        setGlassPane(createGlassPane());
        setLayeredPane(createLayeredPane());
        setContentPane(createContentPane());
        setLayout(createRootLayout());
        setDoubleBuffered(true);
        LookAndFeel.installColors(this, "RootPane.background", "Panel.foreground");
        // Enter presses the default button, as in Java's standard look.
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(awt.event.KeyEvent.VK_ENTER, 0), "press");
        getActionMap().put("press", new AbstractAction() {
            @Override
            public void actionPerformed(awt.event.ActionEvent e) {
                if (defaultButton != null && defaultButton.isShowing() && defaultButton.isEnabled()) {
                    defaultButton.doClick();
                }
            }

            @Override
            public boolean accept(Object sender) {
                return defaultButton != null && defaultButton.isShowing() && defaultButton.isEnabled();
            }
        });
    }

    protected Component createGlassPane() {
        JComponent c = new JPanel();
        c.setName(this.getName() + ".glassPane");
        c.setVisible(false);
        ((JPanel) c).setOpaque(false);
        return c;
    }

    protected JLayeredPane createLayeredPane() {
        JLayeredPane p = new JLayeredPane();
        p.setName(this.getName() + ".layeredPane");
        return p;
    }

    protected Container createContentPane() {
        JComponent c = new JPanel();
        c.setName(this.getName() + ".contentPane");
        c.setLayout(new BorderLayout());
        return c;
    }

    protected LayoutManager2 createRootLayout() {
        return new RootLayout();
    }

    public void setContentPane(Container content) {
        if (content == null) {
            throw new awt.IllegalComponentStateException("contentPane cannot be set to null.");
        }
        if (contentPane != null && contentPane.getParent() == layeredPane) {
            layeredPane.remove(contentPane);
        }
        contentPane = content;
        layeredPane.add(contentPane, JLayeredPane.FRAME_CONTENT_LAYER);
        revalidate();
    }

    public Container getContentPane() {
        return contentPane;
    }

    public void setLayeredPane(JLayeredPane layered) {
        if (layered == null) {
            throw new awt.IllegalComponentStateException("layeredPane cannot be set to null.");
        }
        if (layeredPane != null && layeredPane.getParent() == this) {
            remove(layeredPane);
        }
        layeredPane = layered;
        add(layeredPane, -1);
    }

    public JLayeredPane getLayeredPane() {
        return layeredPane;
    }

    public void setGlassPane(Component glass) {
        if (glass == null) {
            throw new NullPointerException("glassPane cannot be set to null.");
        }
        boolean visible = false;
        if (glassPane != null && glassPane.getParent() == this) {
            remove(glassPane);
            visible = glassPane.isVisible();
        }
        glass.setVisible(visible);
        glassPane = glass;
        add(glassPane, 0);
        if (visible) {
            repaint();
        }
    }

    public Component getGlassPane() {
        return glassPane;
    }

    public void setDefaultButton(JButton defaultButton) {
        JButton old = this.defaultButton;
        this.defaultButton = defaultButton;
        firePropertyChange("defaultButton", old, defaultButton);
        if (old != null) {
            old.repaint();
        }
        if (defaultButton != null) {
            defaultButton.repaint();
        }
    }

    public JButton getDefaultButton() {
        return defaultButton;
    }

    public void setJMenuBar(JComponent menu) {
    }

    public int getWindowDecorationStyle() {
        return windowDecorationStyle;
    }

    public void setWindowDecorationStyle(int style) {
        windowDecorationStyle = style;
    }

    @Override
    public boolean isValidateRoot() {
        return true;
    }

    @Override
    public boolean isOptimizedDrawingEnabled() {
        return !glassPane.isVisible();
    }

    @Override
    protected void addImpl(Component comp, Object constraints, int index) {
        super.addImpl(comp, constraints, index);
        if (glassPane != null && glassPane.getParent() == this && getComponent(0) != glassPane) {
            add(glassPane, 0);
        }
    }

    protected class RootLayout implements LayoutManager2, java.io.Serializable {
        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Insets i = getInsets();
            Dimension rd = contentPane != null ? contentPane.getPreferredSize() : parent.getSize();
            return new Dimension(rd.width + i.left + i.right, rd.height + i.top + i.bottom);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            Insets i = getInsets();
            Dimension rd = contentPane != null ? contentPane.getMinimumSize() : parent.getSize();
            return new Dimension(rd.width + i.left + i.right, rd.height + i.top + i.bottom);
        }

        @Override
        public Dimension maximumLayoutSize(Container target) {
            Insets i = getInsets();
            Dimension rd = contentPane != null ? contentPane.getMaximumSize() : new Dimension(Integer.MAX_VALUE,
                    Integer.MAX_VALUE);
            return new Dimension(Math.min(rd.width, Integer.MAX_VALUE - i.left - i.right) + i.left + i.right,
                    Math.min(rd.height, Integer.MAX_VALUE - i.top - i.bottom) + i.top + i.bottom);
        }

        @Override
        public void layoutContainer(Container parent) {
            Insets i = getInsets();
            int w = parent.getWidth() - i.right - i.left;
            int h = parent.getHeight() - i.top - i.bottom;
            if (layeredPane != null) {
                layeredPane.setBounds(i.left, i.top, w, h);
            }
            if (glassPane != null) {
                glassPane.setBounds(i.left, i.top, w, h);
            }
            if (contentPane != null) {
                contentPane.setBounds(0, 0, w, h);
            }
        }

        @Override
        public void addLayoutComponent(String name, Component comp) {
        }

        @Override
        public void removeLayoutComponent(Component comp) {
        }

        @Override
        public void addLayoutComponent(Component comp, Object constraints) {
        }

        @Override
        public float getLayoutAlignmentX(Container target) {
            return 0.0f;
        }

        @Override
        public float getLayoutAlignmentY(Container target) {
            return 0.0f;
        }

        @Override
        public void invalidateLayout(Container target) {
        }
    }
}
