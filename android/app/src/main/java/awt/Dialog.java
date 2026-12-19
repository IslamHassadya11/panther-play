package awt;

/** Stands in for java.awt.Dialog on Android: a window over the main one; a modal one waits until it closes. */
public class Dialog extends Window {
    public enum ModalityType { MODELESS, DOCUMENT_MODAL, APPLICATION_MODAL, TOOLKIT_MODAL }

    public enum ModalExclusionType { NO_EXCLUDE, APPLICATION_EXCLUDE, TOOLKIT_EXCLUDE }

    public static final ModalityType DEFAULT_MODALITY_TYPE = ModalityType.APPLICATION_MODAL;
    private ModalityType modalityType = ModalityType.MODELESS;
    private String title = "";
    private boolean undecorated;
    private boolean resizable = true;

    public Dialog(Frame owner) {
        this(owner, "", false);
    }

    public Dialog(Frame owner, boolean modal) {
        this(owner, "", modal);
    }

    public Dialog(Frame owner, String title) {
        this(owner, title, false);
    }

    public Dialog(Frame owner, String title, boolean modal) {
        this((Window) owner, title, modal ? DEFAULT_MODALITY_TYPE : ModalityType.MODELESS);
    }

    public Dialog(Dialog owner) {
        this(owner, "", false);
    }

    public Dialog(Dialog owner, String title) {
        this(owner, title, false);
    }

    public Dialog(Dialog owner, String title, boolean modal) {
        this((Window) owner, title, modal ? DEFAULT_MODALITY_TYPE : ModalityType.MODELESS);
    }

    public Dialog(Window owner) {
        this(owner, "", ModalityType.MODELESS);
    }

    public Dialog(Window owner, String title) {
        this(owner, title, ModalityType.MODELESS);
    }

    public Dialog(Window owner, ModalityType modalityType) {
        this(owner, "", modalityType);
    }

    public Dialog(Window owner, String title, ModalityType modalityType) {
        super(owner);
        this.title = title == null ? "" : title;
        this.modalityType = modalityType == null ? ModalityType.MODELESS : modalityType;
    }

    public boolean isModal() {
        return modalityType != ModalityType.MODELESS;
    }

    public void setModal(boolean modal) {
        setModalityType(modal ? DEFAULT_MODALITY_TYPE : ModalityType.MODELESS);
    }

    public ModalityType getModalityType() {
        return modalityType;
    }

    public void setModalityType(ModalityType type) {
        modalityType = type == null ? ModalityType.MODELESS : type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        String old = this.title;
        this.title = title == null ? "" : title;
        firePropertyChange("title", old, this.title);
    }

    public boolean isUndecorated() {
        return undecorated;
    }

    public void setUndecorated(boolean undecorated) {
        this.undecorated = undecorated;
    }

    public boolean isResizable() {
        return resizable;
    }

    public void setResizable(boolean resizable) {
        this.resizable = resizable;
    }

    @Override
    public void setVisible(boolean b) {
        boolean wasVisible = isVisible();
        super.setVisible(b);
        if (b && !wasVisible && isModal()) {
            if (EventQueue.isDispatchThread()) {
                EventQueue.waitOnEventThread(() -> !isVisible());
            } else {
                synchronized (this) {
                    while (isVisible()) {
                        try {
                            wait(50);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                }
            }
        }
    }
}
