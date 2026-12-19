package swing;

import awt.Dialog;
import awt.Frame;
import awt.Window;

/** Stands in for javax.swing.JDialog on Android: a window over the main one, drawn on the phone's screen. */
public class JDialog extends Dialog implements WindowConstants, RootPaneContainer {
    public JDialog() {
        this((Frame) null, false);
    }

    public JDialog(Frame owner) {
        this(owner, false);
    }

    public JDialog(Frame owner, boolean modal) {
        this(owner, "", modal);
    }

    public JDialog(Frame owner, String title) {
        this(owner, title, false);
    }

    public JDialog(Frame owner, String title, boolean modal) {
        super(owner, title, modal);
        setUpRoot();
    }

    public JDialog(Dialog owner) {
        this(owner, false);
    }

    public JDialog(Dialog owner, boolean modal) {
        this(owner, "", modal);
    }

    public JDialog(Dialog owner, String title) {
        this(owner, title, false);
    }

    public JDialog(Dialog owner, String title, boolean modal) {
        super(owner, title, modal);
        setUpRoot();
    }

    public JDialog(Window owner) {
        this(owner, Dialog.ModalityType.MODELESS);
    }

    public JDialog(Window owner, ModalityType modalityType) {
        this(owner, "", modalityType);
    }

    public JDialog(Window owner, String title) {
        this(owner, title, Dialog.ModalityType.MODELESS);
    }

    public JDialog(Window owner, String title, ModalityType modalityType) {
        super(owner, title, modalityType);
        setUpRoot();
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
