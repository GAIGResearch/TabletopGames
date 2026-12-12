package web;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import utilities.JsonUtilsJackson;

/**
 * Sends what a frame shows to the browser. On a tick when something in the frame has asked to be repainted (or every
 * few seconds regardless), the frame's root pane is painted into an image, which is split into square tiles, and the
 * tiles that changed since the last image are sent, each as a PNG.
 * <p>
 * Each frame is one binary message: a 4-byte big-endian length, a JSON header of that length
 * ({@code {seq, w, h, fw, fh, zoom, tiles: [{x, y, w, h, len}]}}), then the tiles' PNG bytes in header order. The image
 * and tiles are in device pixels; fw and fh are the frame's own size, in its own pixels; zoom is the scale at which the
 * browser is to show it (CSS pixels per frame pixel), so that the frame may be shown smaller or larger than its own
 * size (see GameSession.fitFrame).
 */
class FrameStreamer {

    static final int TILE = 128;
    static final long TICK_MS = 100;
    // An extra frame is sent NUDGE_MS after the browser's input, so that its effect shows before the next tick, unless
    // another was sent within NUDGE_GAP_MS.
    static final long NUDGE_MS = 15, NUDGE_GAP_MS = 30;
    // A frame is painted only when something in it has asked to be repainted (see DirtyTracker), and at least this
    // often, in case something changed without asking.
    static final long REFRESH_MS = 2000;

    private final JFrame frame;
    private final Sender out;
    private final ScheduledExecutorService ticker = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "web-frames");
        t.setDaemon(true);
        return t;
    });
    private volatile double scale, zoom;
    private int[] previous;
    private int previousW, previousH;
    // The images are painted into in turn: one is the last sent (whose pixels are previous), and the other, spare, is
    // painted next. An image may be tens of megabytes, too much to allocate on every tick.
    private BufferedImage previousImage, spare;
    private long seq;
    private Dimension frameSize;
    // set to send the whole image on the next tick
    private volatile boolean resendAll;
    private final AtomicBoolean nudged = new AtomicBoolean();
    private volatile long lastTick;
    private long lastPaint;
    private volatile boolean rescaled;

    FrameStreamer(JFrame frame, Sender out, double scale, double zoom) {
        this.frame = frame;
        this.out = out;
        this.scale = scale;
        this.zoom = zoom;
    }

    void start() {
        ticker.scheduleWithFixedDelay(this::tick, 0, TICK_MS, TimeUnit.MILLISECONDS);
    }

    void stop() {
        ticker.shutdownNow();
        DirtyTracker.forget(frame);
    }

    /**
     * @param scale image pixels per frame pixel
     * @param zoom  CSS pixels per frame pixel, at which the browser shows the frame
     */
    void setScale(double scale, double zoom) {
        if (scale != this.scale || zoom != this.zoom) rescaled = true;
        this.scale = scale;
        this.zoom = zoom;
    }

    /**
     * Sends the whole image on the next tick, not just what changed.
     */
    void resendAll() {
        resendAll = true;
    }

    /**
     * Sends a frame soon, ahead of the next tick, as the browser's input may have changed what the frame shows.
     */
    void nudge() {
        if (nudged.compareAndSet(false, true)) {
            try {
                ticker.schedule(() -> {
                    nudged.set(false);
                    if (System.currentTimeMillis() - lastTick >= NUDGE_GAP_MS) tick();
                }, NUDGE_MS, TimeUnit.MILLISECONDS);
            } catch (RejectedExecutionException e) {
                // the streamer has stopped
            }
        }
    }

    private void tick() {
        long now = System.currentTimeMillis();
        lastTick = now;
        if (!out.isOpen()) return;
        // taken before painting, so that a repaint asked for while painting is painted on the next tick
        boolean dirty = DirtyTracker.takeDirty(frame);
        if (!dirty && !resendAll && !rescaled && now - lastPaint < REFRESH_MS) return;
        lastPaint = now;
        rescaled = false;
        try {
            BufferedImage image = paint();
            if (image != null) send(image);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // a failed tick is retried on the next one; it must not end the schedule
            e.printStackTrace();
        }
    }

    private BufferedImage paint() throws Exception {
        BufferedImage[] result = new BufferedImage[1];
        Dimension[] size = new Dimension[1];
        double scale = this.scale;
        SwingUtilities.invokeAndWait(() -> {
            JRootPane root = frame.getRootPane();
            size[0] = root.getSize();
            int w = (int) Math.ceil(root.getWidth() * scale), h = (int) Math.ceil(root.getHeight() * scale);
            if (w <= 0 || h <= 0) return;
            BufferedImage image = spare != null && spare.getWidth() == w && spare.getHeight() == h
                    ? spare : new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            // as a new image would be, so that what the frame leaves unpainted matches the image last sent
            g.setBackground(Color.BLACK);
            g.clearRect(0, 0, w, h);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.scale(scale, scale);
            root.paint(g);
            g.dispose();
            result[0] = image;
        });
        frameSize = size[0];
        return result[0];
    }

    private void send(BufferedImage image) throws IOException {
        int w = image.getWidth(), h = image.getHeight();
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        boolean full = previous == null || w != previousW || h != previousH || resendAll;
        resendAll = false;

        List<Rectangle> changed = new ArrayList<>();
        for (int y = 0; y < h; y += TILE)
            for (int x = 0; x < w; x += TILE) {
                Rectangle tile = new Rectangle(x, y, Math.min(TILE, w - x), Math.min(TILE, h - y));
                if (full || tileChanged(pixels, tile, w))
                    changed.add(tile);
            }
        previous = pixels;
        previousW = w;
        previousH = h;
        // the image is kept until the next is sent, and the one it replaces is painted into next
        spare = previousImage;
        previousImage = image;
        if (changed.isEmpty()) return;

        List<byte[]> pngs = changed.parallelStream()
                .map(t -> png(image.getSubimage(t.x, t.y, t.width, t.height)))
                .toList();

        ObjectNode header = JsonUtilsJackson.object();
        header.put("seq", ++seq);
        header.put("w", w);
        header.put("h", h);
        header.put("fw", frameSize.width);
        header.put("fh", frameSize.height);
        header.put("zoom", zoom);
        ArrayNode tiles = JsonUtilsJackson.array();
        int total = 0;
        for (int i = 0; i < changed.size(); i++) {
            Rectangle t = changed.get(i);
            ObjectNode tile = JsonUtilsJackson.object();
            tile.put("x", t.x);
            tile.put("y", t.y);
            tile.put("w", t.width);
            tile.put("h", t.height);
            tile.put("len", pngs.get(i).length);
            tiles.add(tile);
            total += pngs.get(i).length;
        }
        header.set("tiles", tiles);
        byte[] headerBytes = header.toString().getBytes(StandardCharsets.UTF_8);

        ByteBuffer message = ByteBuffer.allocate(4 + headerBytes.length + total);
        message.putInt(headerBytes.length).put(headerBytes);
        for (byte[] png : pngs) message.put(png);
        message.flip();
        out.sendBinary(message);
    }

    private boolean tileChanged(int[] pixels, Rectangle tile, int w) {
        for (int row = tile.y; row < tile.y + tile.height; row++) {
            int from = row * w + tile.x, to = from + tile.width;
            if (!Arrays.equals(pixels, from, to, previous, from, to))
                return true;
        }
        return false;
    }

    private static byte[] png(BufferedImage tile) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(tile, "png", bytes);
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
