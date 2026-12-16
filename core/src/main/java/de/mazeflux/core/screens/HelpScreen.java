package de.mazeflux.core.screens;

import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.graphics.Color;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.render.Art;
import de.mazeflux.core.render.Figures;
import de.mazeflux.core.render.Palette;
import de.mazeflux.core.sim.EnemyType;

/** How to play: one row per rule, each with a small picture. */
public final class HelpScreen extends TextMenuScreen {

    /** The rules: two short lines each. */
    private static final String[][] ROWS = {
        {"Wische, um Flux zu lenken.", "Kurven nimmt Flux von selbst."},
        {"Sammle alle Punkte im Labyrinth,", "ohne gefangen zu werden."},
        {"Klotz jagt dich, Pfeil schneidet ab,", "Zwick kreist ein, Funkel stürmt los."},
        {"Leuchtkugeln machen die Jäger", "kurz fressbar: dunkel mit hellem Rand."},
        {"Iss ohne Pause: Der Flow steigt,", "die Perlen zeigen die Zeit bis zum Abbruch."},
        {"Ein Edelstein bringt Bonuspunkte,", "der Ring zeigt, wie lange noch."},
        {"Im Endspurt zeigt ein Pfeil", "den Weg zum nächsten Punkt."},
        {"Tunnel am Rand führen", "auf die andere Seite."},
        {"Alle 20 000 Punkte gibt es", "ein Extraleben."},
    };

    private final Color scratch = new Color();

    public HelpScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    protected String title() {
        return "Spielanleitung";
    }

    @Override
    protected List<String> items() {
        return Collections.emptyList();
    }

    private static float rowHeight(float unit) {
        return 56f * unit;
    }

    @Override
    protected float contentHeight(float width, float unit) {
        return ROWS.length * rowHeight(unit);
    }

    @Override
    protected void drawContent(float centerX, float top, float width, float height, float unit) {
        float row = height / ROWS.length;
        float text = Math.min(9.5f * unit, row * 0.19f);
        float icon = Math.min(34f * unit, row * 0.66f);
        float left = Math.max(centerX - 170f * unit, 14f * unit);
        float textX = left + icon * 1.5f;
        for (int i = 0; i < ROWS.length; i++) {
            float y = top - row * (i + 0.5f);
            drawIcon(i, left + icon * 0.6f, y, icon);
            brush.text(font, ROWS[i][0], textX, y + text * 1.05f, text, Palette.TEXT, 1f, -1);
            brush.text(font, ROWS[i][1], textX, y - text * 1.05f, text, Palette.TEXT_DIM, 1f, -1);
        }
    }

    private void drawIcon(int row, float x, float y, float size) {
        switch (row) {
            case 0:
                figures.player(x, y, size, 1f, 0f, Figures.Mood.NORMAL, 0f, 0f, 1f, 0f, time);
                break;
            case 1:
                for (int i = -1; i <= 1; i++) {
                    float d = size * 0.2f;
                    brush.draw(Art.Sprite.SQUARE, x + i * size * 0.38f, y, d, d, 45f, Palette.DOT,
                            1f);
                }
                break;
            case 2:
                for (int i = 0; i < 4; i++) {
                    EnemyType type = EnemyType.forIndex(i);
                    figures.chaser(type, x + (i % 2 - 0.5f) * size * 0.62f,
                            y + (0.5f - i / 2) * size * 0.62f, size * 0.56f, 0f, 0f,
                            Figures.Look.NORMAL, 0f, time, i);
                }
                break;
            case 3: {
                Color orb = Palette.orb(1);
                brush.glow(Art.Sprite.GLOW, x - size * 0.32f, y, size, orb, 0.5f);
                brush.draw(Art.Sprite.BALL, x - size * 0.32f, y, size * 0.36f, orb, 1f);
                figures.scaredColor(orb);
                figures.chaser(EnemyType.BRUTE, x + size * 0.3f, y, size * 0.62f, 0f, 0f,
                        Figures.Look.SCARED, 0f, time, 0);
                break;
            }
            case 4: {
                int beads = 12;
                int lit = 12 - (int) ((time * 4f) % 12f);
                scratch.set(Palette.PLAYER).lerp(Palette.ACCENT, 0.5f);
                for (int i = 0; i < lit; i++) {
                    double a = Math.PI / 2 - (beads - 1 - i) * 2 * Math.PI / beads;
                    brush.draw(Art.Sprite.DISC, x + (float) Math.cos(a) * size * 0.45f,
                            y + (float) Math.sin(a) * size * 0.45f, size * 0.1f, scratch, 1f);
                }
                figures.player(x, y, size * 0.55f, 0f, 0f, Figures.Mood.NORMAL, 0f, 0f, 1f, 0f,
                        time);
                break;
            }
            case 5:
                brush.glow(Art.Sprite.GLOW, x, y, size * 1.4f, Palette.ACCENT, 0.4f);
                brush.glow(Art.Sprite.RING, x, y, size * 1.1f, Palette.ACCENT, 0.6f);
                brush.draw(Art.Sprite.GEM, x, y, size * 0.7f, Palette.ACCENT, 1f);
                break;
            case 6: {
                float arm = size * 0.42f;
                float thick = size * 0.14f;
                for (int side = -1; side <= 1; side += 2) {
                    brush.draw(Art.Sprite.BROW, x + arm * 0.12f, y + side * arm * 0.25f, arm, thick,
                            side * -45f, Palette.ACCENT, 1f);
                }
                break;
            }
            case 7:
                brush.glow(Art.Sprite.RING, x - size * 0.3f, y, size * 0.5f, size * 0.9f, 0f,
                        Palette.wall(2), 0.9f);
                brush.glow(Art.Sprite.RING, x + size * 0.3f, y, size * 0.5f, size * 0.9f, 0f,
                        Palette.wall(2), 0.9f);
                break;
            default:
                figures.player(x, y, size * 0.8f, 0f, 0f, Figures.Mood.HAPPY, 0f, 0f, 1f, 0f,
                        time);
                brush.text(font, "+1", x + size * 0.45f, y + size * 0.4f, size * 0.22f,
                        Palette.ACCENT, 1f, 0);
                break;
        }
    }

    @Override
    protected void onItem(int index) {
    }

    @Override
    protected void onBack() {
        game.showMenu();
    }
}
