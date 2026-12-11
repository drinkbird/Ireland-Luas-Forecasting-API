import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Draws the Play listing's icon (512 x 512) and feature graphic (1024 x 500), with the same tram as
 * res/drawable/ic_launcher_foreground.xml. Run from this folder: java StoreGraphics.java
 */
public class StoreGraphics {
    static final Color AMBER = new Color(0xFFB300);
    static final Color DARK = new Color(0x1A1A1A);
    static final Color BACKGROUND = new Color(0x2B2118);

    public static void main(String[] args) throws IOException {
        BufferedImage icon = new BufferedImage(512, 512, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = graphics(icon);
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, 512, 512);
        // The middle 72 of the drawing's 108 units are what a launcher shows.
        g.scale(512 / 72.0, 512 / 72.0);
        g.translate(-18, -18);
        tram(g);
        ImageIO.write(icon, "png", new File("icon-512.png"));

        BufferedImage feature = new BufferedImage(1024, 500, BufferedImage.TYPE_INT_RGB);
        g = graphics(feature);
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, 1024, 500);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 92));
        g.drawString("Next Tram", 430, 235);
        g.setColor(AMBER);
        g.setFont(new Font("SansSerif", Font.PLAIN, 44));
        g.drawString("Luas times on your watch", 434, 310);
        g.translate(20, 20);
        g.scale(460 / 108.0, 460 / 108.0);
        tram(g);
        ImageIO.write(feature, "png", new File("feature-graphic.png"));
    }

    static Graphics2D graphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    static void tram(Graphics2D g) {
        g.setColor(AMBER);
        g.fill(new RoundRectangle2D.Double(34, 32, 40, 42, 16, 16));
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(47, 26, 61, 26));
        g.draw(new Line2D.Double(54, 26, 54, 32));
        g.draw(new Line2D.Double(42, 78, 38, 83));
        g.draw(new Line2D.Double(66, 78, 70, 83));
        g.setColor(DARK);
        g.fill(new RoundRectangle2D.Double(40, 39, 28, 18, 4, 4));
        g.fill(new Ellipse2D.Double(40.5, 62.5, 6, 6));
        g.fill(new Ellipse2D.Double(61.5, 62.5, 6, 6));
    }
}
