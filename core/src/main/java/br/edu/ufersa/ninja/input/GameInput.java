package br.edu.ufersa.ninja.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxRuntimeException;

/** Samples keyboard and controller state once per render frame. */
public final class GameInput {
    private static final boolean[] down = new boolean[InputBindings.ACTION_COUNT];
    private static final boolean[] previousDown = new boolean[InputBindings.ACTION_COUNT];
    private static final boolean[] consumed = new boolean[InputBindings.ACTION_COUNT];
    private static boolean controllersAvailable;
    private static boolean initialized;

    private GameInput() {
    }

    public static void initialize() {
        if (initialized || Gdx.app == null) {
            return;
        }
        initialized = true;
        try {
            Controllers.getControllers();
            controllersAvailable = true;
        } catch (GdxRuntimeException exception) {
            controllersAvailable = false;
            Gdx.app.error("GameInput", "Gamepad support is unavailable; keyboard input remains enabled.",
                    exception);
        }
    }

    public static void update() {
        initialize();
        for (int action = 0; action < InputBindings.ACTION_COUNT; action++) {
            previousDown[action] = down[action];
            down[action] = isKeyboardActionDown(action) || isControllerActionDown(action);
            consumed[action] = false;
        }
    }

    public static boolean isDown(int action) {
        return isValidAction(action) && down[action];
    }

    public static boolean justPressed(int action) {
        return isValidAction(action) && down[action] && !previousDown[action];
    }

    public static boolean consumeJustPressed(int action) {
        if (!justPressed(action) || consumed[action]) {
            return false;
        }
        consumed[action] = true;
        return true;
    }

    private static boolean isKeyboardActionDown(int action) {
        if (Gdx.input == null) {
            return false;
        }
        switch (action) {
            case InputBindings.MOVE_LEFT:
                return keyDown(InputBindings.KEY_MOVE_LEFT)
                        || keyDown(InputBindings.KEY_MOVE_LEFT_ALT);
            case InputBindings.MOVE_RIGHT:
                return keyDown(InputBindings.KEY_MOVE_RIGHT)
                        || keyDown(InputBindings.KEY_MOVE_RIGHT_ALT);
            case InputBindings.JUMP:
                return keyDown(InputBindings.KEY_JUMP);
            case InputBindings.SLASH:
                return keyDown(InputBindings.KEY_SLASH);
            case InputBindings.USE_ITEM:
                return keyDown(InputBindings.KEY_USE_ITEM);
            case InputBindings.MENU_UP:
                return keyDown(InputBindings.KEY_MENU_UP);
            case InputBindings.MENU_DOWN:
                return keyDown(InputBindings.KEY_MENU_DOWN);
            case InputBindings.MENU_LEFT:
                return keyDown(InputBindings.KEY_MENU_LEFT);
            case InputBindings.MENU_RIGHT:
                return keyDown(InputBindings.KEY_MENU_RIGHT);
            case InputBindings.CONFIRM:
                return keyDown(InputBindings.KEY_CONFIRM)
                        || keyDown(InputBindings.KEY_CONFIRM_ALT)
                        || keyDown(InputBindings.KEY_CONFIRM_SPACE);
            case InputBindings.CANCEL:
                return keyDown(InputBindings.KEY_CANCEL);
            case InputBindings.PAUSE:
                return keyDown(InputBindings.KEY_PAUSE);
            case InputBindings.NAME_BACKSPACE:
                return keyDown(InputBindings.KEY_NAME_BACKSPACE);
            case InputBindings.RECORD_SAVE:
                return keyDown(InputBindings.KEY_CONFIRM)
                        || keyDown(InputBindings.KEY_CONFIRM_ALT);
            case InputBindings.REGISTER_SCORE:
                return keyDown(InputBindings.KEY_REGISTER_SCORE);
            case InputBindings.CONTROLLER_START:
                return false;
            default:
                return false;
        }
    }

