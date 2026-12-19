package swing;

import awt.Component;
import awt.Graphics;
import awt.Image;

/** Stands in for javax.swing.ImageIcon on Android. */
public class ImageIcon implements Icon, java.io.Serializable {
    private Image image;
    private String description;

    public ImageIcon() {
    }

    public ImageIcon(Image image) {
        this.image = image;
    }

    public ImageIcon(Image image, String description) {
        this.image = image;
        this.description = description;
    }

    public ImageIcon(java.net.URL location) {
        try {
            this.image = imageio.ImageIO.read(location);
        } catch (java.io.IOException e) {
            this.image = null;
        }
    }

    public ImageIcon(String filename) {
        try {
            this.image = imageio.ImageIO.read(new java.io.File(filename));
        } catch (java.io.IOException e) {
            this.image = null;
        }
    }

    public Image getImage() {
        return image;
    }

    public void setImage(Image image) {
        this.image = image;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        if (image != null) {
            g.drawImage(image, x, y, c);
        }
    }

    @Override
    public int getIconWidth() {
        return image == null ? -1 : image.getWidth(null);
    }

    @Override
    public int getIconHeight() {
        return image == null ? -1 : image.getHeight(null);
    }
}
