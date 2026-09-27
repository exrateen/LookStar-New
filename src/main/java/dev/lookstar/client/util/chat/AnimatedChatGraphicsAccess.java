package dev.lookstar.client.util.chat;

import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;

import java.util.function.Consumer;

/**
 * Обёртка над {@link ChatComponent.ChatGraphicsAccess}, которая позволяет двигать и делать прозрачными
 * отдельные строки чата, а также смещать весь блок чата целиком.
 * <p>
 * Смещение строки применяется через повторный {@code updatePose}, потому что ванильная реализация
 * кеширует матрицу в {@code parameters} один раз перед отрисовкой всех строк.
 * <p>
 * В режиме {@link #setTextOnly(boolean) «только текст»} подложка строки остаётся на месте и не
 * меняет прозрачность — двигается и проявляется только сам текст вместе с индикатором тега.
 */
public final class AnimatedChatGraphicsAccess implements ChatComponent.ChatGraphicsAccess {

    private final ChatComponent.ChatGraphicsAccess delegate;

    private float baseX;
    private float baseY;
    private float lineX;
    private float appliedX;
    private float lineAlphaScale = 1.0F;
    private boolean textOnly;

    public AnimatedChatGraphicsAccess(final ChatComponent.ChatGraphicsAccess delegate) {
        this.delegate = delegate;
    }

    public void setBaseOffset(final float x, final float y) {
        this.baseX = x;
        this.baseY = y;
    }

    public void setLineOffset(final float x) {
        this.lineX = x;
    }

    public void setLineAlphaScale(final float alphaScale) {
        this.lineAlphaScale = alphaScale;
    }

    /**
     * Если включено, смещение и прозрачность применяются только к тексту строки, а её подложка
     * рисуется как обычно.
     */
    public void setTextOnly(final boolean textOnly) {
        this.textOnly = textOnly;
    }

    public void resetLine() {
        this.lineX = 0.0F;
        this.lineAlphaScale = 1.0F;
    }

    @Override
    public void updatePose(final Consumer<Matrix3x2f> consumer) {
        // Ванильный render вызывает updatePose ровно один раз за кадр и задаёт базовую матрицу,
        // поэтому с этого момента смещение строки снова считается от нуля.
        this.appliedX = 0.0F;

        this.delegate.updatePose(matrix -> {
            consumer.accept(matrix);
            matrix.translate(this.baseX, this.baseY);
        });
    }

    @Override
    public void fill(final int x1, final int y1, final int x2, final int y2, final int color) {
        if (this.textOnly) {
            this.applyOffset(0.0F);
            this.delegate.fill(x1, y1, x2, y2, color);
            return;
        }

        this.applyOffset(this.lineX);
        this.delegate.fill(x1, y1, x2, y2, this.scaleAlpha(color));
    }

    @Override
    public boolean handleMessage(final int y, final float alpha, final FormattedCharSequence text) {
        this.applyOffset(this.lineX);
        return this.delegate.handleMessage(y, alpha * this.lineAlphaScale, text);
    }

    @Override
    public void handleTag(final int x1, final int y1, final int x2, final int y2, final float alpha, final GuiMessageTag tag) {
        this.applyOffset(this.lineX);
        this.delegate.handleTag(x1, y1, x2, y2, alpha * this.lineAlphaScale, tag);
    }

    @Override
    public void handleTagIcon(final int x, final int y, final boolean hovered, final GuiMessageTag tag, final GuiMessageTag.Icon icon) {
        this.applyOffset(this.lineX);
        this.delegate.handleTagIcon(x, y, hovered, tag, icon);
    }

    /**
     * Смещение задаётся дельтой относительно уже применённого: матрица {@code graphics.pose()}
     * общая для всех строк и не сбрасывается между ними и между проходами, поэтому простое
     * {@code translate(lineX)} накапливалось бы и уводило вместе с новой строкой все строки выше.
     */
    private void applyOffset(final float target) {
        float delta = target - this.appliedX;

        if (delta == 0.0F) return;

        this.appliedX = target;

        this.delegate.updatePose(matrix -> matrix.translate(delta, 0.0F));
    }

    private int scaleAlpha(final int color) {
        return this.lineAlphaScale >= 1.0F ? color : ARGB.multiplyAlpha(color, this.lineAlphaScale);
    }
}
