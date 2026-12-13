package dev.render4u.util.animation;

import dev.render4u.render.display.Draw;
import dev.render4u.render.font.msdf.MsdfFont;
import dev.render4u.util.color.ColorMath;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Map;

public final class AnimUtil {
    public static final float DEFAULT_DT = 0.016f;
    public static final float MIN_DT = 0.0005f;
    public static final float MAX_DT = 0.08f;
    public static final float DEFAULT_SPEED = 15.0f;
    public static final float SNAP_EPSILON = 0.0005f;

    private AnimUtil() {
    }

    public static float deltaSeconds(long lastTimeMs, long nowMs) {
        if (lastTimeMs <= 0L) {
            return DEFAULT_DT;
        }
        return Math.clamp((nowMs - lastTimeMs) / 1000.0f, MIN_DT, MAX_DT);
    }

    public static float factor(float speed, float dt) {
        return clamp01(1.0f - (float) Math.exp(-speed * Math.max(0.0f, dt)));
    }

    public static float clamp01(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    public static float lerp(float from, float to, float progress) {
        return from + (to - from) * clamp01(progress);
    }

    public static float approach(float current, float target, float dt, float speed) {
        return approach(current, target, dt, speed, SNAP_EPSILON);
    }

    public static float approach(float current, float target, float dt, float speed, float snapEpsilon) {
        float next = current + (target - current) * factor(speed, dt);
        return Math.abs(next - target) < snapEpsilon ? target : next;
    }

    public static float track(Map<String, Float> states, String key, float target, float dt, float speed) {
        float current = states.getOrDefault(key, 0.0f);
        float next = approach(current, target, dt, speed);
        states.put(key, next);
        return next;
    }

    public static float track(Map<String, Float> states, String key, float target, float dt) {
        return track(states, key, target, dt, DEFAULT_SPEED);
    }

    public static int dampColor(int current, int target, float dt, float speed) {
        return ColorMath.lerp(current, target, factor(speed, dt));
    }

    public static float easeOutCubic(float x) {
        return Easing.EASE_OUT_CUBIC.ease(clamp01(x));
    }

    public static float easeInOutCubic(float x) {
        return Easing.EASE_IN_OUT_CUBIC.ease(clamp01(x));
    }

    public static float easeOutBack(float x) {
        return easeOutBack(x, 1.35f);
    }

    public static float easeOutBack(float x, float overshoot) {
        float c = clamp01(x);
        float c3 = overshoot + 1.0f;
        float f = c - 1.0f;
        return 1.0f + c3 * f * f * f + overshoot * f * f;
    }

    public static float stagger(float elapsed, int index, float stepDelay, float duration) {
        float delay = Math.min(index, 16) * stepDelay;
        float progress = clamp01((elapsed - delay) / Math.max(0.001f, duration));
        return easeOutCubic(progress);
    }

    public static float pulse(float periodMs) {
        return 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / (double) periodMs);
    }

    public static RollingCounter counter() {
        return new RollingCounter();
    }

    public static RollingCounter counter(float durationSeconds) {
        return new RollingCounter(durationSeconds);
    }

    public static final class RollingCounter {
        private static final int MAX_SLOTS = 12;
        private static final float DEFAULT_DURATION = 0.24f;

        private final DigitSlot[] slots = new DigitSlot[MAX_SLOTS];
        private final float durationSeconds;
        private int targetValue;
        private boolean initialized;

        public RollingCounter() {
            this(DEFAULT_DURATION);
        }

        public RollingCounter(float durationSeconds) {
            this.durationSeconds = Math.max(0.05f, durationSeconds);
            for (int i = 0; i < MAX_SLOTS; i++) {
                this.slots[i] = new DigitSlot();
            }
        }

        public void reset(int value) {
            String text = Integer.toString(value);
            int len = Math.min(text.length(), MAX_SLOTS);
            for (int place = 0; place < MAX_SLOTS; place++) {
                DigitSlot slot = slots[place];
                slot.currentChar = place < len ? text.charAt(len - 1 - place) : 0;
                slot.previousChar = 0;
                slot.progress = 1.0f;
                slot.direction = 1;
            }
            this.targetValue = value;
            this.initialized = true;
        }

