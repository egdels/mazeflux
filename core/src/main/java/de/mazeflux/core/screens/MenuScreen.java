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
            "Spielen", "Level wählen", "Bestenliste", "Einstellungen", "Über das Spiel");

    private static final String LOGO = "MAZEFLUX";
    private static final Color LOGO_BOTTOM = Palette.PLAYER;
    private static final Color LOGO_TOP = Palette.ACCENT;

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
        return Math.min(width / 6.4f, 50f * unit);
    }

    @Override
    protected float contentHeight(float width, float unit) {
        return logoSize(width, unit) * 2.6f + castSize(width, unit) * 1.5f + 30f * unit;
    }

    @Override
    protected void drawContent(float centerX, float top, float width, float height, float unit) {
        float logo = logoSize(width, unit);
        float logoY = top - logo * 1.75f;
        drawLogo(centerX, logoY, logo, width);
        float cast = castSize(width, unit);
        drawCast(centerX, logoY - logo * 0.9f - cast * 0.9f, cast, width, unit);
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
        // Flux sits on the last letter and looks around.
        float sit = size * 1.05f;
        float fx = x + textWidth / 2f - size * 0.35f;
        float fy = y + size * 0.5f + sit * 0.42f;
        float look = (float) Math.sin(time * 0.9f);
        boolean blink = (time % 3.7f) < 0.12f;
        figures.player(fx, fy, sit, look > 0.3f ? 1f : (look < -0.3f ? -1f : 0f), 0f,
                blink ? Figures.Mood.BLINK : Figures.Mood.NORMAL, 0f, 0f, 1f, 0f, time);
    }

    /** The cast in a row with their names; a hop runs through the line. */
    private void drawCast(float centerX, float y, float size, float width, float unit) {
        float gap = Math.min(width / 5.4f, size * 1.55f);
        float left = centerX - gap * 2f;
        for (int i = 0; i < 5; i++) {
            float x = left + i * gap;
            float hop = (float) Math.max(0.0, Math.sin(time * 3f - i * 0.7f));
            hop = hop * hop * hop;
            float lift = hop * size * 0.35f;
            figures.shadow(x, y, size * (1f - hop * 0.3f), 1f - hop * 0.5f);
            String name;
            if (i == 0) {
                figures.player(x, y + lift, size, 0f, 0f,
                        hop > 0.5f ? Figures.Mood.HAPPY : Figures.Mood.NORMAL, 0f,
                        -0.06f * hop, 1f, 0f, time);
                name = Figures.PLAYER_NAME;
            } else {
                EnemyType type = EnemyType.forIndex(i - 1);
                figures.chaser(type, x, y + lift, size * 0.98f, -1f, 0f,
                        hop > 0.6f ? Figures.Look.CHARGING : Figures.Look.NORMAL, 0f, time, i);
                name = Figures.name(type);
            }
            brush.text(font, name, x, y - size * 0.85f, 7.5f * unit,
                    i == 0 ? Palette.PLAYER : Palette.TEXT_DIM, 1f, 0);
        }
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
                game.setScreen(new HighscoreScreen(game));
                break;
            case 3:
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
