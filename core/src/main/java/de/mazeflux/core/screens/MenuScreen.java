package de.mazeflux.core.screens;

import java.util.Arrays;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.render.Art;
import de.mazeflux.core.render.Figures;
import de.mazeflux.core.render.Palette;
import de.mazeflux.core.sim.EnemyType;

/**
 * The start screen: the logo with the cast lined up below it, then the
 * main actions. Back leaves the application.
 */
public final class MenuScreen extends TextMenuScreen {

    static final List<String> ITEMS = Arrays.asList(
            "Spielen", "Level wählen", "Spielanleitung", "Bestenliste", "Einstellungen",
            "Über das Spiel");

    private static final String LOGO = "MAZEFLUX";
    private static final Color LOGO_BOTTOM = Palette.PLAYER;
    private static final Color LOGO_TOP = Palette.ACCENT;

    private String record;

    private final Color scratch = new Color();

    public MenuScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    protected String title() {
        return "";
    }

    @Override
    protected boolean isRoot() {
        return true;
    }

    @Override
    protected int primaryItem() {
        return 0;
    }

    @Override
    protected List<String> items() {
        return ITEMS;
    }

    private float logoSize(float width, float unit) {
        float perPixel = brush.measure(font, LOGO, 100f) / 100f;
        return Math.min(38f * unit, width * 0.78f / perPixel);
    }

    private float castSize(float width, float unit) {
        return Math.min(width / 6.2f, 64f * unit);
    }

    @Override
    protected float contentHeight(float width, float unit) {
        return logoSize(width, unit) * 2.6f + castSize(width, unit) * 2.2f + 30f * unit;
    }

    @Override
    protected void drawContent(float centerX, float top, float width, float height, float unit) {
        float logo = logoSize(width, unit);
        float logoY = top - logo * 1.75f;
        drawLogo(centerX, logoY, logo, width);
        float cast = castSize(width, unit);
        drawCast(centerX, logoY - logo * 0.9f - cast * 1.0f, cast, width, unit);
    }

    /** The name in bold letters running from mint at the bottom to gold at the top. */
    private void drawLogo(float x, float y, float size, float width) {
        float textWidth = brush.measure(font, LOGO, size);
        brush.glow(Art.Sprite.GLOW, x, y, textWidth * 1.5f, size * 5f, 0f, Palette.PLAYER, 0.25f);
        int bands = 8;
        float bottom = y - size * 0.6f;
        float bandHeight = size * 1.2f / bands;
        for (int i = 0; i < bands; i++) {
            batch.flush();
            Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
            int y0 = Math.round(bottom + i * bandHeight);
            int y1 = i == bands - 1 ? Math.round(y + size * 2f)
                    : Math.round(bottom + (i + 1) * bandHeight);
            int from = i == 0 ? Math.round(y - size * 2f) : y0;
            HdpiUtils.glScissor(0, from, Math.round(width), y1 - from);
            scratch.set(LOGO_BOTTOM).lerp(LOGO_TOP, i / (float) (bands - 1));
            brush.boldText(font, LOGO, x, y, size, scratch, 1f);
            batch.flush();
            Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
        }
    }

    /**
     * Flux in the middle, the four chasers circling around it on a tilted
     * orbit; the ones behind are drawn first and smaller.
     */
    private void drawCast(float centerX, float y, float size, float width, float unit) {
        float rx = Math.min(width * 0.36f, size * 2.6f);
        float ry = size * 0.45f;
        // Behind Flux first, then Flux, then the ones in front.
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < 4; i++) {
                double a = time * 0.9f + i * Math.PI / 2;
                float sin = (float) Math.sin(a);
                boolean behind = sin > 0f;
                if (behind != (pass == 0)) {
                    continue;
                }
                float x = centerX + (float) Math.cos(a) * rx;
                float cy = y + sin * ry;
                float depth = 0.85f - 0.15f * sin;
                float dx = (float) -Math.sin(a);
                figures.shadow(x, cy - size * 0.05f, size * depth * 0.8f, 0.8f);
                figures.chaser(EnemyType.forIndex(i), x, cy, size * 0.8f * depth,
                        dx > 0f ? 1f : -1f, 0f, Figures.Look.NORMAL, 0f, time, i);
            }
            if (pass == 0) {
                float hop = (float) Math.abs(Math.sin(time * 2.2f)) * size * 0.12f;
                figures.shadow(centerX, y - size * 0.1f, size * 1.2f, 1f);
                float look = (float) Math.cos(time * 0.9f);
                figures.player(centerX, y + hop, size * 1.3f, look > 0.4f ? 1f
                        : (look < -0.4f ? -1f : 0f), 0f,
                        (time % 3.3f) < 0.12f ? Figures.Mood.BLINK : Figures.Mood.HAPPY, 0f, 0f,
                        1f, 0f, time);
            }
        }
        if (record != null) {
            brush.text(font, record, centerX, y - size * 1.25f, 9f * unit, Palette.ACCENT, 1f, 0);
        }
    }

    @Override
    public void show() {
        super.show();
        java.util.List<Integer> scores = game.highscores().highscores();
        record = scores.isEmpty() ? null : "Rekord: " + scores.get(0);
    }

    @Override
    protected void onItem(int index) {
        switch (index) {
            case 0:
                game.startGame(1);
                break;
            case 1:
                game.setScreen(new LevelSelectScreen(game));
                break;
            case 2:
                game.setScreen(new HelpScreen(game));
                break;
            case 3:
                game.setScreen(new HighscoreScreen(game));
                break;
            case 4:
                game.setScreen(new SettingsScreen(game));
                break;
            default:
                game.setScreen(new AboutScreen(game));
                break;
        }
    }

    @Override
    protected void onBack() {
        // Back on the start screen leaves the application (Android
        // back button behaviour); desktop windows close via the OS.
        Gdx.app.exit();
    }
}
