package accessibility;

/** Stands in for javax.accessibility.Accessible on Android. */
public interface Accessible {
    AccessibleContext getAccessibleContext();
}
