package swing;

/** Stands in for javax.swing.JFrame on Android: the main window, filling the phone's screen. */
public class JFrame extends awt.Frame implements WindowConstants, RootPaneContainer {
    public static final int EXIT_ON_CLOSE = 3;

    public JFrame() {
        this("");
    }

    public JFrame(String title) {
        super(title);
        setUpRoot();
    }

    public JFrame(awt.GraphicsConfiguration gc) {
        this("");
    }

    public JFrame(String title, awt.GraphicsConfiguration gc) {
        this(title);
    }

    public static void setDefaultLookAndFeelDecorated(boolean defaultLookAndFeelDecorated) {
    }

    public static boolean isDefaultLookAndFeelDecorated() {
        return false;
    }

    protected JRootPane rootPane;
    protected boolean rootPaneCheckingEnabled;
    private int defaultCloseOperation = HIDE_ON_CLOSE;

    private void setUpRoot() {
        setLayout(new awt.BorderLayout());
        rootPane = createRootPane();
        super.addImpl(rootPane, awt.BorderLayout.CENTER, -1);
        rootPaneCheckingEnabled = true;
        setBackground(UIManager.getColor("control"));
        addWindowListener(new awt.event.WindowAdapter() {
            @Override
            public void windowClosing(awt.event.WindowEvent e) {
                switch (defaultCloseOperation) {
                    case HIDE_ON_CLOSE -> setVisible(false);
                    case DISPOSE_ON_CLOSE -> dispose();
                    case EXIT_ON_CLOSE -> {
                        if (awt.Display.host() != null) {
                            awt.Display.host().exit();
                        }
                    }
                    default -> {
                    }
                }
            }
        });
    }

    protected JRootPane createRootPane() {
        JRootPane rp = new JRootPane();
        rp.setOpaque(true);
        return rp;
    }

    public void setDefaultCloseOperation(int operation) {
        int old = defaultCloseOperation;
        defaultCloseOperation = operation;
        firePropertyChange("defaultCloseOperation", old, operation);
    }

    public int getDefaultCloseOperation() {
        return defaultCloseOperation;
    }

    @Override
    protected void addImpl(awt.Component comp, Object constraints, int index) {
        if (rootPaneCheckingEnabled) {
            getContentPane().add(comp, constraints, index);
        } else {
            super.addImpl(comp, constraints, index);
        }
    }

    @Override
    public void remove(awt.Component comp) {
        if (comp == rootPane) {
            super.remove(comp);
        } else {
            getContentPane().remove(comp);
        }
    }

    @Override
    public void setLayout(awt.LayoutManager manager) {
        if (rootPaneCheckingEnabled) {
            getContentPane().setLayout(manager);
        } else {
            super.setLayout(manager);
        }
    }

    @Override
    public JRootPane getRootPane() {
        return rootPane;
    }

    @Override
    public awt.Container getContentPane() {
        return getRootPane().getContentPane();
    }

    @Override
    public void setContentPane(awt.Container contentPane) {
        getRootPane().setContentPane(contentPane);
    }

    @Override
    public JLayeredPane getLayeredPane() {
        return getRootPane().getLayeredPane();
    }

    @Override
    public void setLayeredPane(JLayeredPane layeredPane) {
        getRootPane().setLayeredPane(layeredPane);
    }

    @Override
    public awt.Component getGlassPane() {
        return getRootPane().getGlassPane();
    }

    @Override
    public void setGlassPane(awt.Component glassPane) {
        getRootPane().setGlassPane(glassPane);
    }

    public void setJMenuBar(JComponent menubar) {
    }

    @Override
    public awt.Graphics getGraphics() {
        return super.getGraphics();
    }

    @Override
    public void update(awt.Graphics g) {
        paint(g);
    }
}
