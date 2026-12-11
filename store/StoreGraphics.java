import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

/**
 * Draws the Play listing's icon (512 x 512) and feature graphic (1024 x 500), with the same tram as
 * res/drawable/ic_launcher_foreground.xml. Run from this folder: java StoreGraphics.java
 */
public class StoreGraphics {
    static final Color AMBER = new Color(0xFFB300);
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

    /**
     * Google's Material Symbols "tram" (Rounded, filled), under the Apache License 2.0:
     * https://github.com/google/material-design-icons. The same path as the app's icons.
     */
    static final String TRAM = "M160-260v-380q0-97 85-127t195-33l30-60H310q-13 0-21.5-8.5T280-890q0-13 8.5-21.5T310-920h340q13 0 21.5 8.5T680-890q0 13-8.5 21.5T650-860H550l-30 60q119 3 199.5 32.5T800-640v380q0 59-40.5 99.5T660-120l20 20q17 17 8 38.5T655-40q-7 0-13.5-2.5T630-50l-70-70H400l-70 70q-5 5-11.5 7.5T305-40q-23 0-32.5-21.5T280-100l20-20q-59 0-99.5-40.5T160-260Zm320 20q25 0 42.5-17.5T540-300q0-25-17.5-42.5T480-360q-25 0-42.5 17.5T420-300q0 25 17.5 42.5T480-240ZM240-480h480v-120H240v120Z";

    /** Fills the tram as res/drawable/ic_launcher_foreground.xml places it in a 108-unit square. */
    static void tram(Graphics2D g) {
        AffineTransform saved = g.getTransform();
        g.translate(26, 82);
        g.scale(56 / 960.0, 56 / 960.0);
        g.setColor(AMBER);
        g.fill(path(TRAM));
        g.setTransform(saved);
    }

    /** Reads the SVG path commands the icon uses: M, L, H, V, Q, T and Z, absolute or relative. */
    static Path2D path(String data) {
        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Matcher m = Pattern.compile("[A-Za-z]|-?(?:\\d+\\.?\\d*|\\.\\d+)").matcher(data);
        java.util.List<String> tokens = new java.util.ArrayList<>();
        while (m.find()) tokens.add(m.group());
        double x = 0, y = 0, startX = 0, startY = 0, ctrlX = 0, ctrlY = 0;
        char command = 'M', previous = ' ';
        int i = 0;
        while (i < tokens.size()) {
            if (Character.isLetter(tokens.get(i).charAt(0))) command = tokens.get(i++).charAt(0);
            boolean rel = Character.isLowerCase(command);
            double ox = rel ? x : 0, oy = rel ? y : 0;
            switch (Character.toUpperCase(command)) {
                case 'M' -> {
                    x = ox + num(tokens, i++); y = oy + num(tokens, i++);
                    p.moveTo(x, y); startX = x; startY = y;
                    command = rel ? 'l' : 'L'; // Further pairs are lines.
                }
                case 'L' -> { x = ox + num(tokens, i++); y = oy + num(tokens, i++); p.lineTo(x, y); }
                case 'H' -> { x = ox + num(tokens, i++); p.lineTo(x, y); }
                case 'V' -> { y = oy + num(tokens, i++); p.lineTo(x, y); }
                case 'Q' -> {
                    ctrlX = ox + num(tokens, i++); ctrlY = oy + num(tokens, i++);
                    x = ox + num(tokens, i++); y = oy + num(tokens, i++);
                    p.quadTo(ctrlX, ctrlY, x, y);
                }
                case 'T' -> {
                    boolean smooth = "QT".indexOf(Character.toUpperCase(previous)) >= 0;
                    ctrlX = smooth ? 2 * x - ctrlX : x; ctrlY = smooth ? 2 * y - ctrlY : y;
                    x = ox + num(tokens, i++); y = oy + num(tokens, i++);
                    p.quadTo(ctrlX, ctrlY, x, y);
                }
                case 'Z' -> { p.closePath(); x = startX; y = startY; }
                default -> throw new IllegalArgumentException("Unsupported path command " + command);
            }
            previous = command;
        }
        return p;
    }

    static double num(java.util.List<String> tokens, int i) {
        return Double.parseDouble(tokens.get(i));
    }
}