        public void update(int value, float dt) {
            if (!initialized) {
                reset(value);
                return;
            }
            if (value != targetValue) {
                int dir = value > targetValue ? 1 : -1;
                targetValue = value;
                String text = Integer.toString(value);
                int len = Math.min(text.length(), MAX_SLOTS);
                for (int place = 0; place < MAX_SLOTS; place++) {
                    char nextChar = place < len ? text.charAt(len - 1 - place) : 0;
                    DigitSlot slot = slots[place];
                    if (nextChar != slot.currentChar) {
                        if (slot.progress >= 1.0f) {
                            slot.previousChar = slot.currentChar;
                            slot.currentChar = nextChar;
                            slot.direction = dir;
                            slot.progress = 0.0f;
                        } else {
                            slot.currentChar = nextChar;
                            slot.direction = dir;
                            if (slot.progress > 0.65f) {
                                slot.progress = 0.35f;
                            }
                        }
                    }
                }
            }

            float step = Math.max(0.0f, dt) / durationSeconds;
            for (int i = 0; i < MAX_SLOTS; i++) {
                DigitSlot slot = slots[i];
                if (slot.progress < 1.0f) {
                    slot.progress = Math.min(1.0f, slot.progress + step);
                    if (slot.progress >= 1.0f) {
                        slot.previousChar = 0;
                    }
                }
            }
        }

        public float width(MsdfFont font, float size) {
            if (!initialized) {
                return 0.0f;
            }
            float total = 0.0f;
            for (int place = MAX_SLOTS - 1; place >= 0; place--) {
                DigitSlot slot = slots[place];
                if (!slot.isVisible()) continue;
                total += slot.width(font, size);
            }
            return total;
        }

        public float render(GuiGraphicsExtractor g, MsdfFont font, float x, float y, float size, int color) {
            if (!initialized) {
                return 0.0f;
            }
            float totalW = width(font, size);
            float lineH = font.lineHeight(size);
            float padV = Math.max(1.5f, size * 0.22f);
            float travel = size * 0.88f;

            g.enableScissor(
                    (int) Math.floor(x - 1.0f),
                    (int) Math.floor(y - padV),
                    (int) Math.ceil(x + totalW + 2.0f),
                    (int) Math.ceil(y + lineH + padV)
            );

            float penX = x;
            for (int place = MAX_SLOTS - 1; place >= 0; place--) {
                DigitSlot slot = slots[place];
                if (!slot.isVisible()) continue;

                float curW = charWidth(font, slot.currentChar, size);
                float prevW = charWidth(font, slot.previousChar, size);
                float p = easeOutCubic(slot.progress);
                float slotW = slot.progress >= 1.0f ? curW : lerp(prevW, curW, p);

                if (slot.progress < 1.0f) {
                    if (slot.previousChar != 0) {
                        float prevAlpha = 1.0f - p;
                        if (prevAlpha > 0.02f) {
                            float px = penX + (slotW - prevW) * 0.5f;
                            float py = y - slot.direction * travel * p;
                            Draw.text(g, font, Character.toString(slot.previousChar), px, py, size,
                                    ColorMath.multiplyAlpha(color, prevAlpha));
                        }
                    }
                    if (slot.currentChar != 0) {
                        float curAlpha = p;
                        if (curAlpha > 0.02f) {
                            float cx = penX + (slotW - curW) * 0.5f;
                            float cy = y + slot.direction * travel * (1.0f - p);
                            Draw.text(g, font, Character.toString(slot.currentChar), cx, cy, size,
                                    ColorMath.multiplyAlpha(color, curAlpha));
                        }
                    }
                } else if (slot.currentChar != 0) {
                    Draw.text(g, font, Character.toString(slot.currentChar), penX, y, size, color);
                }

                penX += slotW;
            }

            g.disableScissor();
            return totalW;
        }

        public float renderWithSuffix(GuiGraphicsExtractor g, MsdfFont font, String suffix,
                                      float x, float y, float size, int color) {
            float numW = render(g, font, x, y, size, color);
            if (suffix != null && !suffix.isEmpty()) {
                Draw.text(g, font, suffix, x + numW, y, size, color);
                return numW + font.width(suffix, size);
            }
            return numW;
        }

        private static float charWidth(MsdfFont font, char ch, float size) {
            return ch == 0 ? 0.0f : font.width(Character.toString(ch), size);
        }

        private static final class DigitSlot {
            char currentChar;
            char previousChar;
            float progress = 1.0f;
            int direction = 1;

            boolean isVisible() {
                return currentChar != 0 || (previousChar != 0 && progress < 1.0f);
            }

            float width(MsdfFont font, float size) {
                float curW = charWidth(font, currentChar, size);
                if (progress >= 1.0f) {
                    return curW;
                }
                float prevW = charWidth(font, previousChar, size);
                return lerp(prevW, curW, easeOutCubic(progress));
            }
        }
    }
}
