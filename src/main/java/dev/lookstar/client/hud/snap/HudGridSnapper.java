package dev.lookstar.client.hud.snap;

import dev.lookstar.client.util.draggable.Draggable;

import java.util.List;

/**
 * Прилипание перетаскиваемого элемента — порт applySnapping из visauls
 * (DragComponent): сначала выравнивание по краям/центрам остальных элементов
 * в радиусе SNAP, при отсутствии совпадений — округление к сетке GRID.
 */
public class HudGridSnapper {

    /** Результат прилипания: направляющие для отрисовки (null — снап к сетке). */
    public record SnapResult(Float guideX, Float guideY) {
        public static final SnapResult NONE = new SnapResult(null, null);
    }

    // размер ячейки сетки и радиус «прилипания» (в координатах HUD) — как в visauls
    public static final float GRID = 8.0F;
    public static final float SNAP = 5.0F;

    public SnapResult applySnapping(Draggable drag, List<Draggable> others) {
        float sx = drag.getTargetX();
        float sy = drag.getTargetY();
        float sw = drag.getWidth();
        float sh = drag.getHeight();

        // три опорные точки выделенного элемента по каждой оси: начало, центр, конец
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

        if (bestX != null) {
            drag.setTargetX(bestX);
        } else {
            drag.setTargetX(Math.round(sx / GRID) * GRID);
        }

        if (bestY != null) {
            drag.setTargetY(bestY);
        } else {
            drag.setTargetY(Math.round(sy / GRID) * GRID);
        }

        return new SnapResult(bestX != null ? guideX : null, bestY != null ? guideY : null);
    }
}
