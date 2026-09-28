//package dev.lookstar.client.hud.elements.hotbar;
//
//import net.minecraft.world.entity.player.Inventory;
//import net.minecraft.world.item.ItemStack;
//
//public class HotbarAnimator {
//    private static final float SELECTED_SPEED = 20.0f;
//    private static final float OFFHAND_SPEED = 14.0f;
//
//    private float animatedSelectedX;
//    private float lastHotbarX = Float.NaN;
//    private float lastHotbarY = Float.NaN;
//    private long lastAnimationMs;
//
//    private float offhandProgress;
//    private long lastOffhandAnimationMs;
//    private ItemStack lastOffhandStack = ItemStack.EMPTY;
//
//    public float selectedX(Inventory inventory, float x, float y, float slot, float gap) {
//        int selectedSlot = inventory.getSelectedSlot();
//        float targetX = x + selectedSlot * (slot + gap);
//        long now = System.currentTimeMillis();
//
//        boolean layoutChanged = Float.isNaN(lastHotbarX) || Math.abs(lastHotbarX - x) > 1.0f || Math.abs(lastHotbarY - y) > 1.0f;
//        if (layoutChanged || lastAnimationMs == 0L) {
//            animatedSelectedX = targetX;
//            lastAnimationMs = now;
//            lastHotbarX = x;
//            lastHotbarY = y;
//            return animatedSelectedX;
//        }
//
//        float delta = Math.min((now - lastAnimationMs) / 1000.0f, 0.05f);
//        lastAnimationMs = now;
//        lastHotbarX = x;
//        lastHotbarY = y;
//
//        float factor = 1.0f - (float) Math.exp(-SELECTED_SPEED * delta);
//        animatedSelectedX += (targetX - animatedSelectedX) * factor;
//        if (Math.abs(targetX - animatedSelectedX) < 0.05f) {
//            animatedSelectedX = targetX;
//        }
//        return animatedSelectedX;
//    }
//
//    public float offhandProgress(boolean visible) {
//        float target = visible ? 1.0f : 0.0f;
//        long now = System.currentTimeMillis();
//        if (lastOffhandAnimationMs == 0L) {
//            lastOffhandAnimationMs = now;
//        }
//
//        float delta = Math.min((now - lastOffhandAnimationMs) / 1000.0f, 0.05f);
//        lastOffhandAnimationMs = now;
//
//        float factor = 1.0f - (float) Math.exp(-OFFHAND_SPEED * delta);
//        offhandProgress += (target - offhandProgress) * factor;
//        if (Math.abs(target - offhandProgress) < 0.01f) {
//            offhandProgress = target;
//        }
//        return offhandProgress;
//    }
//
//    public void updateLastOffhandStack(ItemStack offhandStack) {
//        if (offhandStack.isEmpty()) return;
//        if (shouldRefreshCachedStack(lastOffhandStack, offhandStack)) {
//            lastOffhandStack = offhandStack.copy();
//        }
//    }
//
//    public void clearOffhandStackIfHidden(ItemStack current, float alpha) {
//        if (alpha <= 0.01f && current.isEmpty()) {
//            lastOffhandStack = ItemStack.EMPTY;
//        }
//    }
//
//    public ItemStack getLastOffhandStack() {
//        return lastOffhandStack;
//    }
//
//    private boolean shouldRefreshCachedStack(ItemStack cached, ItemStack current) {
//        return cached.isEmpty() || cached.getItem() != current.getItem() || cached.getCount() != current.getCount() || cached.getDamageValue() != current.getDamageValue() || cached.isBarVisible() != current.isBarVisible() || cached.getBarWidth() != current.getBarWidth() || cached.getBarColor() != current.getBarColor();
//    }
//}
