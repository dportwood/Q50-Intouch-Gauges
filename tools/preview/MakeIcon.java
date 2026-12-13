import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.Textures;

/**
 * Draws the 96 x 96 launcher icons on the carbon twill tile:
 * gauges: a chrome-rimmed red italic R over two slanted red-and-chrome speed stripes (original mark);
 * probe: a magnifier over signal lines.
 *
 *   MakeIcon <fontsDir> <gauges.png> <probe.png> [preview.png]
 */
public final class MakeIcon {
    private static final int S = 96, K = 4, B = S * K;     // drawn at 4x, then scaled down
    private static Font inter;

    public static void main(String[] a) throws Exception {
        Java2DGfx.loadFonts(new File(a[0]));
        inter = Font.createFont(Font.TRUETYPE_FONT, new File(a[0], "Inter-ExtraBold.ttf"));
        BufferedImage gauges = gauges();
        write(scale(gauges, S), new File(a[1]));
        write(scale(probe(), S), new File(a[2]));
        if (a.length > 3) write(scale(gauges, 256), new File(a[3]));
    }

    private static void write(BufferedImage img, File out) throws Exception {
        out.getParentFile().mkdirs();
        ImageIO.write(img, "png", out);
    }

    // ---- gauges: R over speed stripes ---------------------------------------------------

