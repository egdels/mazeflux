package de.mazeflux.core.screens;

import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.graphics.Color;

import de.mazeflux.core.MazeFluxGame;
import de.mazeflux.core.render.Art;
import de.mazeflux.core.render.Figures;
import de.mazeflux.core.render.Palette;
import de.mazeflux.core.save.HighscoreRepository;

/** The best ten runs as a ranked table; Flux sleeps while there are none. */
public final class HighscoreScreen extends TextMenuScreen {

    private final Color scratch = new Color();
    private List<HighscoreRepository.Entry> entries = Collections.emptyList();

    public HighscoreScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    public void show() {
        super.show();
        // Read once: the list does not change while the screen is open.
        entries = game.highscores().entries();
    }

    @Override
    protected String title() {
        return "Bestenliste";
    }

    @Override
    protected List<String> items() {
        return Collections.emptyList();
    }

    @Override
    protected float contentHeight(float width, float unit) {
        return entries.isEmpty() ? 220f * unit : (entries.size() + 1) * 34f * unit;
    }

    @Override
    protected void drawContent(float centerX, float top, float width, float height, float unit) {
        if (entries.isEmpty()) {
            float size = 80f * unit;
            float y = top - 90f * unit;
            figures.shadow(centerX, y, size, 1f);
            figures.player(centerX, y, size, 0f, 0f, Figures.Mood.SLEEP, 0f,
                    -0.03f + 0.03f * (float) Math.sin(time * 2f), 1f, 0f, time);
            for (int i = 0; i < 3; i++) {
                float phase = (time * 0.5f + i / 3f) % 1f;
                brush.text(font, "z", centerX + size * (0.45f + phase * 0.5f),
                        y + size * (0.4f + phase * 0.6f), (7f + 6f * phase) * unit,
                        Palette.TEXT_DIM, 1f - phase, 0);
            }
            brush.text(font, "Noch keine Einträge.", centerX, y - size * 0.95f, 10f * unit,
                    Palette.TEXT, 1f, 0);
            brush.text(font, "Spiel eine Runde!", centerX, y - size * 0.95f - 24f * unit,
                    9f * unit, Palette.TEXT_DIM, 1f, 0);
            return;
        }
        float rowHeight = 34f * unit;
        float tableWidth = Math.min(width - 40f * unit, 320f * unit);
        float left = centerX - tableWidth / 2f;
        float right = centerX + tableWidth / 2f;
        float textSize = 10f * unit;
        float y = top - rowHeight / 2f;
        brush.text(font, "Platz", left + 12f * unit, y, 7.5f * unit, Palette.TEXT_DIM, 1f, -1);
        brush.text(font, "Level", centerX + 20f * unit, y, 7.5f * unit, Palette.TEXT_DIM, 1f, 0);
        brush.text(font, "Punkte", right - 12f * unit, y, 7.5f * unit, Palette.TEXT_DIM, 1f, 1);
        for (int i = 0; i < entries.size(); i++) {
            y -= rowHeight;
            HighscoreRepository.Entry entry = entries.get(i);
            if (i % 2 == 0) {
                scratch.set(Palette.BACKGROUND).lerp(Palette.wall(1), 0.12f);
                brush.roundRect(centerX, y, tableWidth, rowHeight * 0.92f, 10f * unit, scratch,
                        1f);
            }
            Color color = i == 0 ? Palette.ACCENT : Palette.TEXT;
            if (i < 3) {
                scratch.set(i == 0 ? Palette.ACCENT : (i == 1 ? Palette.TEXT : Palette.enemy(
                        de.mazeflux.core.sim.EnemyType.PINCER)));
                brush.draw(Art.Sprite.DISC, left + 24f * unit, y, 22f * unit, scratch, 0.25f);
            }
            brush.text(font, (i + 1) + ".", left + 24f * unit, y, textSize, color, 1f, 0);
            brush.text(font, entry.level > 0 ? String.valueOf(entry.level) : "–",
                    centerX + 20f * unit, y, textSize, Palette.TEXT_DIM, 1f, 0);
            brush.text(font, String.valueOf(entry.score), right - 12f * unit, y, textSize, color,
                    1f, 1);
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
