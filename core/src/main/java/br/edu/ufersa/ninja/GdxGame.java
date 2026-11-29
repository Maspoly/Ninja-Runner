package br.edu.ufersa.ninja;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;

import br.edu.ufersa.ninja.audio.AudioManager;
import br.edu.ufersa.ninja.input.ControllerVibration;
import br.edu.ufersa.ninja.input.GameInput;
import br.edu.ufersa.ninja.screens.MenuScreen;

public class GdxGame extends Game {
    @Override
    public void create() {
        GameInput.initialize();
        AudioManager.initialize();
        setScreen(new MenuScreen(this));
    }

    @Override
    public void render() {
        GameInput.update();
        super.render();
        ControllerVibration.flush();
    }

    @Override
    public void dispose() {
        super.dispose();
        AudioManager.dispose();
    }

    @Override
    public void setScreen(Screen screen) {
        Screen previousScreen = getScreen();
        super.setScreen(screen);

        if (previousScreen == null || previousScreen == screen) {
            return;
        }

        if (Gdx.app != null) {
            Gdx.app.postRunnable(previousScreen::dispose);
        } else {
            previousScreen.dispose();
        }
    }
}
