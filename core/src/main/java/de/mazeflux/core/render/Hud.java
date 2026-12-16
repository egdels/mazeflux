package de.mazeflux.core.render;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import de.mazeflux.core.sim.GameSimulation;

/**
 * Everything drawn over the game: the bar above the maze (score, level,
 * best score and the pause button), lives and the flow meter (below the
 * maze when there is room, else in the bar), and the message cards with
 * their buttons.
 */
public final class Hud {

    /** What a card button does. */
    public enum Action { RESUME, MENU, RETRY, NEW_GAME }

    /** A tappable button on a card. */
    public static final class Button {
        public final Rectangle box = new Rectangle();
        public Action action;
        public String label;
        public boolean primary;
    }

    /** A message card: a title, text lines and buttons. */
    public static final class Card {
        String title;
        Color titleColor = Palette.TEXT;
        final List<String> lines = new ArrayList<>();
        final List<Color> lineColors = new ArrayList<>();
        final List<Button> buttons = new ArrayList<>();
        /** 0 = centered on the play area, 1 = in its upper third. */
        boolean high;

        public Card title(String text, Color color) {
            title = text;
            titleColor = color;
            return this;
        }

        public Card line(String text, Color color) {
            lines.add(text);
            lineColors.add(color);
            return this;
        }

        public Card button(String label, Action action, boolean primary) {
            Button button = new Button();
            button.label = label;
            button.action = action;
            button.primary = primary;
            buttons.add(button);
            return this;
        }

        public Card high() {
            high = true;
            return this;
        }

        public List<Button> buttons() {
            return buttons;
        }
    }

    /** Layout of the screen in pixels, y up. */
    public static final class Layout {
        public final Rectangle bar = new Rectangle();
        public final Rectangle play = new Rectangle();
        public final Rectangle pauseButton = new Rectangle();
        /** Room below the maze for lives and the flow meter; empty if too small. */
        public final Rectangle footer = new Rectangle();
        public float unit;
    }

    private final Brush brush;
    private final Figures figures;
    private final Color scratch = new Color();
    private final Layout layout = new Layout();
    private float flowBrokenAt = -10f;

    public Hud(Brush brush) {
        this.brush = brush;
        this.figures = new Figures(brush);
    }

    /** Lets the flow meter flash red; {@code time} is the screen's clock. */
    public void flowBroken(float time) {
        flowBrokenAt = time;
    }

    /**
     * Splits the screen into the bar and the play area. The returned
     * layout is reused by the next call.
     */
    public Layout layout(float width, float height, SafeInsets insets) {
        float unit = UiScale.unit(width, height);
        // Never let the bar take more than 14 % of the height (landscape).
        float barHeight = Math.min(62f * unit, height * 0.14f);
        layout.unit = barHeight / 62f;
        float top = height - insets.top;
        float left = insets.left;
        float right = width - insets.right;
        // On wide screens the bar stays as wide as a phone and centered.
        float barWidth = Math.min(right - left, 430f * layout.unit);
        float barLeft = left + (right - left - barWidth) / 2f;
        layout.bar.set(barLeft, top - barHeight, barWidth, barHeight);
        float margin = 4f * layout.unit;
        layout.play.set(left + margin, insets.bottom + margin,
                right - left - 2f * margin, top - barHeight - insets.bottom - 2f * margin);
        float button = 44f * layout.unit;
        layout.pauseButton.set(barLeft + barWidth - button - 6f * layout.unit,
                top - barHeight / 2f - button / 2f, button, button);
        layout.footer.set(0, 0, 0, 0);
        return layout;
    }

    /** Uses the room between the maze's bottom edge and the screen bottom, if big enough. */
    public void placeFooter(float mazeBottom, float bottomInset) {
        float height = mazeBottom - bottomInset;
        if (height >= 40f * layout.unit) {
            float h = Math.min(height, 70f * layout.unit);
            layout.footer.set(layout.bar.x, mazeBottom - h, layout.bar.width, h);
        } else {
            layout.footer.set(0, 0, 0, 0);
        }
    }

