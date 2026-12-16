package de.mazeflux.core.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import de.mazeflux.core.sim.GameSimulation;
import de.mazeflux.core.sim.GameState;

/**
 * The bar above the maze (score, level, lives, flow, best score and the
 * pause button) and the messages shown over the maze.
 */
public final class Hud {

    /** Layout of the screen in pixels, y up. */
    public static final class Layout {
        public final Rectangle bar = new Rectangle();
        public final Rectangle play = new Rectangle();
        public final Rectangle pauseButton = new Rectangle();
        public float unit;
    }

    private final Brush brush;
    private final Color scratch = new Color();

    public Hud(Brush brush) {
        this.brush = brush;
    }

    /**
     * Splits the screen into the bar and the play area. {@code density}
     * is the platform's density factor (1 on a desktop, ~2.6 on a phone).
     */
    public static Layout layout(float width, float height, float density, SafeInsets insets) {
        Layout layout = new Layout();
        float unit = Math.max(1f, density);
        // Never let the bar take more than 16 % of the height (landscape).
        float barHeight = Math.min(64f * unit, height * 0.16f);
        layout.unit = barHeight / 64f;
        float top = height - insets.top;
        float left = insets.left;
        float right = width - insets.right;
        layout.bar.set(left, top - barHeight, right - left, barHeight);
        float margin = 6f * layout.unit;
        layout.play.set(left + margin, insets.bottom + margin,
                right - left - 2f * margin, top - barHeight - insets.bottom - 2f * margin);
        float button = 44f * layout.unit;
        layout.pauseButton.set(right - button - 8f * layout.unit,
                top - barHeight / 2f - button / 2f, button, button);
        return layout;
    }

    public void render(GameSimulation sim, Layout layout, BitmapFont font, int best,
                       float time, boolean newBest, boolean acceptsContinue) {
        float u = layout.unit;
        Rectangle bar = layout.bar;
        float midY = bar.y + bar.height / 2f;
        float left = bar.x + 14f * u;

        // Score and lives on the left.
        brush.text(font, "PUNKTE", left, midY + 15f * u, 7f * u, Palette.TEXT_DIM, 1f, -1);
        brush.text(font, String.valueOf(sim.score()), left, midY - 3f * u, 15f * u,
                Palette.TEXT, 1f, -1);
        for (int i = 0; i < sim.lives() - 1 && i < GameSimulation.MAX_LIVES; i++) {
            float x = left + 7f * u + i * 16f * u;
            float y = midY - 21f * u;
            brush.draw(Art.Sprite.DISC, x, y, 13f * u, Palette.PLAYER_RIM, 1f);
            brush.draw(Art.Sprite.BALL, x, y, 11f * u, Palette.PLAYER, 1f);
        }

        // Level and flow in the middle.
        float centerX = bar.x + bar.width / 2f;
        brush.text(font, "LEVEL " + sim.difficulty().level(), centerX, midY + 15f * u, 7f * u,
                Palette.TEXT_DIM, 1f, 0);
        drawFlow(sim, centerX, midY - 6f * u, u, time);

        // Best score left of the pause button.
        float bestX = layout.pauseButton.x - 12f * u;
        brush.text(font, "REKORD", bestX, midY + 15f * u, 7f * u, Palette.TEXT_DIM, 1f, 1);
        brush.text(font, String.valueOf(Math.max(best, sim.score())), bestX, midY - 3f * u,
                11f * u, Palette.ACCENT, 1f, 1);

        drawPauseButton(layout.pauseButton, sim.state() == GameState.PAUSED);
        drawMessages(sim, layout, font, time, newBest, acceptsContinue);
    }

    private void drawFlow(GameSimulation sim, float centerX, float y, float u, float time) {
        int flow = sim.flowLevel();
        float segment = 18f * u;
        float gap = 4f * u;
        float total = GameSimulation.MAX_FLOW * segment + (GameSimulation.MAX_FLOW - 1) * gap;
        float x0 = centerX - total / 2f + segment / 2f;
        for (int i = 0; i < GameSimulation.MAX_FLOW; i++) {
            float x = x0 + i * (segment + gap);
            scratch.set(Palette.BACKGROUND).lerp(Palette.TEXT_DIM, 0.3f);
            brush.pill(x, y, segment, 6f * u, scratch, 1f);
            float fill = i < flow ? 1f : (i == flow ? sim.flowProgress() : 0f);
            if (fill > 0f) {
                scratch.set(Palette.PLAYER).lerp(Palette.ACCENT, i / 3f);
                float w = segment * fill;
                brush.pill(x - segment / 2f + Math.max(w, 6f * u) / 2f, y, Math.max(w, 6f * u),
                        6f * u, scratch, 1f);
                if (i < flow) {
                    brush.glow(Art.Sprite.GLOW, x, y, segment * 1.6f, scratch,
                            0.25f + 0.1f * (float) Math.sin(time * 8f + i));
                }
            }
        }
        if (flow > 0) {
            brush.text(fontOf(), "FLOW x" + (flow + 1), centerX, y - 12f * u, 7f * u,
                    Palette.ACCENT, 1f, 0);
        }
    }

