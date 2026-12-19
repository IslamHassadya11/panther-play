package swing;

import awt.event.ActionEvent;
import awt.event.ActionListener;
import awt.event.ItemEvent;
import awt.event.ItemListener;
import swing.event.ListDataEvent;
import swing.event.ListDataListener;
import swing.event.PopupMenuListener;
import swing.plaf.ComboBoxUI;

import java.util.Vector;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.JComboBox on Android (Java's rules for choosing and telling). */
public class JComboBox<E> extends JComponent implements ListDataListener {
    protected ComboBoxModel<E> dataModel;
    protected ListCellRenderer<? super E> renderer;
    protected boolean isEditable;
    protected int maximumRowCount = 8;
    protected String actionCommand = "comboBoxChanged";
    protected Object selectedItemReminder;
    private E prototypeDisplayValue;
    private boolean firingActionEvent;
    private boolean selectingItem;
    private boolean lightWeightPopupEnabled = true;
    private final CopyOnWriteArrayList<ActionListener> actionListeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<ItemListener> itemListeners = new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<PopupMenuListener> popupListeners = new CopyOnWriteArrayList<>();

    public JComboBox(ComboBoxModel<E> aModel) {
        setModel(aModel);
        init();
    }

    public JComboBox(E[] items) {
        setModel(new DefaultComboBoxModel<>(items));
        init();
    }

    public JComboBox(Vector<E> items) {
        setModel(new DefaultComboBoxModel<>(items));
        init();
    }

    public JComboBox() {
        setModel(new DefaultComboBoxModel<>());
        init();
    }

    private void init() {
        LookAndFeel.installProperty(this, "opaque", Boolean.TRUE);
        updateUI();
    }

    public void setUI(ComboBoxUI ui) {
        super.setUI(ui);
    }

    public ComboBoxUI getUI() {
        return (ComboBoxUI) ui;
    }

    @Override
    public void updateUI() {
        setUI((ComboBoxUI) UIManager.getUI(this));
        ListCellRenderer<? super E> r = getRenderer();
        if (r instanceof awt.Component c) {
            SwingUtilities.updateComponentTreeUI(c);
        }
    }

    @Override
    public String getUIClassID() {
        return "ComboBoxUI";
    }

    @Override
    protected boolean takesFocus() {
        return true;
    }

    public void setModel(ComboBoxModel<E> aModel) {
        ComboBoxModel<E> oldModel = dataModel;
        if (oldModel != null) {
            oldModel.removeListDataListener(this);
        }
        dataModel = aModel;
        dataModel.addListDataListener(this);
        selectedItemReminder = dataModel.getSelectedItem();
        firePropertyChange("model", oldModel, dataModel);
    }

    public ComboBoxModel<E> getModel() {
        return dataModel;
    }

    public void setLightWeightPopupEnabled(boolean aFlag) {
        lightWeightPopupEnabled = aFlag;
    }

    public boolean isLightWeightPopupEnabled() {
        return lightWeightPopupEnabled;
    }

    public void setEditable(boolean aFlag) {
        boolean oldFlag = isEditable;
        isEditable = aFlag;
        firePropertyChange("editable", oldFlag, isEditable);
    }

    public boolean isEditable() {
        return isEditable;
    }

    public void setMaximumRowCount(int count) {
        int oldCount = maximumRowCount;
        maximumRowCount = count;
        firePropertyChange("maximumRowCount", oldCount, maximumRowCount);
    }

    public int getMaximumRowCount() {
        return maximumRowCount;
    }

    public void setRenderer(ListCellRenderer<? super E> aRenderer) {
        ListCellRenderer<? super E> oldRenderer = renderer;
        renderer = aRenderer;
        firePropertyChange("renderer", oldRenderer, renderer);
        invalidate();
        repaint();
    }

    public ListCellRenderer<? super E> getRenderer() {
        return renderer;
    }

    public void setSelectedItem(Object anObject) {
        Object oldSelection = selectedItemReminder;
        Object objectToSelect = anObject;
        if (oldSelection == null || !oldSelection.equals(anObject)) {
            if (anObject != null && !isEditable()) {
                boolean found = false;
                for (int i = 0; i < dataModel.getSize(); i++) {
                    E element = dataModel.getElementAt(i);
                    if (anObject.equals(element)) {
                        found = true;
                        objectToSelect = element;
                        break;
                    }
                }
                if (!found) {
                    return;
                }
            }
            selectingItem = true;
            dataModel.setSelectedItem(objectToSelect);
            selectingItem = false;
            if (selectedItemReminder != dataModel.getSelectedItem()) {
                selectedItemChanged();
            }
        }
        fireActionEvent();
    }

    public Object getSelectedItem() {
        return dataModel.getSelectedItem();
    }

    public void setSelectedIndex(int anIndex) {
        int size = dataModel.getSize();
        if (anIndex == -1) {
            setSelectedItem(null);
        } else if (anIndex < -1 || anIndex >= size) {
            throw new IllegalArgumentException("setSelectedIndex: " + anIndex + " out of bounds");
        } else {
            setSelectedItem(dataModel.getElementAt(anIndex));
        }
    }

    public int getSelectedIndex() {
        Object sObject = dataModel.getSelectedItem();
        for (int i = 0, c = dataModel.getSize(); i < c; i++) {
            Object obj = dataModel.getElementAt(i);
            if (obj != null && obj.equals(sObject)) {
                return i;
            }
        }
        return -1;
    }

    public E getPrototypeDisplayValue() {
        return prototypeDisplayValue;
    }

    public void setPrototypeDisplayValue(E prototypeDisplayValue) {
        Object oldValue = this.prototypeDisplayValue;
        this.prototypeDisplayValue = prototypeDisplayValue;
        firePropertyChange("prototypeDisplayValue", oldValue, prototypeDisplayValue);
    }

    @SuppressWarnings("unchecked")
    public void addItem(E item) {
        if (dataModel instanceof MutableComboBoxModel m) {
            ((MutableComboBoxModel<E>) m).addElement(item);
        } else {
            throw new RuntimeException("Cannot use this method with a non-Mutable data model.");
        }
    }

    @SuppressWarnings("unchecked")
    public void insertItemAt(E item, int index) {
        ((MutableComboBoxModel<E>) dataModel).insertElementAt(item, index);
    }

    @SuppressWarnings("unchecked")
    public void removeItem(Object anObject) {
        ((MutableComboBoxModel<E>) dataModel).removeElement(anObject);
    }

    @SuppressWarnings("unchecked")
    public void removeItemAt(int anIndex) {
        ((MutableComboBoxModel<E>) dataModel).removeElementAt(anIndex);
    }

    @SuppressWarnings("unchecked")
    public void removeAllItems() {
        MutableComboBoxModel<E> model = (MutableComboBoxModel<E>) dataModel;
        if (model instanceof DefaultComboBoxModel<E> d) {
            d.removeAllElements();
        } else {
            for (int i = model.getSize() - 1; i >= 0; i--) {
                model.removeElementAt(i);
            }
        }
        selectedItemReminder = null;
        if (isEditable()) {
            selectedItemReminder = null;
        }
    }

    public void showPopup() {
        setPopupVisible(true);
    }

    public void hidePopup() {
        setPopupVisible(false);
    }

    public void setPopupVisible(boolean v) {
        if (getUI() != null) {
            getUI().setPopupVisible(this, v);
        }
    }

    public boolean isPopupVisible() {
        return getUI() != null && getUI().isPopupVisible(this);
    }

    public void addItemListener(ItemListener aListener) {
        if (aListener != null) {
            itemListeners.add(aListener);
        }
    }

    public void removeItemListener(ItemListener aListener) {
        itemListeners.remove(aListener);
    }

    public ItemListener[] getItemListeners() {
        return itemListeners.toArray(new ItemListener[0]);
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

    public void addPopupMenuListener(PopupMenuListener l) {
        if (l != null) {
            popupListeners.add(l);
        }
    }

    public void removePopupMenuListener(PopupMenuListener l) {
        popupListeners.remove(l);
    }

    public PopupMenuListener[] getPopupMenuListeners() {
        return popupListeners.toArray(new PopupMenuListener[0]);
    }

    public void setActionCommand(String aCommand) {
        actionCommand = aCommand;
    }

    public String getActionCommand() {
        return actionCommand;
    }

    protected void fireItemStateChanged(ItemEvent e) {
        for (ItemListener l : itemListeners) {
            l.itemStateChanged(e);
        }
    }

    protected void fireActionEvent() {
        if (!firingActionEvent) {
            firingActionEvent = true;
            try {
                ActionEvent e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, getActionCommand(),
                        System.currentTimeMillis(), 0);
                for (ActionListener l : actionListeners) {
                    l.actionPerformed(e);
                }
            } finally {
                firingActionEvent = false;
            }
        }
    }

    protected void selectedItemChanged() {
        if (selectedItemReminder != null) {
            fireItemStateChanged(new ItemEvent(this, ItemEvent.ITEM_STATE_CHANGED, selectedItemReminder,
                    ItemEvent.DESELECTED));
        }
        selectedItemReminder = dataModel.getSelectedItem();
        if (selectedItemReminder != null) {
            fireItemStateChanged(new ItemEvent(this, ItemEvent.ITEM_STATE_CHANGED, selectedItemReminder,
                    ItemEvent.SELECTED));
        }
    }

    public Object[] getSelectedObjects() {
        Object selectedObject = getSelectedItem();
        return selectedObject == null ? new Object[0] : new Object[]{selectedObject};
    }

    @Override
    public void contentsChanged(ListDataEvent e) {
        Object oldSelection = selectedItemReminder;
        Object newSelection = dataModel.getSelectedItem();
        if (oldSelection == null || !oldSelection.equals(newSelection)) {
            selectedItemChanged();
            if (!selectingItem) {
                fireActionEvent();
            }
        }
        revalidate();
        repaint();
    }

    @Override
    public void intervalAdded(ListDataEvent e) {
        if (selectedItemReminder != dataModel.getSelectedItem()) {
            selectedItemChanged();
        }
        revalidate();
        repaint();
    }

    @Override
    public void intervalRemoved(ListDataEvent e) {
        contentsChanged(e);
    }

    public int getItemCount() {
        return dataModel.getSize();
    }

    public E getItemAt(int index) {
        return dataModel.getElementAt(index);
    }

    @Override
    public void setEnabled(boolean b) {
        super.setEnabled(b);
        firePropertyChange("enabled", !isEnabled(), isEnabled());
    }

    public void setKeySelectionManager(Object aManager) {
    }

    public void configureEditor(Object anEditor, Object anItem) {
    }
}
