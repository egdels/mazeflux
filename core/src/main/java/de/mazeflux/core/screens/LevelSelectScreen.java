package de.mazeflux.core.screens;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.level.Level;
import de.mazeflux.core.level.LevelParser;
import de.mazeflux.core.render.Art;
import de.mazeflux.core.render.MazePainter;
import de.mazeflux.core.render.Palette;
import de.mazeflux.core.save.ProgressRepository;

/**
 * Level selection as a grid of tiles, each with a small picture of its
 * maze. Locked levels are dimmed and show a padlock; cleared ones a tick
 * and the best points scored in them.
 */
public final class LevelSelectScreen extends TextMenuScreen {

    private static final int THUMB_TILE = 8;

    private final List<Texture> thumbs = new ArrayList<>();
    private final List<TextureRegion> regions = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private final Color scratch = new Color();
    /** Progress is read once on show, not every frame. */
    private int unlocked = 1;
    private final boolean[] cleared = new boolean[MazeFluxGame.LEVEL_COUNT];
    private final String[] best = new String[MazeFluxGame.LEVEL_COUNT];
    private List<String> body = Collections.emptyList();

    public LevelSelectScreen(MazeFluxGame game) {
        super(game);
        for (int level = 1; level <= MazeFluxGame.LEVEL_COUNT; level++) {
            labels.add("Level " + level);
        }
    }

    @Override
    public void show() {
        super.show();
        ProgressRepository progress = game.progress();
        unlocked = progress.unlockedLevel();
        for (int level = 1; level <= MazeFluxGame.LEVEL_COUNT; level++) {
            cleared[level - 1] = progress.isCleared(level);
            int points = progress.bestPoints(level);
            best[level - 1] = points > 0 ? String.valueOf(points) : null;
            String text = Gdx.files.internal(MazeFluxGame.levelPath(level)).readString("UTF-8");
            Level parsed = new LevelParser().parse(text);
            Texture thumb = MazePainter.paint(parsed.tileMap(), THUMB_TILE, Palette.wall(level));
            thumbs.add(thumb);
            regions.add(new TextureRegion(thumb));
        }
        body = Collections.singletonList(unlocked + " von " + MazeFluxGame.LEVEL_COUNT
                + " Levels freigeschaltet");
    }

    @Override
    protected String title() {
        return "Level wählen";
    }

    @Override
    protected List<String> bodyLines() {
        return body;
    }

    @Override
    protected List<String> items() {
        return labels;
    }

    @Override
    protected boolean isEnabled(int index) {
        return index < unlocked;
    }

    @Override
    protected int gridColumns(float width, float unit) {
        // Two rows of five in landscape, five rows of two in portrait.
        return width > Gdx.graphics.getHeight() ? 5 : 2;
    }

    @Override
    protected void drawTile(int index, float cx, float cy, float width, float height,
                            float unit) {
        if (index >= regions.size()) {
            return;
        }
        TextureRegion thumb = regions.get(index);
        boolean open = isEnabled(index);
        // Leave room at the bottom for the best points.
        float areaH = height * 0.9f;
        float areaY = cy + height * 0.04f;
        float scale = Math.min(width * 0.86f / thumb.getRegionWidth(),
                areaH / thumb.getRegionHeight());
        float w = thumb.getRegionWidth() * scale;
        float h = thumb.getRegionHeight() * scale;
        brush.region(thumb, cx - w / 2f, areaY - h / 2f, w, h, Color.WHITE, open ? 1f : 0.3f);
        if (!open) {
            brush.draw(Art.Sprite.LOCK, cx, areaY, width * 0.42f, Palette.TEXT_DIM, 1f);
            return;
        }
        if (cleared[index]) {
            // A tick in the corner.
            float tx = cx + width * 0.36f;
            float ty = cy + height * 0.42f;
            float s = 11f * unit;
            scratch.set(Palette.PLAYER);
            brush.draw(Art.Sprite.DISC, tx, ty, s * 2.4f, Palette.BACKGROUND, 0.9f);
            brush.draw(Art.Sprite.BROW, tx - s * 0.35f, ty - s * 0.1f, s * 0.9f, s * 0.42f, -45f,
                    scratch, 1f);
            brush.draw(Art.Sprite.BROW, tx + s * 0.25f, ty + s * 0.15f, s * 1.5f, s * 0.42f, 50f,
                    scratch, 1f);
        }
        if (best[index] != null) {
            float by = areaY - h / 2f + 9f * unit;
            float bw = brush.measure(font, best[index], 8f * unit) + 14f * unit;
            brush.pill(cx, by, bw, 16f * unit, Palette.BACKGROUND, 0.85f);
            brush.text(font, best[index], cx, by, 8f * unit, Palette.ACCENT, 1f, 0);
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
        regions.clear();
        super.dispose();
    }
}
