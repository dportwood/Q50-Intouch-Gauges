import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.TexturePaint;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.HashMap;

import com.q50intouch.gauges.core.Gfx;

/** Desktop implementation of Gfx on Java2D, for rendering previews and screenshots. */
public final class Java2DGfx implements Gfx {
    private static final HashMap<String, BufferedImage> CACHE = new HashMap<String, BufferedImage>();
    private static Font[] fonts;

    private Graphics2D g;
    private final ArrayDeque<Graphics2D> stack = new ArrayDeque<Graphics2D>();

    public Java2DGfx(Graphics2D g) {
        this.g = g;
        hints(g);
    }

    static void hints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    public static void loadFonts(File dir) throws Exception {
        String[] f = {"Inter-Light.ttf", "Inter-Medium.ttf", "Inter-SemiBold.ttf", "Inter-Bold.ttf", "Inter-ExtraBold.ttf"};
        fonts = new Font[7];
        for (int i = 0; i < f.length; i++) fonts[i] = Font.createFont(Font.TRUETYPE_FONT, new File(dir, f[i]));
        fonts[MONO] = new Font("Consolas", Font.PLAIN, 12);
        fonts[MONO_BOLD] = new Font("Consolas", Font.BOLD, 12);
    }

    private static Color c(int argb) { return new Color(argb, true); }

    private Font font(int f, float size) { return fonts[f].deriveFont(size); }

    public void save() { stack.push(g); g = (Graphics2D) g.create(); }
    public void restore() { g.dispose(); g = stack.pop(); }
    public void translate(float dx, float dy) { g.translate(dx, dy); }
    public void clip(float l, float t, float r, float b) { g.clip(new Rectangle2D.Float(l, t, r - l, b - t)); }

    public void rect(float l, float t, float r, float b, int color) {
        g.setColor(c(color));
        g.fill(new Rectangle2D.Float(l, t, r - l, b - t));
    }

    public void roundRect(float l, float t, float r, float b, float radius, int color) {
        g.setColor(c(color));
        g.fill(new RoundRectangle2D.Float(l, t, r - l, b - t, radius * 2, radius * 2));
    }

    public void strokeRoundRect(float l, float t, float r, float b, float radius, float width, int color) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(width));
        g.draw(new RoundRectangle2D.Float(l, t, r - l, b - t, radius * 2, radius * 2));
    }

    public void circle(float cx, float cy, float radius, int color) {
        g.setColor(c(color));
        g.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));
    }

    public void strokeCircle(float cx, float cy, float radius, float width, int color) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(width));
        g.draw(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));
    }

    public void arc(float cx, float cy, float radius, float startDeg, float sweepDeg, float width, int color, boolean roundCap) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(width, roundCap ? BasicStroke.CAP_ROUND : BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Float(cx - radius, cy - radius, radius * 2, radius * 2, -startDeg, -sweepDeg, Arc2D.OPEN));
    }

    public void line(float x1, float y1, float x2, float y2, float width, int color, boolean roundCap) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(width, roundCap ? BasicStroke.CAP_ROUND : BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(x1, y1, x2, y2));
    }

    public void polyline(float[] xy, int n, float width, int color, boolean closed) {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(xy[0], xy[1]);
        for (int i = 1; i < n; i++) p.lineTo(xy[i * 2], xy[i * 2 + 1]);
        if (closed) p.closePath();
        g.setColor(c(color));
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(p);
    }

    public void polygon(float[] xy, int n, int color) {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(xy[0], xy[1]);
        for (int i = 1; i < n; i++) p.lineTo(xy[i * 2], xy[i * 2 + 1]);
        p.closePath();
        g.setColor(c(color));
        g.fill(p);
    }

    public void text(String s, float x, float y, int font, float size, int color, int align) {
        Font f = font(font, size);
        g.setFont(f);
        g.setColor(c(color));
        float w = (float) f.getStringBounds(s, g.getFontRenderContext()).getWidth();
        float dx = align == LEFT ? 0 : (align == CENTER ? -w / 2 : -w);
        g.drawString(s, x + dx, y);
    }

    public float textWidth(String s, int font, float size) {
        return (float) font(font, size).getStringBounds(s, g.getFontRenderContext()).getWidth();
    }

    public void gradientRect(float l, float t, float r, float b, int c1, int c2, boolean vertical) {
        g.setPaint(vertical ? new GradientPaint(l, t, c(c1), l, b, c(c2)) : new GradientPaint(l, t, c(c1), r, t, c(c2)));
        g.fill(new Rectangle2D.Float(l, t, r - l, b - t));
    }

    public void radialRect(float l, float t, float r, float b, float cx, float cy, float radius, int c1, int c2) {
        g.setPaint(new RadialGradientPaint(cx, cy, radius, new float[] {0f, 1f}, new Color[] {c(c1), c(c2)}));
        g.fill(new Rectangle2D.Float(l, t, r - l, b - t));
    }

    public void tile(String key, int[] argb, int tw, int th, float l, float t, float r, float b) {
        BufferedImage img = CACHE.get("tile:" + key);
        if (img == null) {
            img = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
            img.setRGB(0, 0, tw, th, argb, 0, tw);
            CACHE.put("tile:" + key, img);
        }
        g.setPaint(new TexturePaint(img, new Rectangle2D.Float(0, 0, tw, th)));
        g.fill(new Rectangle2D.Float(l, t, r - l, b - t));
    }

    public void layer(String key, int w, int h, Painter painter) {
        BufferedImage img = CACHE.get("layer:" + key);
        if (img == null) {
            img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D lg = img.createGraphics();
            painter.paint(new Java2DGfx(lg));
            lg.dispose();
            CACHE.put("layer:" + key, img);
        }
        g.setComposite(AlphaComposite.SrcOver);
        g.drawImage(img, 0, 0, null);
    }
}
