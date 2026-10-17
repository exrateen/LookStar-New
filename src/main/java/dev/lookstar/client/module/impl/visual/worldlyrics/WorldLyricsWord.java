package dev.lookstar.client.module.impl.visual.worldlyrics;

import net.minecraft.world.phys.Vec3;

/**
 * Слово песни, которое появилось в воздухе перед игроком.
 * <p>
 * Позиция запоминается один раз в момент спавна и больше не меняется —
 * слово «висит» в мире как блок и не ездит за камерой.
 *
 * @param text            текст слова
 * @param pos             мировая позиция центра слова
 * @param spawnYaw        угол, в который слово было развёрнуто при спавне
 * @param width           ширина слова в тех же единицах, что и размер шрифта
 * @param color           цвет слова из градиента строки
 * @param appearProgress  доля строки, на которой слово начинает проявляться
 */
public record WorldLyricsWord(String text, Vec3 pos, float spawnYaw, float width, int color, float appearProgress) {
}