import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

import com.q50intouch.gauges.core.Draw;
import com.q50intouch.gauges.core.Gfx;
import com.q50intouch.gauges.core.Textures;

/**
 * Draws the 96 x 96 launcher icons: a carbon tile with a red gauge ring (gauges) or a
 * magnifier over signal lines (probe).
 *
 *   MakeIcon <fontsDir> <gauges.png> <probe.png>
 */
public final class MakeIcon {
    public static void main(String[] a) throws Exception {
        Java2DGfx.loadFonts(new File(a[0]));
        write(new File(a[1]), false);
        write(new File(a[2]), true);
    }

    private static void write(File out, boolean probe) throws Exception {
        int s = 96, k = 4;                       // draw at 4x, then scale down for clean edges
        BufferedImage big = new BufferedImage(s * k, s * k, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = big.createGraphics();
        Java2DGfx.hints(g2);
        g2.setClip(new RoundRectangle2D.Float(2 * k, 2 * k, (s - 4) * k, (s - 4) * k, 44 * k, 44 * k));
        g2.scale(k, k);
        Gfx g = new Java2DGfx(g2);
        g.tile("twill", Textures.twill(), Textures.TWILL, Textures.TWILL, 0, 0, s, s);
        g.radialRect(0, 0, s, s, s * 0.3f, s * 0.05f, s * 0.9f, 0x30FFFFFF, 0x00FFFFFF);
        g.radialRect(0, 0, s, s, s * 0.5f, s * 1.1f, s * 0.8f, 0x90000000, 0x00000000);
        if (!probe) {
            g.arc(48, 52, 28, 135, 270, 9, 0x26FFFFFF, true);
            g.arc(48, 52, 28, 135, 190, 9, Draw.RED, true);
            g.circle(48, 52, 5, Draw.WHITE);
            g.line(48, 52, 66, 38, 3.5f, Draw.WHITE, true);
        } else {
            g.line(20, 30, 76, 30, 5, 0x99FFFFFF, true);
            g.line(20, 48, 48, 48, 5, 0x99FFFFFF, true);
            g.line(20, 66, 36, 66, 5, 0x99FFFFFF, true);
            g.strokeCircle(60, 60, 14, 6, Draw.WHITE);
            g.line(70, 70, 80, 80, 6, Draw.RED, true);
        }
        g2.dispose();
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D d = img.createGraphics();
        d.setComposite(AlphaComposite.Src);
        d.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        d.drawImage(big.getScaledInstance(s, s, java.awt.Image.SCALE_AREA_AVERAGING), 0, 0, null);
        d.dispose();
        out.getParentFile().mkdirs();
        ImageIO.write(img, "png", out);
    }
}