    private static boolean isControllerActionDown(int action) {
        if (!controllersAvailable) {
            return false;
        }
        Array<Controller> controllers = Controllers.getControllers();
        for (int i = 0; i < controllers.size; i++) {
            Controller controller = controllers.get(i);
            if (controller != null && controller.isConnected() && isControllerActionDown(controller, action)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isControllerActionDown(Controller controller, int action) {
        ControllerMapping mapping = controller.getMapping();
        switch (action) {
            case InputBindings.MOVE_LEFT:
            case InputBindings.MENU_LEFT:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonDpadLeft,
                        InputBindings.BUTTON_DPAD_LEFT_FALLBACK)
                        || axisBelow(controller,
                                mapping == null ? ControllerMapping.UNDEFINED : mapping.axisLeftX,
                                InputBindings.AXIS_LEFT_X_FALLBACK);
            case InputBindings.MOVE_RIGHT:
            case InputBindings.MENU_RIGHT:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonDpadRight,
                        InputBindings.BUTTON_DPAD_RIGHT_FALLBACK)
                        || axisAbove(controller,
                                mapping == null ? ControllerMapping.UNDEFINED : mapping.axisLeftX,
                                InputBindings.AXIS_LEFT_X_FALLBACK);
            case InputBindings.MENU_UP:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonDpadUp,
                        InputBindings.BUTTON_DPAD_UP_FALLBACK)
                        || axisBelow(controller,
                                mapping == null ? ControllerMapping.UNDEFINED : mapping.axisLeftY,
                                InputBindings.AXIS_LEFT_Y_FALLBACK);
            case InputBindings.MENU_DOWN:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonDpadDown,
                        InputBindings.BUTTON_DPAD_DOWN_FALLBACK)
                        || axisAbove(controller,
                                mapping == null ? ControllerMapping.UNDEFINED : mapping.axisLeftY,
                                InputBindings.AXIS_LEFT_Y_FALLBACK);
            case InputBindings.JUMP:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonA,
                        InputBindings.BUTTON_JUMP_FALLBACK);
            case InputBindings.CONFIRM:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonA,
                        InputBindings.BUTTON_CONFIRM_FALLBACK);
            case InputBindings.SLASH:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonX,
                        InputBindings.BUTTON_SLASH_FALLBACK);
            case InputBindings.USE_ITEM:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonY,
                        InputBindings.BUTTON_USE_ITEM_FALLBACK)
                        || isMappedButtonDown(controller,
                                mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonB,
                                InputBindings.BUTTON_USE_ITEM_ALT_FALLBACK);
            case InputBindings.CANCEL:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonB,
                        InputBindings.BUTTON_CANCEL_FALLBACK);
            case InputBindings.PAUSE:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonStart,
                        InputBindings.BUTTON_PAUSE_FALLBACK);
            case InputBindings.CONTROLLER_START:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonStart,
                        InputBindings.BUTTON_PAUSE_FALLBACK);
            case InputBindings.RECORD_SAVE:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonA,
                        InputBindings.BUTTON_CONFIRM_FALLBACK);
            case InputBindings.REGISTER_SCORE:
                return isMappedButtonDown(controller,
                        mapping == null ? ControllerMapping.UNDEFINED : mapping.buttonR1,
                        InputBindings.BUTTON_REGISTER_SCORE_FALLBACK);
            default:
                return false;
        }
    }

    private static boolean isMappedButtonDown(Controller controller, int mappedButton, int fallbackButton) {
        int button = mappedButton != ControllerMapping.UNDEFINED ? mappedButton : fallbackButton;
        return button >= controller.getMinButtonIndex()
                && button <= controller.getMaxButtonIndex()
                && controller.getButton(button);
    }

    private static boolean axisAbove(Controller controller, int mappedAxis, int fallbackAxis) {
        int axis = mappedAxis != ControllerMapping.UNDEFINED ? mappedAxis : fallbackAxis;
        return axis >= 0 && axis < controller.getAxisCount()
                && controller.getAxis(axis) > InputBindings.AXIS_DEADZONE;
    }

    private static boolean axisBelow(Controller controller, int mappedAxis, int fallbackAxis) {
        int axis = mappedAxis != ControllerMapping.UNDEFINED ? mappedAxis : fallbackAxis;
        return axis >= 0 && axis < controller.getAxisCount()
                && controller.getAxis(axis) < -InputBindings.AXIS_DEADZONE;
    }

    private static boolean keyDown(int keycode) {
        return Gdx.input.isKeyPressed(keycode);
    }

    private static boolean isValidAction(int action) {
        return action >= 0 && action < InputBindings.ACTION_COUNT;
    }
}
