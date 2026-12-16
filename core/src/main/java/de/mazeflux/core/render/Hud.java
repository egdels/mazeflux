package de.mazeflux.core.render;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import de.mazeflux.core.sim.GameSimulation;
import de.mazeflux.core.sim.GameState;

/**
 * Everything drawn over the game: the bar above the maze (score, level,
 * best score and the pause button), lives and the flow meter (below the
 * maze when there is room, else in the bar), and the message cards with
 * their buttons.
 */
public final class Hud {

    /** What a card button does. */
    public enum Action { RESUME, MENU, RETRY, NEW_GAME, RESTART_LEVEL, TOGGLE_SOUND }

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
        String big;
        Color bigColor = Palette.ACCENT;
        int gemsGot = -1;
        int gemsShown;
        Figures.Mood mood;
        String hint;

        /** A large value under the title, e.g. the score. */
        public Card big(String text, Color color) {
            big = text;
            bigColor = color;
            return this;
        }

        /** A row of gem icons, filled for the ones collected. */
        public Card gems(int got, int shown) {
            gemsGot = got;
            gemsShown = shown;
            return this;
        }

        /** The player's figure sitting on top of the card. */
        public Card figure(Figures.Mood mood) {
            this.mood = mood;
            return this;
        }

        /** A small, blinking hint at the bottom, e.g. "tap to continue". */
        public Card hint(String text) {
            hint = text;
            return this;
        }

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
        /** Landscape: the bar is a column at the left side. */
        public boolean side;
    }

    /** The meter's label per flow level: the multiplier on every dot. */
    private static final String[] FLOW_LABELS = {
        "Flow \u00d71", "Flow \u00d72", "Flow \u00d73", "Flow \u00d74", "Flow \u00d75",
        "Flow \u00d76",
    };

    /** A number's text, built only when the number changes. */
    private static final class CachedText {
        private final String prefix;
        private int value = Integer.MIN_VALUE;
        private String text = "";

        CachedText(String prefix) {
            this.prefix = prefix;
        }

        String of(int newValue) {
            if (newValue != value) {
                value = newValue;
                text = prefix + newValue;
            }
            return text;
        }
    }

    private final CachedText scoreText = new CachedText("");
    private final CachedText bestText = new CachedText("");
    private final CachedText dotsText = new CachedText("");
    private final CachedText levelLabel = new CachedText("Level ");

    private final Brush brush;
    private final Figures figures;
    private final Color scratch = new Color();
    private final Layout layout = new Layout();
    private float flowBrokenAt = -10f;
    private float flowUpAt = -10f;

    public Hud(Brush brush) {
        this.brush = brush;
        this.figures = new Figures(brush);
    }

    /** Lets the flow meter light up for a new flow level. */
    public void flowUp(float time) {
        flowUpAt = time;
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
        layout.side = width > height * 1.25f;
        if (layout.side) {
            return sideLayout(width, height, unit, insets);
        }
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

    /**
     * Landscape: the bar becomes a column on the left, so the maze gets
     * the full height.
     */
    private Layout sideLayout(float width, float height, float unit, SafeInsets insets) {
        layout.unit = Math.min(unit, height / 380f);
        float u = layout.unit;
        float top = height - insets.top;
        float left = insets.left;
        float right = width - insets.right;
        float column = Math.min(200f * u, (right - left) * 0.24f);
        layout.bar.set(left, insets.bottom, column, top - insets.bottom);
        float button = 44f * u;
        layout.pauseButton.set(right - button - 10f * u, top - button - 10f * u, button, button);
        float margin = 8f * u;
        layout.play.set(left + column + margin, insets.bottom + margin,
                right - left - column - 2f * margin - 50f * u, top - insets.bottom - 2f * margin);
        layout.footer.set(0, 0, 0, 0);
        return layout;
    }

    /** Landscape column: score, record, level, lives and flow stacked. */
    private void renderSide(GameSimulation sim, BitmapFont font, int best, float time) {
        float u = layout.unit;
        Rectangle bar = layout.bar;
        float cx = bar.x + bar.width / 2f;
        float y = bar.y + bar.height - 30f * u;
        brush.text(font, "PUNKTE", cx, y, 8.5f * u, Palette.TEXT_DIM, 1f, 0);
        brush.text(font, scoreText.of(sim.score()), cx, y - 24f * u, 15f * u, Palette.TEXT, 1f, 0);
        y -= 64f * u;
        brush.text(font, "REKORD", cx, y, 8.5f * u, Palette.TEXT_DIM, 1f, 0);
        brush.text(font, bestText.of(Math.max(best, sim.score())), cx, y - 24f * u, 15f * u,
                Palette.ACCENT, 1f, 0);
        y -= 66f * u;
        String levelText = levelLabel.of(sim.difficulty().level());
        float chipW = brush.measure(font, levelText, 10f * u) + 22f * u;
        scratch.set(Palette.BACKGROUND).lerp(Palette.wall(sim.difficulty().level()), 0.45f);
        brush.pill(cx, y, chipW, 22f * u, scratch, 1f);
        brush.text(font, levelText, cx, y, 10f * u, Palette.TEXT, 1f, 0);
        y -= 50f * u;
        int spare = Math.min(GameSimulation.MAX_LIVES, Math.max(0, sim.lives() - 1));
        drawLives(sim, cx - (spare - 1) * 22f * u * 1.25f / 2f, y, 22f * u, time);
        y -= 54f * u;
        drawFlow(sim, font, cx, y, u, time);
        y -= 50f * u;
        drawDotsLeft(sim, font, cx + 30f * u, y, u);
        if (showPause(sim.state())) {
            drawPauseButton(layout.pauseButton, sim.state() == GameState.PAUSED);
        }
    }

    /** Uses the room between the maze's bottom edge and the screen bottom, if big enough. */
    public void placeFooter(float mazeBottom, float bottomInset) {
        if (layout.side) {
            return;
        }
        float height = mazeBottom - bottomInset;
        if (height >= 40f * layout.unit) {
            float h = Math.min(height, 76f * layout.unit);
            layout.footer.set(layout.bar.x, mazeBottom - h, layout.bar.width, h);
        } else {
            layout.footer.set(0, 0, 0, 0);
        }
    }

    public void render(GameSimulation sim, BitmapFont font, int best, float time) {
        if (layout.side) {
            renderSide(sim, font, best, time);
            return;
        }
        float u = layout.unit;
        Rectangle bar = layout.bar;
        float labelY = bar.y + bar.height * 0.72f;
        float valueY = bar.y + bar.height * 0.36f;
        float left = bar.x + 14f * u;
        float label = 8.5f * u;
        float value = 15f * u;

        brush.text(font, "PUNKTE", left, labelY, label, Palette.TEXT_DIM, 1f, -1);
        brush.text(font, scoreText.of(sim.score()), left, valueY, value, Palette.TEXT, 1f, -1);

        float bestX = layout.pauseButton.x - 12f * u;
        brush.text(font, "REKORD", bestX, labelY, label, Palette.TEXT_DIM, 1f, 1);
        brush.text(font, bestText.of(Math.max(best, sim.score())), bestX, valueY, value,
                Palette.ACCENT, 1f, 1);

        // The level as a chip in the middle.
        float centerX = bar.x + bar.width / 2f;
        String levelText = levelLabel.of(sim.difficulty().level());
        float chipW = brush.measure(font, levelText, label * 1.15f) + 22f * u;
        scratch.set(Palette.BACKGROUND).lerp(Palette.wall(sim.difficulty().level()), 0.45f);
        brush.pill(centerX, labelY, chipW, 19f * u, scratch, 1f);
        brush.text(font, levelText, centerX, labelY, label * 1.15f, Palette.TEXT, 1f, 0);

        Rectangle footer = layout.footer;
        if (footer.height > 0f) {
            float y = footer.y + footer.height * 0.5f;
            float fu = Math.min(1.35f * u, footer.height / 52f);
            drawLives(sim, footer.x + 14f * u + 13f * fu, y, 26f * fu, time);
            drawFlow(sim, font, footer.x + footer.width / 2f, y + 5f * fu, fu, time);
            drawDotsLeft(sim, font, footer.x + footer.width - 14f * u, y, fu);
        } else {
            drawFlow(sim, font, centerX, valueY - 2f * u, u, time);
            float valueWidth = brush.measure(font, scoreText.of(sim.score()), value);
            drawLives(sim, left + valueWidth + 18f * u, valueY, 20f * u, time);
            // No footer: the dots left go under the record.
            String dots = dotsText.of(sim.dotsLeft());
            float dotsY = bar.y + 3f * u;
            brush.text(font, dots, bestX, dotsY, 8f * u, Palette.TEXT_DIM, 1f, 1);
            brush.draw(Art.Sprite.SQUARE, bestX - brush.measure(font, dots, 8f * u) - 9f * u,
                    dotsY, 6f * u, 6f * u, 45f, Palette.DOT, 1f);
        }
        if (showPause(sim.state())) {
            drawPauseButton(layout.pauseButton, sim.state() == GameState.PAUSED);
        }
    }

    /** @return whether the pause button is shown (and tappable) in this state */
    public static boolean showPause(GameState state) {
        return state.isActive() || state == GameState.PAUSED;
    }

    /** The number of dots still to eat, right-aligned. */
    private void drawDotsLeft(GameSimulation sim, BitmapFont font, float right, float y, float u) {
        String text = dotsText.of(sim.dotsLeft());
        float size = 12f * u;
        float w = brush.measure(font, text, size);
        brush.text(font, text, right, y + 5f * u, size, Palette.TEXT, 1f, 1);
        brush.draw(Art.Sprite.SQUARE, right - w - 12f * u, y + 5f * u, 7f * u, 7f * u, 45f,
                Palette.DOT, 1f);
        brush.text(font, "übrig", right, y - 12f * u, 8f * u, Palette.TEXT_DIM, 1f, 1);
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
        float up = time - flowUpAt;
        if (up >= 0f && up < 0.5f) {
            brush.glow(Art.Sprite.GLOW, centerX, y, total * 1.6f, segment * 3f, 0f,
                    Palette.ACCENT, 0.6f * (1f - up / 0.5f));
        }
        brush.text(font, FLOW_LABELS[Math.min(flow, FLOW_LABELS.length - 1)], centerX,
                y - 14f * u, Math.max(9f * u, 9f * layout.unit),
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

    /** @return the unit at which the card, with the figure on top, fits the height */
    static float cardUnit(Card card, float unit, float playHeight) {
        float needed = cardHeight(card, 1f) + (card.mood != null ? 50f : 10f) + 10f;
        return Math.min(unit, playHeight / needed);
    }

    /** @return the card's height in pixels for the given unit */
    static float cardHeight(Card card, float u) {
        float height = 22f * u * 2f + 24f * u;
        if (card.mood != null) {
            height += 18f * u;
        }
        if (card.big != null) {
            height += 26f * u * 1.9f;
        }
        height += card.lines.size() * 10f * u * 2.4f;
        if (card.gemsGot >= 0 && card.gemsShown > 0) {
            height += 22f * u * 1.7f;
        }
        if (!card.buttons.isEmpty()) {
            height += 10f * u + card.buttons.size() * 48f * u + (card.buttons.size() - 1) * 10f * u;
        }
        if (card.hint != null) {
            height += 10f * u * 2.6f;
        }
        return height;
    }

    /**
     * Draws a card over the play area and lays out its buttons (their
     * boxes are set for hit tests).
     *
     * @param pressed the button being pressed, or null
     * @param focused the button chosen with the keyboard, or null
     */
    public void card(Card card, BitmapFont font, Color tint, float time, Button pressed,
                     Button focused) {
        Rectangle play = layout.play;
        // Every size below scales with the unit: shrink it so a tall card
        // (with the figure on top) fits the play area, e.g. in landscape.
        float u = cardUnit(card, layout.unit, play.height);
        float titleSize = 24f * u;
        float bigSize = 26f * u;
        float lineSize = 10f * u;
        float buttonH = 48f * u;
        float gap = 10f * u;
        float padding = 22f * u;
        float gemSize = 22f * u;
        float width = Math.min(play.width - 24f * u, 330f * u);
        float height = cardHeight(card, u);
        float cx = play.x + play.width / 2f;
        float cy = card.high ? play.y + play.height * 0.66f : play.y + play.height / 2f;
        cy = Math.min(cy, play.y + play.height - height / 2f - (card.mood != null ? 50f : 10f) * u);
        cy = Math.max(cy, play.y + height / 2f);
        float radius = 22f * u;
        // The rim is lighter than the walls so the card stands out from the maze.
        scratch.set(tint).lerp(Color.WHITE, 0.35f);
        brush.roundRect(cx, cy, width, height, radius, scratch, 1f);
        float edge = Math.max(2f, 2f * u);
        scratch.set(Palette.BACKGROUND).lerp(tint, 0.1f);
        brush.roundRect(cx, cy, width - 2f * edge, height - 2f * edge, radius - edge, scratch, 1f);

        float top = cy + height / 2f;
        if (card.mood != null) {
            float size = 58f * u;
            float hop = card.mood == Figures.Mood.HAPPY
                    ? Math.abs((float) Math.sin(time * 5f)) * 8f * u : 0f;
            figures.player(cx, top + size * 0.32f + hop, size, 0f, 0f, card.mood, 0f, 0f, 1f, 0f,
                    time);
            top -= 18f * u;
        }
        float y = top - padding - titleSize / 2f;
        brush.boldText(font, card.title, cx, y, titleSize, card.titleColor, 1f);
        y -= titleSize / 2f;
        if (card.big != null) {
            y -= bigSize * 1.9f;
            brush.outlinedText(font, card.big, cx, y + bigSize * 0.75f, bigSize, card.bigColor, 1f);
        }
        for (int i = 0; i < card.lines.size(); i++) {
            y -= lineSize * 2.4f;
            brush.text(font, card.lines.get(i), cx, y + lineSize * 0.6f, lineSize,
                    card.lineColors.get(i), 1f, 0);
        }
        if (card.gemsGot >= 0 && card.gemsShown > 0) {
            y -= gemSize * 1.7f;
            float step = gemSize * 1.4f;
            String gemLabel = "Edelsteine " + card.gemsGot + "/" + card.gemsShown;
            float labelW = brush.measure(font, gemLabel, lineSize);
            float rowW = labelW + 12f * u + card.gemsShown * step;
            brush.text(font, gemLabel, cx - rowW / 2f, y + gemSize * 0.85f, lineSize,
                    Palette.TEXT, 1f, -1);
            float x0 = cx - rowW / 2f + labelW + 12f * u + step / 2f;
            for (int i = 0; i < card.gemsShown; i++) {
                boolean got = i < card.gemsGot;
                float gx = x0 + i * step;
                float gy = y + gemSize * 0.85f;
                if (got) {
                    brush.glow(Art.Sprite.GLOW, gx, gy, gemSize * 2f, Palette.ACCENT, 0.4f);
                }
                brush.draw(Art.Sprite.GEM, gx, gy, gemSize, got ? Palette.ACCENT : Palette.TEXT_DIM,
                        got ? 1f : 0.3f);
            }
        }
        y -= gap;
        float buttonW = width - 2f * padding;
        for (Button button : card.buttons) {
            button.box.set(cx - buttonW / 2f, y - buttonH, buttonW, buttonH);
            boolean down = button == pressed;
            float s = down ? 0.95f : 1f;
            float by = y - buttonH / 2f;
            if (button.primary) {
                brush.glow(Art.Sprite.GLOW, cx, by, buttonW * 1.2f, buttonH * 2.2f, 0f,
                        Palette.ACCENT, 0.18f + 0.06f * (float) Math.sin(time * 4f));
            }
            if (button == focused) {
                float ring = 4f * u;
                brush.roundRect(cx, by, buttonW * s + 2f * ring, buttonH * s + 2f * ring,
                        buttonH * s / 2f + ring, button.primary ? Palette.TEXT : Palette.ACCENT,
                        1f);
            }
            Color label = brush.button(cx, by, buttonW * s, buttonH * s, buttonH * s / 2f, tint,
                    button.primary, true, u);
            brush.text(font, button.label, cx, by, 11f * u, label, 1f, 0);
            y -= buttonH + gap;
        }
        if (card.hint != null) {
            float blink = 0.8f + 0.2f * (float) Math.sin(time * 4f);
            brush.text(font, card.hint, cx, y - lineSize * 0.6f, lineSize * 0.95f, Palette.TEXT_DIM,
                    blink, 0);
        }
    }
}