    private BitmapFont fontOf() {
        return UiFont.shared();
    }

    private void drawPauseButton(Rectangle button, boolean paused) {
        float cx = button.x + button.width / 2f;
        float cy = button.y + button.height / 2f;
        brush.draw(Art.Sprite.DISC, cx, cy, button.width * 0.82f, Palette.TEXT_DIM, 0.18f);
        if (paused) {
            float s = button.width * 0.3f;
            brush.draw(Art.Sprite.DART, cx + s * 0.1f, cy, s, s, 0f, Palette.TEXT, 1f);
        } else {
            float h = button.height * 0.32f;
            float w = button.width * 0.09f;
            brush.draw(Art.Sprite.BROW, cx - w * 1.1f, cy, h, w * 1.3f, 90f, Palette.TEXT, 1f);
            brush.draw(Art.Sprite.BROW, cx + w * 1.1f, cy, h, w * 1.3f, 90f, Palette.TEXT, 1f);
        }
    }

    private void drawMessages(GameSimulation sim, Layout layout, BitmapFont font, float time,
                              boolean newBest, boolean acceptsContinue) {
        Rectangle play = layout.play;
        float cx = play.x + play.width / 2f;
        float cy = play.y + play.height / 2f;
        float big = Math.min(play.width / 10f, 26f * layout.unit);
        float small = big * 0.42f;
        switch (sim.state()) {
            case PAUSED:
                dim(layout, 0.6f);
                card(font, cx, cy, play.width,
                        new Line("PAUSE", big, Palette.TEXT),
                        new Line("Tippen zum Weiterspielen", small, Palette.TEXT),
                        new Line("Zurück-Taste: Hauptmenü", small, Palette.TEXT_DIM));
                break;
            case LEVEL_CLEAR: {
                float pulse = 1f + 0.04f * (float) Math.sin(time * 9f);
                card(font, cx, cy, play.width,
                        new Line("GESCHAFFT!", big * pulse, Palette.ACCENT));
                break;
            }
            case GAME_OVER: {
                dim(layout, 0.55f);
                scratch.set(Palette.ACCENT).lerp(Color.WHITE,
                        0.5f + 0.5f * (float) Math.sin(time * 8f));
                Line record = newBest ? new Line("Neuer Rekord!", small * 1.2f, scratch) : null;
                Line again = acceptsContinue
                        ? new Line("Tippen: nochmal spielen", small, Palette.TEXT) : null;
                Line menu = acceptsContinue
                        ? new Line("Zurück-Taste: Hauptmenü", small, Palette.TEXT_DIM) : null;
                card(font, cx, cy, play.width,
                        new Line("SPIEL VORBEI", big, Palette.TEXT),
                        new Line(String.valueOf(sim.score()), big * 0.9f, Palette.ACCENT),
                        record, again, menu);
                break;
            }
            default:
                break;
        }
    }

    /** One line of a message card. */
    private static final class Line {
        final String text;
        final float size;
        final Color color;

        Line(String text, float size, Color color) {
            this.text = text;
            this.size = size;
            this.color = new Color(color);
        }
    }

    /** Draws lines (null entries are skipped) centered on a dark card. */
    private void card(BitmapFont font, float cx, float cy, float maxWidth, Line... lines) {
        java.util.List<Line> shown = new java.util.ArrayList<>();
        for (Line line : lines) {
            if (line != null) {
                shown.add(line);
            }
        }
        float height = 0f;
        float width = 0f;
        for (int i = 0; i < shown.size(); i++) {
            Line line = shown.get(i);
            height += i == 0 ? line.size : gap(shown.get(i - 1), line);
            width = Math.max(width, brush.measure(font, line.text, line.size));
        }
        float padding = shown.get(0).size * 1.1f;
        float cardWidth = Math.min(maxWidth, width + 3f * padding);
        float cardHeight = height + 2.2f * padding;
        scratch.set(Palette.BACKGROUND).lerp(Palette.wall(1), 0.35f);
        brush.roundRect(cx, cy, cardWidth, cardHeight, padding * 0.8f, scratch, 1f);
        scratch.set(Palette.BACKGROUND).lerp(Palette.wall(1), 0.08f);
        float edge = Math.max(2f, padding * 0.06f);
        brush.roundRect(cx, cy, cardWidth - 2f * edge, cardHeight - 2f * edge,
                padding * 0.8f - edge, scratch, 1f);
        float y = cy + height / 2f - shown.get(0).size / 2f;
        for (int i = 0; i < shown.size(); i++) {
            Line line = shown.get(i);
            if (i > 0) {
                y -= gap(shown.get(i - 1), line);
            }
            brush.text(font, line.text, cx, y, line.size, line.color, 1f, 0);
        }
    }

    /** @return distance between the centers of two lines */
    private static float gap(Line above, Line below) {
        return (above.size + below.size) * 1.1f;
    }

    private void dim(Layout layout, float alpha) {
        Rectangle play = layout.play;
        brush.draw(Art.Sprite.SQUARE, play.x + play.width / 2f, play.y + play.height / 2f,
                play.width + 40f, play.height + 40f, 0f, Palette.BACKGROUND, alpha);
    }
}