    private static BufferedImage gauges() {
        BufferedImage img = new BufferedImage(B, B, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = base(img);

        // speed stripes behind, leaning right, a little dimmer so the R reads first
        float slant = 26 * K;
        Shape main = para(27 * K, 24 * K, 70 * K, slant);
        Shape thin = para(55 * K, 9 * K, 70 * K, slant);
        for (Shape s : new Shape[] {main, thin}) badge(g, s, 3.4f, 0.72f, BasicStroke.JOIN_MITER);

        // italic R in front, offset left so the stripes show to its right
        GlyphVector gv = inter.deriveFont(68f * K).createGlyphVector(g.getFontRenderContext(), "R");
        Shape glyph = gv.getOutline();
        Rectangle2D bb = glyph.getBounds2D();
        AffineTransform at = new AffineTransform();
        at.translate(B * 0.44, B / 2.0);
        at.shear(-0.2, 0);
        at.translate(-bb.getCenterX(), -bb.getCenterY());
        Shape r = at.createTransformedShape(glyph);
        // dark halo separates the letter from the stripes
        g.setColor(new Color(0, 0, 0, 150));
        g.setStroke(new BasicStroke(11f * K, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(AffineTransform.getTranslateInstance(1.5 * K, 2.5 * K).createTransformedShape(r));
        badge(g, r, 3.2f, 1f, BasicStroke.JOIN_ROUND, 5.5f);
        frame(g);
        g.dispose();
        return img;
    }

    private static void badge(Graphics2D g, Shape s, float inset, float alpha, int join) {
        badge(g, s, inset, alpha, join, 0);
    }

    /** Chrome rim and fill, red face inset by `inset`, gloss on the top 42%. */
    private static void badge(Graphics2D g, Shape s, float inset, float alpha, int join, float rim) {
        Rectangle2D b = s.getBounds2D();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        if (alpha >= 1f) {
            g.setColor(new Color(0, 0, 0, 120));
            g.fill(AffineTransform.getTranslateInstance(1.5 * K, 2.5 * K).createTransformedShape(s));
        }
        g.setPaint(chrome((float) b.getMinY(), (float) b.getMaxY()));
        if (rim > 0) {
            g.setStroke(new BasicStroke(rim * K, BasicStroke.CAP_ROUND, join));
            g.draw(s);
        }
        g.fill(s);
        Area face = new Area(s);
        face.subtract(new Area(new BasicStroke(inset * K, BasicStroke.CAP_ROUND, join).createStrokedShape(s)));
        g.setPaint(red((float) b.getMinY(), (float) b.getMaxY()));
        g.fill(face);
        Area gloss = new Area(face);
        gloss.intersect(new Area(new Rectangle2D.Double(0, b.getMinY(), B, b.getHeight() * 0.42)));
        g.setPaint(new GradientPaint(0, (float) b.getMinY(), new Color(255, 255, 255, 110), 0,
                (float) (b.getMinY() + b.getHeight() * 0.42), new Color(255, 255, 255, 0)));
        g.fill(gloss);
        g.setComposite(AlphaComposite.SrcOver);
    }

    // ---- probe: magnifier over signal lines (unchanged) -------------------------------------

    private static BufferedImage probe() {
        BufferedImage img = new BufferedImage(B, B, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = base(img);
        g2.scale(K, K);
        Gfx g = new Java2DGfx(g2);
        g.line(20, 30, 76, 30, 5, 0x99FFFFFF, true);
        g.line(20, 48, 48, 48, 5, 0x99FFFFFF, true);
        g.line(20, 66, 36, 66, 5, 0x99FFFFFF, true);
        g.strokeCircle(60, 60, 14, 6, Draw.WHITE);
        g.line(70, 70, 80, 80, 6, Draw.RED, true);
        g2.scale(1.0 / K, 1.0 / K);
        frame(g2);
        g2.dispose();
        return img;
    }

    // ---- shared ---------------------------------------------------------------------------

    private static void hints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    private static BufferedImage scale(BufferedImage src, int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D d = img.createGraphics();
        hints(d);
        d.setComposite(AlphaComposite.Src);
        d.drawImage(src.getScaledInstance(size, size, java.awt.Image.SCALE_AREA_AVERAGING), 0, 0, null);
        d.dispose();
        return img;
    }

    /** Carbon twill tile with sheen and vignette, clipped to a rounded square. */
    private static Graphics2D base(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        hints(g);
        g.setClip(new RoundRectangle2D.Float(2 * K, 2 * K, (S - 4) * K, (S - 4) * K, 44 * K, 44 * K));
        BufferedImage tile = new BufferedImage(Textures.TWILL, Textures.TWILL, BufferedImage.TYPE_INT_ARGB);
        tile.setRGB(0, 0, Textures.TWILL, Textures.TWILL, Textures.twill(), 0, Textures.TWILL);
        g.setPaint(new TexturePaint(tile, new Rectangle2D.Float(0, 0, Textures.TWILL * K * 0.75f, Textures.TWILL * K * 0.75f)));
        g.fillRect(0, 0, B, B);
        g.setPaint(new RadialGradientPaint(B * 0.3f, B * 0.05f, B * 0.9f, new float[] {0f, 1f},
                new Color[] {new Color(255, 255, 255, 46), new Color(255, 255, 255, 0)}));
        g.fillRect(0, 0, B, B);
        g.setPaint(new RadialGradientPaint(B * 0.5f, B * 1.1f, B * 0.8f, new float[] {0f, 1f},
                new Color[] {new Color(0, 0, 0, 150), new Color(0, 0, 0, 0)}));
        g.fillRect(0, 0, B, B);
        return g;
    }

    private static LinearGradientPaint chrome(float y0, float y1) {
        return new LinearGradientPaint(0, y0, 0, y1, new float[] {0f, 0.35f, 0.5f, 0.62f, 1f},
                new Color[] {new Color(0xFFFFFF), new Color(0xC9CCD1), new Color(0x5E6168), new Color(0xE8EAED), new Color(0x8A8E96)});
    }

    private static LinearGradientPaint red(float y0, float y1) {
        return new LinearGradientPaint(0, y0, 0, y1, new float[] {0f, 0.5f, 1f},
                new Color[] {new Color(0xFF6A5E), new Color(0xE0241A), new Color(0x8E0E08)});
    }

    private static void frame(Graphics2D g) {
        g.setClip(null);
        g.setStroke(new BasicStroke(1.2f * K));
        g.setPaint(new LinearGradientPaint(0, 0, 0, B, new float[] {0f, 1f},
                new Color[] {new Color(255, 255, 255, 70), new Color(255, 255, 255, 10)}));
        g.draw(new RoundRectangle2D.Float(2.6f * K, 2.6f * K, (S - 5.2f) * K, (S - 5.2f) * K, 42 * K, 42 * K));
    }

    /** Parallelogram: bottom-left x, width w, height h centred vertically, leaning right by slant. */
    private static Shape para(float x, float w, float h, float slant) {
        float top = (B - h) / 2f, bot = top + h;
        Path2D.Float p = new Path2D.Float();
        p.moveTo(x + slant, top);
        p.lineTo(x + slant + w, top);
        p.lineTo(x + w, bot);
        p.lineTo(x, bot);
        p.closePath();
        return p;
    }
}