    public void render(GameSimulation sim, BitmapFont font, int best, float time) {
        float u = layout.unit;
        Rectangle bar = layout.bar;
        float labelY = bar.y + bar.height * 0.72f;
        float valueY = bar.y + bar.height * 0.36f;
        float left = bar.x + 14f * u;
        float label = 8.5f * u;
        float value = 15f * u;

        brush.text(font, "PUNKTE", left, labelY, label, Palette.TEXT_DIM, 1f, -1);
        brush.text(font, String.valueOf(sim.score()), left, valueY, value, Palette.TEXT, 1f, -1);

        float bestX = layout.pauseButton.x - 12f * u;
        brush.text(font, "REKORD", bestX, labelY, label, Palette.TEXT_DIM, 1f, 1);
        brush.text(font, String.valueOf(Math.max(best, sim.score())), bestX, valueY, value,
                Palette.ACCENT, 1f, 1);

        // The level as a chip in the middle.
        float centerX = bar.x + bar.width * 0.47f;
        String levelText = "Level " + sim.difficulty().level();
        float chipW = brush.measure(font, levelText, label * 1.15f) + 22f * u;
        scratch.set(Palette.BACKGROUND).lerp(Palette.wall(sim.difficulty().level()), 0.45f);
        brush.pill(centerX, labelY, chipW, 19f * u, scratch, 1f);
        brush.text(font, levelText, centerX, labelY, label * 1.15f, Palette.TEXT, 1f, 0);

        Rectangle footer = layout.footer;
        if (footer.height > 0f) {
            float y = footer.y + footer.height * 0.5f;
            drawLives(sim, footer.x + 18f * u, y, 22f * u, time);
            drawFlow(sim, font, footer.x + footer.width * 0.62f, y + 4f * u, 1.25f * u, time);
        } else {
            drawFlow(sim, font, centerX, valueY - 2f * u, u, time);
            drawLives(sim, left + 6f * u, bar.y + 4f * u, 11f * u, time);
        }
        drawPauseButton(layout.pauseButton, sim.state() == de.mazeflux.core.sim.GameState.PAUSED);
    }

    /** Spare lives as small heads of the player's figure. */
    private void drawLives(GameSimulation sim, float x, float y, float size, float time) {
        int spare = Math.max(0, sim.lives() - 1);
        for (int i = 0; i < spare && i < GameSimulation.MAX_LIVES; i++) {
            float bob = (float) Math.sin(time * 3f + i * 0.8f) * size * 0.04f;
            figures.player(x + i * size * 1.25f, y + bob, size, 0f, 0f, Figures.Mood.NORMAL, 0f,
                    0f, 1f, 0f, time + i);
        }
    }

    private void drawFlow(GameSimulation sim, BitmapFont font, float centerX, float y, float u,
                          float time) {
        int flow = sim.flowLevel();
        float segment = 20f * u;
        float gap = 4f * u;
        float height = 7f * u;
        float total = GameSimulation.MAX_FLOW * segment + (GameSimulation.MAX_FLOW - 1) * gap;
        float x0 = centerX - total / 2f + segment / 2f;
        float broken = time - flowBrokenAt;
        boolean flashing = broken >= 0f && broken < 0.6f && ((int) (broken * 10f)) % 2 == 0;
        for (int i = 0; i < GameSimulation.MAX_FLOW; i++) {
            float x = x0 + i * (segment + gap);
            scratch.set(Palette.BACKGROUND).lerp(flashing ? Palette.enemy(
                    de.mazeflux.core.sim.EnemyType.BRUTE) : Palette.TEXT_DIM, flashing ? 0.7f : 0.3f);
            brush.pill(x, y, segment, height, scratch, 1f);
            float fill = i < flow ? 1f : (i == flow ? sim.flowProgress() : 0f);
            if (fill > 0f) {
                scratch.set(Palette.PLAYER).lerp(Palette.ACCENT, i / 3f);
                float w = Math.max(segment * fill, height);
                brush.pill(x - segment / 2f + w / 2f, y, w, height, scratch, 1f);
                if (i < flow) {
                    brush.glow(Art.Sprite.GLOW, x, y, segment * 1.6f, scratch,
                            0.25f + 0.1f * (float) Math.sin(time * 8f + i));
                }
            }
        }
        String text = flow > 0 ? "Flow ×" + (flow + 1) : "Flow";
        brush.text(font, text, centerX, y - 13f * u, 7.5f * u,
                flow > 0 ? Palette.ACCENT : Palette.TEXT_DIM, 1f, 0);
    }

