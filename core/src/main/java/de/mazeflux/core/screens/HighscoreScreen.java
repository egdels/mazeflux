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

    private static final Color[] MEDALS = {Palette.ACCENT, new Color(0xD8DCF0FF),
        new Color(0xE0955AFF)};
    private static final String[] RANKS = {"1", "2", "3", "4.", "5.", "6.", "7.", "8.", "9.", "10."};

    private final Color scratch = new Color();
    private String[] scores = new String[0];
    private String[] levels = new String[0];
    private List<HighscoreRepository.Entry> entries = Collections.emptyList();

    public HighscoreScreen(MazeFluxGame game) {
        super(game);
    }

    @Override
    public void show() {
        super.show();
        // Read once: the list does not change while the screen is open.
        entries = game.highscores().entries();
        scores = new String[entries.size()];
        levels = new String[entries.size()];
        for (int i = 0; i < entries.size(); i++) {
            scores[i] = String.valueOf(entries.get(i).score);
            levels[i] = entries.get(i).level > 0 ? String.valueOf(entries.get(i).level) : "–";
        }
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
        if (entries.isEmpty()) {
            return 220f * unit;
        }
        return (entries.size() + 1) * 34f * unit
                + (entries.size() < HighscoreRepository.MAX_ENTRIES ? 120f * unit : 0f);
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
            float medalX = left + 24f * unit;
            if (i < 3) {
                // Gold, silver and bronze medals with the rank inside.
                Color medal = MEDALS[i];
                brush.glow(Art.Sprite.GLOW, medalX, y, 40f * unit, medal, 0.3f);
                brush.draw(Art.Sprite.DISC, medalX, y, 26f * unit / Art.shapeFraction(), medal, 1f);
                brush.text(font, RANKS[i], medalX, y, textSize * 0.95f, Palette.PUPIL, 1f, 0);
            } else {
                brush.text(font, RANKS[i], medalX, y, textSize, Palette.TEXT_DIM, 1f, 0);
            }
            brush.text(font, levels[i], centerX + 20f * unit, y, textSize, Palette.TEXT, 0.75f, 0);
            brush.boldText(font, scores[i], right - 12f * unit
                    - brush.measure(font, scores[i], textSize) / 2f, y, textSize,
                    i == 0 ? Palette.ACCENT : Palette.TEXT, 1f);
        }
        if (entries.size() < HighscoreRepository.MAX_ENTRIES) {
            float size = 44f * unit;
            float fy = y - rowHeight - size * 0.6f;
            figures.shadow(centerX, fy, size, 1f);
            figures.player(centerX, fy, size, 0f, 0f, Figures.Mood.NORMAL, 0f, 0f, 1f, 0f, time);
            brush.text(font, "Spiel weiter, um mehr Plätze zu füllen.", centerX,
                    fy - size * 0.9f, 8.5f * unit, Palette.TEXT_DIM, 1f, 0);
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
