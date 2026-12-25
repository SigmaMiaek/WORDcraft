package pl.wordcraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureResources;
import pl.wordcraft.media.MediaFrame;

/** One screen owns both buffers and reuses them for consecutive video frames. */
final class MediaTexture implements AutoCloseable {
    private NativeImage pixels;
    private TextureResources texture;

    void update(MediaFrame frame) {
        if (frame == null) return;
        if (pixels == null || pixels.getWidth() != frame.width() || pixels.getHeight() != frame.height()) {
            close();
            pixels = new NativeImage(frame.width(), frame.height(), false);
        }
        copyPixels(pixels, frame);
        if (texture == null) {
            texture = TextureResources.from2dImage(() -> "WORDcraft local multimedia", pixels);
        } else {
            pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
        }
    }

    static void copyPixels(NativeImage target, MediaFrame frame) {
        target.getPixelBytes().put(frame.rgba());
    }

    boolean available() {
        return texture != null;
    }

    int draw(GuiGraphicsExtractor g, int x, int y, int maxWidth, int maxHeight) {
        return draw(g, x, y, maxWidth, maxHeight, false);
    }

    void drawCentered(GuiGraphicsExtractor g, int x, int y, int maxWidth, int maxHeight) {
        draw(g, x, y, maxWidth, maxHeight, true);
    }

    private int draw(GuiGraphicsExtractor g, int x, int y, int maxWidth, int maxHeight, boolean centerVertically) {
        if (texture == null || maxWidth <= 0 || maxHeight <= 0) return 0;
        double scale = Math.min((double) maxWidth / pixels.getWidth(), (double) maxHeight / pixels.getHeight());
        int w = Math.max(1, (int) Math.round(pixels.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(pixels.getHeight() * scale));
        int left = x + (maxWidth - w) / 2;
        int top = centerVertically ? y + (maxHeight - h) / 2 : y;
        g.fill(x, y, x + maxWidth, y + (centerVertically ? maxHeight : h), -16447479);
        g.blit(texture.textureView(), texture.sampler(), left, top, left + w, top + h, 0, 1, 0, 1);
        return h;
    }

    @Override
    public void close() {
        if (texture != null) {
            texture.close();
            texture = null;
        }
        if (pixels != null) {
            pixels.close();
            pixels = null;
        }
    }
}
