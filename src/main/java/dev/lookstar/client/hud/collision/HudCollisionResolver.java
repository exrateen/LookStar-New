package dev.lookstar.client.hud.collision;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.util.draggable.Draggable;

public class HudCollisionResolver {
    private static final float HUD_COLLISION_GAP = 2.0F;
    private static final float HUD_COLLISION_EPSILON = 0.01F;
    private static final int HUD_COLLISION_PASSES = 8;

    public void resolve(HudElement self, float previousX, float previousY, float boundsWidth, float boundsHeight) {
        Draggable drag = self.getDrag();
        float x = drag.getX();
        float y = drag.getY();
        for (int pass = 0; pass < HUD_COLLISION_PASSES; pass++) {
            HudElement blocker = findBlockingHud(self, x, y);
            if (blocker == null) {
                break;
            }
            float left = blocker.getDrag().getX() - HUD_COLLISION_GAP;
            float top = blocker.getDrag().getY() - HUD_COLLISION_GAP;
            float right = blocker.getDrag().getX() + blocker.getDrag().getWidth() + HUD_COLLISION_GAP;
            float bottom = blocker.getDrag().getY() + blocker.getDrag().getHeight() + HUD_COLLISION_GAP;
            int preferredSide = preferredCollisionSide(previousX, previousY, left, top, right, bottom, drag);
            float bestX = x;
            float bestY = y;
            float bestScore = Float.MAX_VALUE;
            for (int side = 0; side < 4; side++) {
                float candidateX = x;
                float candidateY = y;
                if (side == 0) {
                    candidateX = left - drag.getWidth();
                } else if (side == 1) {
                    candidateX = right;
                } else if (side == 2) {
                    candidateY = top - drag.getHeight();
                } else {
                    candidateY = bottom;
                }
                candidateX = clamp(candidateX, Math.max(0.0F, boundsWidth - drag.getWidth()));
                candidateY = clamp(candidateY, Math.max(0.0F, boundsHeight - drag.getHeight()));
                float overlapPenalty = totalHudOverlapArea(self, candidateX, candidateY) * 1000000.0F;
                float dx = candidateX - x;
                float dy = candidateY - y;
                float distancePenalty = dx * dx + dy * dy;
                float sidePenalty = preferredSide >= 0 && preferredSide != side ? 1000000.0F : 0.0F;
                float score = overlapPenalty + sidePenalty + distancePenalty;
                if (score < bestScore) {
                    bestScore = score;
                    bestX = candidateX;
                    bestY = candidateY;
                }
            }
            if (Math.abs(bestX - x) <= HUD_COLLISION_EPSILON && Math.abs(bestY - y) <= HUD_COLLISION_EPSILON) {
                break;
            }
            x = bestX;
            y = bestY;
        }
        drag.setPosition(x, y);
    }

    public boolean isPositionFree(HudElement self, float x, float y) {
        return totalHudOverlapArea(self, x, y) <= 0.0F;
    }

    private HudElement findBlockingHud(HudElement self, float x, float y) {
        HudElement best = null;
        float bestArea = 0.0F;
        for (ClientModule module : LookStarClient.getInstance().getModuleRegistry().getModules()) {
            if (!(module instanceof HudElement hud) || !isCollisionBlocker(self, hud)) {
                continue;
            }
            float area = hudOverlapArea(hud, x, y, self.getDrag());
            if (area > bestArea) {
                bestArea = area;
                best = hud;
            }
        }
        return best;
    }

    private boolean isCollisionBlocker(HudElement self, HudElement hud) {
        return hud != self && hud.isState() && hud.getDrag().getWidth() > 1.0F && hud.getDrag().getHeight() > 1.0F;
    }

    private float totalHudOverlapArea(HudElement self, float x, float y) {
        float area = 0.0F;
        for (ClientModule module : LookStarClient.getInstance().getModuleRegistry().getModules()) {
            if (module instanceof HudElement hud && isCollisionBlocker(self, hud)) {
                area += hudOverlapArea(hud, x, y, self.getDrag());
            }
        }
        return area;
    }

    private float hudOverlapArea(HudElement hud, float x, float y, Draggable drag) {
        float left = hud.getDrag().getX() - HUD_COLLISION_GAP;
        float top = hud.getDrag().getY() - HUD_COLLISION_GAP;
        float right = hud.getDrag().getX() + hud.getDrag().getWidth() + HUD_COLLISION_GAP;
        float bottom = hud.getDrag().getY() + hud.getDrag().getHeight() + HUD_COLLISION_GAP;
        float overlapW = Math.min(x + drag.getWidth(), right) - Math.max(x, left);
        float overlapH = Math.min(y + drag.getHeight(), bottom) - Math.max(y, top);
        if (overlapW <= 0.0F || overlapH <= 0.0F) {
            return 0.0F;
        }
        return overlapW * overlapH;
    }

    private int preferredCollisionSide(float previousX, float previousY, float left, float top, float right, float bottom, Draggable drag) {
        if (previousX + drag.getWidth() <= left) {
            return 0;
        }
        if (previousX >= right) {
            return 1;
        }
        if (previousY + drag.getHeight() <= top) {
            return 2;
        }
        if (previousY >= bottom) {
            return 3;
        }
        return -1;
    }

    private float clamp(float value, float max) {
        return Math.clamp(value, 0.0F, max);
    }
}