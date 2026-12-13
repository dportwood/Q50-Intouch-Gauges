import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

import com.q50intouch.gauges.core.App;
import com.q50intouch.gauges.core.PerfTimer;
import com.q50intouch.gauges.core.Settings;
import com.q50intouch.gauges.core.Store;

/**
 * Renders every screen of the app at the head unit's 800 x 480 from the demo drive, so the UI
 * can be checked without the car.
 *
 *   Preview <fontsDir> <outDir>
 */
public final class Preview {
    public static void main(String[] args) throws Exception {
        File fonts = new File(args[0]), out = new File(args[1]);
        out.mkdirs();
        Java2DGfx.loadFonts(fonts);

        String[] names = {"1-home", "2-engine", "3-race-hud", "4-chassis", "5-vehicle", "6-timer", "7-explorer", "8-settings"};
        // moment of the demo drive that shows each screen at its best
        float[] at = {208.6f, 208.1f, 209.6f, 227.1f, 300.0f, 212.0f, 228.1f, 300.0f};
        long base = 1797000000000L;
        for (int i = 0; i < names.length; i++) {
            render(i, at[i], base, new File(out, names[i] + ".png"), Settings.BG_TWILL);
        }
        // launch with wheelspin, for the traction display
        render(2, 204.75f, base, new File(out, "9-launch-hud.png"), Settings.BG_TWILL);
        render(3, 204.75f, base, new File(out, "9-launch-chassis.png"), Settings.BG_TWILL);
        // background variants of the home screen
        String[] bgs = {"twill", "forged", "brushed", "black"};
        for (int b = 0; b < 4; b++) render(0, 208.6f, base, new File(out, "bg-" + bgs[b] + ".png"), b);
        System.out.println("wrote previews to " + out);
    }

    private static void render(int screen, float seconds, long base, File file, int bg) throws Exception {
        Store store = new Store.Memory();
        store.putInt("bg", bg);
        store.putInt("screen", screen);
        store.putInt("sweep", 0);
        App app = new App(store);
        app.previewAt(seconds, base);
        if (screen == 5) {
            app.timer.setMode(PerfTimer.ZERO_SIXTY);
            long day = System.currentTimeMillis();
            app.timer.addHistoryForPreview(day - 3_600_000L, 4.21f);
            app.timer.addHistoryForPreview(day - 3_900_000L, 4.33f);
            app.timer.addHistoryForPreview(day - 4L * 86_400_000L, 4.18f);
            app.timer.addHistoryForPreview(day - 4L * 86_400_000L - 600_000L, 4.40f);
            app.timer.addHistoryForPreview(day - 11L * 86_400_000L, 4.52f);
        }
        BufferedImage img = new BufferedImage(App.W, App.H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Java2DGfx gfx = new Java2DGfx(g);
        // run the frame loop through the chosen moment so springs, rates and timers settle
        long t0 = base + (long) (seconds * 1000);
        if (screen == 5) {
            // replay a launch so the timer has a real run and curve
            store.putInt("timerMode", 0);
            for (int k = -400; k <= 0; k++) app.frame(gfx, t0 + k * 33L);
        } else {
            for (int k = -360; k <= 0; k++) app.frame(gfx, t0 + k * 33L);
        }
        g.dispose();
        ImageIO.write(img, "png", file);
    }
}
