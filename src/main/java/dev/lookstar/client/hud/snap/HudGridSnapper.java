package dev.lookstar.client.hud.snap;

import dev.lookstar.client.util.draggable.Draggable;

import java.util.List;
import java.util.Objects;

public class HudGridSnapper {

    public record SnapResult(Float guideX, Float guideY) {
        public static final SnapResult NONE = new SnapResult(null, null);
    }

    public static final float GRID = 8.0F;
    public static final float SNAP = 8.0F;

    public SnapResult applySnapping(Draggable drag, List<Draggable> others) {
        float sx = drag.getTargetX();
        float sy = drag.getTargetY();
        float sw = drag.getWidth();
        float sh = drag.getHeight();

        float[] sXs = {sx, sx + sw / 2F, sx + sw};
        float[] sYs = {sy, sy + sh / 2F, sy + sh};

        Float bestX = null;
        float bestXDist = SNAP;
        float guideX = 0;

        Float bestY = null;
        float bestYDist = SNAP;
        float guideY = 0;

        for (Draggable other : others) {
            float[] oXs = {other.getX(), other.getX() + other.getWidth() / 2F, other.getX() + other.getWidth()};
            float[] oYs = {other.getY(), other.getY() + other.getHeight() / 2F, other.getY() + other.getHeight()};

            for (float oe : oXs) {
                for (float se : sXs) {
                    float d = Math.abs(se - oe);
                    if (d < bestXDist) {
                        bestXDist = d;
                        bestX = sx + (oe - se);
                        guideX = oe;
                    }
                }
            }
            for (float oe : oYs) {
                for (float se : sYs) {
                    float d = Math.abs(se - oe);
                    if (d < bestYDist) {
                        bestYDist = d;
                        bestY = sy + (oe - se);
                        guideY = oe;
                    }
                }
            }
        }

        drag.setTargetX(Objects.requireNonNullElseGet(bestX, () -> Math.round(sx / GRID) * GRID));
        drag.setTargetY(Objects.requireNonNullElseGet(bestY, () -> Math.round(sy / GRID) * GRID));

        return new SnapResult(bestX != null ? guideX : null, bestY != null ? guideY : null);
    }
}
