package swing;

import awt.BorderLayout;
import awt.Component;
import awt.Container;
import awt.Dimension;
import awt.Insets;
import awt.LayoutManager;
import swing.event.ChangeEvent;
import swing.event.ChangeListener;
import swing.plaf.SpinnerUI;

import java.text.DecimalFormat;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.JSpinner on Android. */
public class JSpinner extends JComponent {
    private SpinnerModel model;
    private JComponent editor;
    private final ChangeListener modelListener = e -> fireStateChanged();
    private final CopyOnWriteArrayList<ChangeListener> changeListeners = new CopyOnWriteArrayList<>();

    public JSpinner(SpinnerModel model) {
        if (model == null) {
            throw new NullPointerException("model cannot be null");
        }
        this.model = model;
        this.editor = createEditor(model);
        model.addChangeListener(modelListener);
        updateUI();
    }

    public JSpinner() {
        this(new SpinnerNumberModel());
    }

    public SpinnerUI getUI() {
        return (SpinnerUI) ui;
    }

    public void setUI(SpinnerUI ui) {
        super.setUI(ui);
    }

    @Override
    public String getUIClassID() {
        return "SpinnerUI";
    }

    @Override
    public void updateUI() {
        setUI((SpinnerUI) UIManager.getUI(this));
        invalidate();
    }

    protected JComponent createEditor(SpinnerModel model) {
        if (model instanceof SpinnerNumberModel) {
            return new NumberEditor(this);
        }
        return new DefaultEditor(this);
    }

    public void setModel(SpinnerModel model) {
        if (model == null) {
            throw new IllegalArgumentException("null model");
        }
        if (!model.equals(this.model)) {
            SpinnerModel oldModel = this.model;
            this.model = model;
            oldModel.removeChangeListener(modelListener);
            model.addChangeListener(modelListener);
            firePropertyChange("model", oldModel, model);
            setEditor(createEditor(model));
            repaint();
        }
    }

    public SpinnerModel getModel() {
        return model;
    }

    public Object getValue() {
        return getModel().getValue();
    }

    public void setValue(Object value) {
        getModel().setValue(value);
    }

    public Object getNextValue() {
        return getModel().getNextValue();
    }

    public Object getPreviousValue() {
        return getModel().getPreviousValue();
    }

    public void commitEdit() throws java.text.ParseException {
        if (editor instanceof DefaultEditor de) {
            de.commitEdit();
        }
    }

    public void addChangeListener(ChangeListener listener) {
        if (listener != null) {
            changeListeners.add(listener);
        }
    }

    public void removeChangeListener(ChangeListener listener) {
        changeListeners.remove(listener);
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

    public void setEditor(JComponent editor) {
        if (editor == null) {
            throw new IllegalArgumentException("null editor");
        }
        if (!editor.equals(this.editor)) {
            JComponent oldEditor = this.editor;
            this.editor = editor;
            if (oldEditor instanceof DefaultEditor de) {
                de.dismiss(this);
            }
            firePropertyChange("editor", oldEditor, editor);
            revalidate();
            repaint();
        }
    }

    public JComponent getEditor() {
        return editor;
    }

    @Override
    protected boolean takesFocus() {
        return false;
    }

    /** Stands in for javax.swing.JSpinner.DefaultEditor on Android. */
    public static class DefaultEditor extends JPanel implements ChangeListener, LayoutManager {
        public DefaultEditor(JSpinner spinner) {
            super(null);
            JFormattedTextField ftf = new JFormattedTextField();
            ftf.setName("Spinner.formattedTextField");
            ftf.setValue(spinner.getValue());
            ftf.addPropertyChangeListener("value", e -> {
                Object v = ftf.getValue();
                JSpinner s = getSpinner();
                if (s != null && v != null && !v.equals(s.getValue())) {
                    try {
                        s.setValue(v);
                    } catch (IllegalArgumentException ex) {
                        ftf.setValue(s.getValue());
                    }
                }
            });
            ftf.setEditable(false);
            ftf.setInheritsPopupMenu(true);
            String toolTipText = spinner.getToolTipText();
            if (toolTipText != null) {
                ftf.setToolTipText(toolTipText);
            }
            add(ftf);
            setLayout(this);
            spinner.addChangeListener(this);
        }

        protected void dismiss(JSpinner spinner) {
            spinner.removeChangeListener(this);
        }

        public JSpinner getSpinner() {
            for (Component c = this; c != null; c = c.getParent()) {
                if (c instanceof JSpinner s) {
                    return s;
                }
            }
            return null;
        }

        public JFormattedTextField getTextField() {
            return (JFormattedTextField) getComponent(0);
        }

        @Override
        public void stateChanged(ChangeEvent e) {
            JSpinner spinner = (JSpinner) e.getSource();
            getTextField().setValue(spinner.getValue());
        }

        public void commitEdit() throws java.text.ParseException {
            getTextField().commitEdit();
        }

        @Override
        public void addLayoutComponent(String name, Component child) {
        }

        @Override
        public void removeLayoutComponent(Component child) {
        }

        private Dimension insetSize(Container parent) {
            Insets insets = parent.getInsets();
            return new Dimension(insets.left + insets.right, insets.top + insets.bottom);
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Dimension preferredSize = insetSize(parent);
            if (parent.getComponentCount() > 0) {
                Dimension childSize = getComponent(0).getPreferredSize();
                preferredSize.width += childSize.width;
                preferredSize.height += childSize.height;
            }
            return preferredSize;
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            Dimension minimumSize = insetSize(parent);
            if (parent.getComponentCount() > 0) {
                Dimension childSize = getComponent(0).getMinimumSize();
                minimumSize.width += childSize.width;
                minimumSize.height += childSize.height;
            }
            return minimumSize;
        }

        @Override
        public void layoutContainer(Container parent) {
            if (parent.getComponentCount() > 0) {
                Insets insets = parent.getInsets();
                int w = parent.getWidth() - (insets.left + insets.right);
                int h = parent.getHeight() - (insets.top + insets.bottom);
                getComponent(0).setBounds(insets.left, insets.top, w, h);
            }
        }
    }

    /** Stands in for javax.swing.JSpinner.NumberEditor on Android. */
    public static class NumberEditor extends DefaultEditor {
        private final DecimalFormat format;

        public NumberEditor(JSpinner spinner) {
            this(spinner, "#,##0.###");
        }

        public NumberEditor(JSpinner spinner, String decimalFormatPattern) {
            super(spinner);
            format = new DecimalFormat(decimalFormatPattern);
            JFormattedTextField ftf = getTextField();
            ftf.setFormat(format);
            ftf.setEditable(true);
            ftf.setHorizontalAlignment(JTextField.RIGHT);
            ftf.setColumns(4);
        }

        public DecimalFormat getFormat() {
            return format;
        }

        public SpinnerNumberModel getModel() {
            return (SpinnerNumberModel) getSpinner().getModel();
        }
    }
}
