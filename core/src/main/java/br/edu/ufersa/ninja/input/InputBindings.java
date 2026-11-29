package br.edu.ufersa.ninja.input;

import com.badlogic.gdx.Input;

/** Default keyboard bindings and fallback SDL-style controller indices. */
public final class InputBindings {
    private InputBindings() {
    }

    // Player movement: arrows/A-D; left stick or D-pad left/right.
    public static final int KEY_MOVE_LEFT = Input.Keys.LEFT;
    public static final int KEY_MOVE_LEFT_ALT = Input.Keys.A;
    public static final int KEY_MOVE_RIGHT = Input.Keys.RIGHT;
    public static final int KEY_MOVE_RIGHT_ALT = Input.Keys.D;

    // Jump: Space; south face button (A on Xbox, Cross on PlayStation).
    public static final int KEY_JUMP = Input.Keys.SPACE;
    public static final int BUTTON_JUMP_FALLBACK = 0;

    // Sword slash: Z; west face button (X on Xbox, Square on PlayStation).
    public static final int KEY_SLASH = Input.Keys.Z;
    public static final int BUTTON_SLASH_FALLBACK = 2;

    // Use the top bag item / Jutsu: X; Y or B on the controller.
    public static final int KEY_USE_ITEM = Input.Keys.X;
    public static final int BUTTON_USE_ITEM_FALLBACK = 3;
    public static final int BUTTON_USE_ITEM_ALT_FALLBACK = 1;

    // Menu navigation: arrow keys; left stick or D-pad.
    public static final int KEY_MENU_UP = Input.Keys.UP;
    public static final int KEY_MENU_DOWN = Input.Keys.DOWN;
    public static final int KEY_MENU_LEFT = Input.Keys.LEFT;
    public static final int KEY_MENU_RIGHT = Input.Keys.RIGHT;
    public static final int BUTTON_DPAD_UP_FALLBACK = 11;
    public static final int BUTTON_DPAD_DOWN_FALLBACK = 12;
    public static final int BUTTON_DPAD_LEFT_FALLBACK = 13;
    public static final int BUTTON_DPAD_RIGHT_FALLBACK = 14;
    public static final int AXIS_LEFT_X_FALLBACK = 0;
    public static final int AXIS_LEFT_Y_FALLBACK = 1;
    public static final float AXIS_DEADZONE = 0.25f;

    // Confirm and advance: Enter/Space; south face button (A/Cross).
    public static final int KEY_CONFIRM = Input.Keys.ENTER;
    public static final int KEY_CONFIRM_ALT = Input.Keys.NUMPAD_ENTER;
    public static final int KEY_CONFIRM_SPACE = Input.Keys.SPACE;
    public static final int BUTTON_CONFIRM_FALLBACK = 0;

    // Cancel/back: Escape; east face button (B/Circle).
    public static final int KEY_CANCEL = Input.Keys.ESCAPE;
    public static final int BUTTON_CANCEL_FALLBACK = 1;

    // Pause: P; Start only on the controller.
    public static final int KEY_PAUSE = Input.Keys.P;
    public static final int BUTTON_PAUSE_FALLBACK = 7;

    // Optional Top 7 registration: R; right shoulder (R1/RB) on the controller.
    public static final int KEY_REGISTER_SCORE = Input.Keys.R;
    public static final int BUTTON_REGISTER_SCORE_FALLBACK = 5;

    // Record-name entry: Backspace; save with Enter, cancel with Escape/B.
    public static final int KEY_NAME_BACKSPACE = Input.Keys.BACKSPACE;

    // Logical actions sampled once per frame by GameInput.
    public static final int MOVE_LEFT = 0;
    public static final int MOVE_RIGHT = 1;
    public static final int JUMP = 2;
    public static final int SLASH = 3;
    public static final int USE_ITEM = 4;
    public static final int MENU_UP = 5;
    public static final int MENU_DOWN = 6;
    public static final int MENU_LEFT = 7;
    public static final int MENU_RIGHT = 8;
    public static final int CONFIRM = 9;
    public static final int CANCEL = 10;
    public static final int PAUSE = 11;
    public static final int NAME_BACKSPACE = 12;
    public static final int RECORD_SAVE = 13;
    public static final int REGISTER_SCORE = 14;
    // Controller-only Start action for Game Over confirmation and name registration.
    public static final int CONTROLLER_START = 15;
    public static final int ACTION_COUNT = 16;
}
