package swing;

import awt.Component;
import swing.filechooser.FileFilter;
import swing.filechooser.FileNameExtensionFilter;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Stands in for javax.swing.JFileChooser on Android: the phone's own file picker opens instead. */
public class JFileChooser extends JComponent {
    public static final int OPEN_DIALOG = 0;
    public static final int SAVE_DIALOG = 1;
    public static final int CUSTOM_DIALOG = 2;
    public static final int CANCEL_OPTION = 1;
    public static final int APPROVE_OPTION = 0;
    public static final int ERROR_OPTION = -1;
    public static final int FILES_ONLY = 0;
    public static final int DIRECTORIES_ONLY = 1;
    public static final int FILES_AND_DIRECTORIES = 2;
    public static final String SELECTED_FILE_CHANGED_PROPERTY = "SelectedFileChangedProperty";
    public static final String FILE_FILTER_CHANGED_PROPERTY = "fileFilterChanged";
    private File selectedFile;
    private File currentDirectory;
    private String dialogTitle;
    private FileFilter fileFilter;
    private final List<FileFilter> filters = new ArrayList<>();
    private boolean acceptAll = true;
    private int fileSelectionMode = FILES_ONLY;
    private boolean multiSelection;

    public JFileChooser() {
    }

    public JFileChooser(String currentDirectoryPath) {
        currentDirectory = currentDirectoryPath == null ? null : new File(currentDirectoryPath);
    }

    public JFileChooser(File currentDirectory) {
        this.currentDirectory = currentDirectory;
    }

    public File getSelectedFile() {
        return selectedFile;
    }

    public void setSelectedFile(File file) {
        File old = selectedFile;
        selectedFile = file;
        firePropertyChange(SELECTED_FILE_CHANGED_PROPERTY, old, file);
    }

    public File[] getSelectedFiles() {
        return selectedFile == null ? new File[0] : new File[]{selectedFile};
    }

    public void setMultiSelectionEnabled(boolean b) {
        multiSelection = b;
    }

    public File getCurrentDirectory() {
        return currentDirectory;
    }

    public void setCurrentDirectory(File dir) {
        currentDirectory = dir;
    }

    public void setDialogTitle(String dialogTitle) {
        this.dialogTitle = dialogTitle;
    }

    public String getDialogTitle() {
        return dialogTitle;
    }

    public void setFileSelectionMode(int mode) {
        fileSelectionMode = mode;
    }

    public void addChoosableFileFilter(FileFilter filter) {
        if (filter != null && !filters.contains(filter)) {
            filters.add(filter);
        }
        setFileFilter(filter);
    }

    public boolean removeChoosableFileFilter(FileFilter f) {
        return filters.remove(f);
    }

    public FileFilter[] getChoosableFileFilters() {
        return filters.toArray(new FileFilter[0]);
    }

    public void setAcceptAllFileFilterUsed(boolean b) {
        acceptAll = b;
    }

    public boolean isAcceptAllFileFilterUsed() {
        return acceptAll;
    }

    public void setFileFilter(FileFilter filter) {
        FileFilter old = fileFilter;
        fileFilter = filter;
        firePropertyChange(FILE_FILTER_CHANGED_PROPERTY, old, filter);
    }

    public FileFilter getFileFilter() {
        return fileFilter;
    }

    private String[] extensions() {
        List<String> out = new ArrayList<>();
        List<FileFilter> all = new ArrayList<>(filters);
        if (fileFilter != null && !all.contains(fileFilter)) {
            all.add(fileFilter);
        }
        for (FileFilter f : all) {
            if (f instanceof FileNameExtensionFilter e) {
                out.addAll(java.util.Arrays.asList(e.getExtensions()));
            }
        }
        return out.toArray(new String[0]);
    }

    public int showOpenDialog(Component parent) {
        return show(false);
    }

    public int showSaveDialog(Component parent) {
        return show(true);
    }

    public int showDialog(Component parent, String approveButtonText) {
        return show(false);
    }

    private int show(boolean save) {
        awt.Display.Host host = awt.Display.host();
        if (host == null) {
            return ERROR_OPTION;
        }
        File[] chosen = new File[1];
        boolean[] done = new boolean[1];
        String name = selectedFile == null ? null : selectedFile.getName();
        host.chooseFile(save, name, extensions(), file -> awt.EventQueue.invokeLater(() -> {
            chosen[0] = file;
            done[0] = true;
        }));
        if (awt.EventQueue.isDispatchThread()) {
            awt.EventQueue.waitOnEventThread(() -> done[0]);
        } else {
            while (!done[0]) {
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return ERROR_OPTION;
                }
            }
        }
        if (chosen[0] == null) {
            return CANCEL_OPTION;
        }
        setSelectedFile(chosen[0]);
        return APPROVE_OPTION;
    }

    public void approveSelection() {
    }

    public void cancelSelection() {
    }
}
