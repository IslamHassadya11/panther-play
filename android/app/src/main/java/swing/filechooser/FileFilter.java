package swing.filechooser;

import java.io.File;

/** Stands in for javax.swing.filechooser.FileFilter on Android. */
public abstract class FileFilter {
    public abstract boolean accept(File f);

    public abstract String getDescription();
}