    private void drawPauseButton(Rectangle button, boolean paused) {
        float cx = button.x + button.width / 2f;
        float cy = button.y + button.height / 2f;
        float d = button.width * 0.86f;
        scratch.set(Palette.BACKGROUND).lerp(Palette.TEXT_DIM, 0.45f);
        brush.draw(Art.Sprite.DISC, cx, cy, d / Art.shapeFraction(), scratch, 1f);
        scratch.set(Palette.BACKGROUND).lerp(Palette.TEXT_DIM, 0.25f);
        brush.draw(Art.Sprite.DISC, cx, cy, (d - 3f * layout.unit) / Art.shapeFraction(),
                scratch, 1f);
        if (paused) {
            float s = button.width * 0.36f;
            brush.draw(Art.Sprite.DART, cx + s * 0.08f, cy, s, s, 0f, Palette.TEXT, 1f);
        } else {
            float h = button.height * 0.34f;
            float w = button.width * 0.12f;
            brush.roundRect(cx - w * 0.95f, cy, w, h, w * 0.35f, Palette.TEXT, 1f);
            brush.roundRect(cx + w * 0.95f, cy, w, h, w * 0.35f, Palette.TEXT, 1f);
        }
    }

    // ---------------------------------------------------------------- cards

    /** Darkens the play area behind a card. */
    public void dim(float alpha) {
        Rectangle p = layout.play;
        brush.draw(Art.Sprite.SQUARE, p.x + p.width / 2f, p.y + p.height / 2f,
                p.width + 20f * layout.unit, p.height + 20f * layout.unit, 0f, Palette.BACKGROUND,
                alpha);
    }

    /**
     * Draws a card over the play area and lays out its buttons (their
     * boxes are set for hit tests).
     *
     * @param pressed the button being pressed, or null
     */
    public void card(Card card, BitmapFont font, Color tint, float time, Button pressed) {
        float u = layout.unit;
        Rectangle play = layout.play;
        float titleSize = 24f * u;
        float lineSize = 10f * u;
        float buttonH = 50f * u;
        float gap = 12f * u;
        float padding = 22f * u;
        float width = Math.min(play.width - 24f * u, 330f * u);
        float height = padding * 2f + titleSize;
        for (int i = 0; i < card.lines.size(); i++) {
            height += lineSize * 2.4f;
        }
        if (!card.buttons.isEmpty()) {
            height += gap + card.buttons.size() * buttonH + (card.buttons.size() - 1) * gap;
        }
        float cx = play.x + play.width / 2f;
        float cy = card.high ? play.y + play.height * 0.7f : play.y + play.height / 2f;
        cy = Math.min(cy, play.y + play.height - height / 2f - 10f * u);
        float radius = 22f * u;
        // The rim is lighter than the walls so the card stands out from the maze.
        scratch.set(tint).lerp(Color.WHITE, 0.35f);
        brush.roundRect(cx, cy, width, height, radius, scratch, 1f);
        float edge = Math.max(2f, 2f * u);
        scratch.set(Palette.BACKGROUND).lerp(tint, 0.1f);
        brush.roundRect(cx, cy, width - 2f * edge, height - 2f * edge, radius - edge, scratch, 1f);

        float y = cy + height / 2f - padding - titleSize / 2f;
        brush.boldText(font, card.title, cx, y, titleSize, card.titleColor, 1f);
        y -= titleSize / 2f;
        for (int i = 0; i < card.lines.size(); i++) {
            y -= lineSize * 2.4f;
            brush.text(font, card.lines.get(i), cx, y + lineSize * 0.6f, lineSize,
                    card.lineColors.get(i), 1f, 0);
        }
        y -= gap;
        float buttonW = width - 2f * padding;
        for (Button button : card.buttons) {
            button.box.set(cx - buttonW / 2f, y - buttonH, buttonW, buttonH);
            boolean down = button == pressed;
            float s = down ? 0.95f : 1f;
            float by = y - buttonH / 2f;
            Color edgeColor = button.primary ? Palette.ACCENT : tint;
            if (button.primary) {
                brush.glow(Art.Sprite.GLOW, cx, by, buttonW * 1.2f, buttonH * 2.2f, 0f,
                        Palette.ACCENT, 0.18f + 0.06f * (float) Math.sin(time * 4f));
            }
            scratch.set(Palette.BACKGROUND).lerp(edgeColor, button.primary ? 1f : 0.6f);
            brush.pill(cx, by, buttonW * s, buttonH * s, scratch, 1f);
            scratch.set(Palette.BACKGROUND).lerp(edgeColor, button.primary ? 0.25f : 0.12f);
            brush.pill(cx, by, buttonW * s - 2f * edge, buttonH * s - 2f * edge, scratch, 1f);
            brush.text(font, button.label, cx, by, 11f * u,
                    button.primary ? Palette.ACCENT : Palette.TEXT, 1f, 0);
            y -= buttonH + gap;
        }
    }
}
