package swing.plaf.metal;

/** Stands in for javax.swing.plaf.metal.MetalLookAndFeel on Android: Java's standard look. */
public class MetalLookAndFeel extends swing.LookAndFeel {
    public MetalLookAndFeel() {
    }

    @Override
    public String getName() {
        return "Metal";
    }

    @Override
    public String getID() {
        return "Metal";
    }

    @Override
    public String getDescription() {
        return "The Java(tm) Look and Feel";
    }
}
