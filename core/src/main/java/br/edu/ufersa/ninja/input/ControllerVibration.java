package br.edu.ufersa.ninja.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.utils.Array;

/** Queues at most one supported controller vibration per frame. */
public final class ControllerVibration {
    public static final int SLASH_DURATION_MS = 60;
    public static final float SLASH_STRENGTH = 0.28f;
    public static final int HEAL_DURATION_MS = 90;
    public static final float HEAL_STRENGTH = 0.32f;
    public static final int JUTSU_DURATION_MS = 220;
    public static final float JUTSU_STRENGTH = 0.75f;
    public static final int DAMAGE_DURATION_MS = 140;
    public static final float DAMAGE_STRENGTH = 0.60f;
    public static final int SHIELD_BREAK_DURATION_MS = 130;
    public static final float SHIELD_BREAK_STRENGTH = 0.50f;
    public static final int GAME_OVER_DURATION_MS = 260;
    public static final float GAME_OVER_STRENGTH = 0.70f;

    private static final int SLASH_MIN_INTERVAL_MS = 80;

    public enum Event {
        SLASH(SLASH_DURATION_MS, SLASH_STRENGTH, SLASH_MIN_INTERVAL_MS),
        HEAL(HEAL_DURATION_MS, HEAL_STRENGTH, 0),
        JUTSU(JUTSU_DURATION_MS, JUTSU_STRENGTH, 0),
        DAMAGE(DAMAGE_DURATION_MS, DAMAGE_STRENGTH, 0),
        SHIELD_BREAK(SHIELD_BREAK_DURATION_MS, SHIELD_BREAK_STRENGTH, 0),
        GAME_OVER(GAME_OVER_DURATION_MS, GAME_OVER_STRENGTH, 0);

        private final int durationMs;
        private final float strength;
        private final int minimumIntervalMs;

        Event(int durationMs, float strength, int minimumIntervalMs) {
            this.durationMs = durationMs;
            this.strength = strength;
            this.minimumIntervalMs = minimumIntervalMs;
        }
    }

    private static boolean vibrationAvailable = true;
    private static Event pendingEvent;
    private static int slashCooldownMs;

    private ControllerVibration() {
    }

    public static void request(Event event) {
        if (event == null || isCoolingDown(event)) {
            return;
        }

        if (pendingEvent == null || event.strength > pendingEvent.strength
                || event.strength == pendingEvent.strength
                        && event.durationMs > pendingEvent.durationMs) {
            pendingEvent = event;
        }
    }

    public static void flush() {
        updateCooldowns();
        if (pendingEvent == null) {
            return;
        }
        Event event = pendingEvent;
        pendingEvent = null;

        if (!vibrationAvailable) {
            return;
        }

        try {
            Controller controller = getVibrationController();
            if (controller != null) {
                controller.startVibration(event.durationMs, event.strength);
                startCooldown(event);
            }
        } catch (RuntimeException | LinkageError ignored) {
            vibrationAvailable = false;
        }
    }

    private static Controller getVibrationController() {
        Controller current = Controllers.getCurrent();
        if (current != null && current.isConnected() && current.canVibrate()) {
            return current;
        }

        Array<Controller> controllers = Controllers.getControllers();
        for (int i = 0; i < controllers.size; i++) {
            Controller controller = controllers.get(i);
            if (controller != null && controller.isConnected() && controller.canVibrate()) {
                return controller;
            }
        }
        return null;
    }

    private static boolean isCoolingDown(Event event) {
        if (event == Event.SLASH) {
            return slashCooldownMs > 0;
        }
        return false;
    }

    private static void startCooldown(Event event) {
        if (event == Event.SLASH) {
            slashCooldownMs = event.minimumIntervalMs;
        }
    }

    private static void updateCooldowns() {
        int elapsedMs = 0;
        if (Gdx.graphics != null) {
            elapsedMs = Math.max(0, (int) (Gdx.graphics.getDeltaTime() * 1000f));
        }
        slashCooldownMs = Math.max(0, slashCooldownMs - elapsedMs);
    }
}
