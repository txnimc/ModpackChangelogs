package ol1v3.modpackchangelogs.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A scrolled viewport: the wheel moves it smoothly, the bar on the right can be dragged, and it never scrolls past
 * its content. The owner sets the bounds and content height each frame and draws the content at {@link #offset()}.
 */
public final class ScrollArea {
    public static final int BAR = 4;
    private static final int STEP = 30;
    public int x, y, width, height;
    private int contentHeight;
    private double target, current;
    private boolean dragging;
    private double dragStartY, dragStartScroll;
    private long lastFrame;

    public void bounds(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        clamp();
    }

    public void content(int contentHeight) {
        this.contentHeight = contentHeight;
        clamp();
    }

    public int maxScroll() {
        return Math.max(0, contentHeight - height);
    }

    public boolean scrollable() {
        return maxScroll() > 0;
    }

    /** How far the content is scrolled, in whole pixels so text stays crisp. */
    public int offset() {
        return (int) Math.round(current);
    }

    public void reset() {
        target = current = 0;
    }

    public void scrollTo(double value) {
        target = value;
        clamp();
    }

    public void jumpTo(double value) {
        target = current = value;
        clamp();
    }

    /** Eases toward the target: call once a frame before drawing. */
    public void tick() {
        long now = System.nanoTime();
        double seconds = lastFrame == 0 ? 0.016 : Math.min(0.1, (now - lastFrame) / 1e9);
        lastFrame = now;
        double k = 1 - Math.pow(0.0005, seconds);
        current += (target - current) * k;
        if (Math.abs(target - current) < 0.5) current = target;
    }

    public boolean scroll(double mx, double my, double amount) {
        if (!over(mx, my) || !scrollable()) return false;
        target -= amount * STEP;
        clamp();
        return true;
    }

    public boolean over(double mx, double my) {
        return mx >= x && my >= y && mx < x + width && my < y + height;
    }

    private boolean overBar(double mx, double my) {
        return scrollable() && mx >= x + width - BAR - 2 && mx < x + width && my >= y && my < y + height;
    }

    public boolean click(double mx, double my) {
        if (!overBar(mx, my)) return false;
        int thumb = thumbHeight(), top = thumbTop();
        if (my < top || my >= top + thumb) {
            // a click beside the thumb jumps there
            double fraction = (my - y - thumb / 2.0) / Math.max(1, height - thumb);
            jumpTo(fraction * maxScroll());
        }
        dragging = true;
        dragStartY = my;
        dragStartScroll = current;
        return true;
    }

    public boolean drag(double my) {
        if (!dragging) return false;
        double perPixel = (double) maxScroll() / Math.max(1, height - thumbHeight());
        jumpTo(dragStartScroll + (my - dragStartY) * perPixel);
        return true;
    }

    public void release() {
        dragging = false;
    }

    private int thumbHeight() {
        return Math.max(16, (int) ((long) height * height / Math.max(1, contentHeight)));
    }

    private int thumbTop() {
        return y + (int) ((height - thumbHeight()) * (current / Math.max(1, maxScroll())));
    }

    public void drawBar(GuiGraphicsExtractor g, Theme theme, int mouseX, int mouseY) {
        if (!scrollable()) return;
        int bx = x + width - BAR - 1;
        g.fill(bx, y + 1, bx + BAR, y + height - 1, theme.scrollTrack());
        int top = thumbTop(), thumb = thumbHeight();
        boolean hover = dragging || overBar(mouseX, mouseY);
        g.fill(bx, Math.max(y + 1, top), bx + BAR, Math.min(y + height - 1, top + thumb), hover ? theme.scrollThumbHover() : theme.scrollThumb());
    }

    private void clamp() {
        target = Math.max(0, Math.min(maxScroll(), target));
        current = Math.max(0, Math.min(maxScroll(), current));
    }
}
