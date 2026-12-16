package de.mazeflux.core.screens;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;
import de.mazeflux.core.render.Art;
import de.mazeflux.core.render.MazePainter;
import de.mazeflux.core.render.Palette;

/**
 * Level selection as a grid of tiles, each with a small picture of its
 * maze. Locked levels are dimmed and show a padlock; cleared ones a tick.
 */
public final class LevelSelectScreen extends TextMenuScreen {

    private static final int THUMB_TILE = 6;

    private final List<Texture> thumbs = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private final Color scratch = new Color();

    public LevelSelectScreen(MazeFluxGame game) {
        super(game);
        for (int level = 1; level <= MazeFluxGame.LEVEL_COUNT; level++) {
            labels.add("Level " + level);
        }
    }

    @Override
    public void show() {
        super.show();
        for (int level = 1; level <= MazeFluxGame.LEVEL_COUNT; level++) {
            String text = Gdx.files.internal(MazeFluxGame.levelPath(level)).readString("UTF-8");
            Level parsed = new LevelParser().parse(text);
            thumbs.add(MazePainter.paint(parsed.tileMap(), THUMB_TILE, Palette.wall(level)));
        }
    }

    @Override
    protected String title() {
        return "Level wählen";
    }

    @Override
    protected List<String> bodyLines() {
        return Collections.singletonList(
                "Freigeschaltet: Level 1 bis " + game.progress().unlockedLevel());
    }

    @Override
    protected List<String> items() {
        return labels;
    }

    @Override
    protected boolean isEnabled(int index) {
        return index < game.progress().unlockedLevel();
    }

    @Override
    protected int gridColumns(float width, float unit) {
        return width > Gdx.graphics.getHeight() ? 5 : 3;
    }

    @Override
    protected void drawTile(int index, float cx, float cy, float width, float height,
                            float unit) {
        if (index >= thumbs.size()) {
            return;
        }
        Texture thumb = thumbs.get(index);
        float scale = Math.min(width * 0.8f / thumb.getWidth(), height * 0.86f / thumb.getHeight());
        float w = thumb.getWidth() * scale;
        float h = thumb.getHeight() * scale;
        boolean open = isEnabled(index);
        brush.region(new com.badlogic.gdx.graphics.g2d.TextureRegion(thumb), cx - w / 2f,
                cy - h / 2f, w, h, Color.WHITE, open ? 1f : 0.35f);
        if (!open) {
            brush.draw(Art.Sprite.LOCK, cx, cy, width * 0.42f, Palette.TEXT_DIM, 1f);
        } else if (index + 1 < game.progress().unlockedLevel()) {
            // Cleared: a tick in the corner.
            float tx = cx + width * 0.36f;
            float ty = cy + height * 0.4f;
            float s = 11f * unit;
            scratch.set(Palette.PLAYER);
            brush.draw(Art.Sprite.DISC, tx, ty, s * 2.4f, Palette.BACKGROUND, 0.9f);
            brush.draw(Art.Sprite.BROW, tx - s * 0.35f, ty - s * 0.1f, s * 0.9f, s * 0.42f, -45f,
                    scratch, 1f);
            brush.draw(Art.Sprite.BROW, tx + s * 0.25f, ty + s * 0.15f, s * 1.5f, s * 0.42f, 50f,
                    scratch, 1f);
        }
    }

    @Override
    protected void onItem(int index) {
        game.startGame(index + 1);
    }

    @Override
    protected void onBack() {
        game.showMenu();
    }

    @Override
    public void dispose() {
        for (Texture thumb : thumbs) {
            thumb.dispose();
        }
        thumbs.clear();
        super.dispose();
    }
}
