package br.edu.ufersa.ninja.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.MyList.MyList;
import br.edu.ufersa.ninja.entities.Player;

public class MenuScreen extends ScreenAdapter {
    private final Game game;
    private final Stage stage;
    private final Skin skin;
    private final FitViewport viewport;
    private final Button[] menuButtons = new Button[3];
    private final Button.ButtonStyle[] defaultButtonStyles = new Button.ButtonStyle[3];
    private final Button.ButtonStyle[] selectedButtonStyles = new Button.ButtonStyle[3];
    private InputMultiplexer inputMultiplexer;
    private int selectedIndex = 0;
    private boolean keyboardSelectionActive = true;
    private boolean menuVisible;
    private SpriteBatch batch;
    private final Texture ground;
    private final Texture ground2;
    private final Texture background;
    private float groundX = 0.0f;
    private float ground2X = 320.0f;
    private Player player;
    private MyList<Entity> colliders;
    private boolean disposed;

    public MenuScreen(Game game) {
        this.viewport = new FitViewport(320, 180);
        this.game = game;
        this.stage = new Stage(viewport);
        this.skin = new Skin(Gdx.files.internal("ui/buttons/button.json"));
        this.ground = new Texture(Gdx.files.internal("background/menu-ground.png"));
        this.ground2 = new Texture(Gdx.files.internal("background/menu-ground.png"));
        this.background = new Texture(Gdx.files.internal("background/viewporttest.png"));
        this.batch = new SpriteBatch();
        player = new Player(-32, 48, 16, 16);
        player.cutscene = true;
        colliders = new MyList<Entity>();
        colliders.add(player);
        createMenu();
        resetInitialSelection();
    }

    public void createMenu() {
        Table table = new Table();
        table.setFillParent(true);
        Button startButton = new Button(skin, "start");
        Button scoreButton = new Button(skin, "score");
        Button exitButton = new Button(skin, "exit");
        menuButtons[0] = startButton;
        menuButtons[1] = scoreButton;
        menuButtons[2] = exitButton;

        for (int i = 0; i < menuButtons.length; i++) {
            Button.ButtonStyle defaultStyle = menuButtons[i].getStyle();
            defaultButtonStyles[i] = defaultStyle;

            Button.ButtonStyle selectedStyle = new Button.ButtonStyle(defaultStyle);
            Drawable highlight = defaultStyle.over != null ? defaultStyle.over : defaultStyle.down;
            if (highlight != null) {
                selectedStyle.up = highlight;
                selectedStyle.over = highlight;
                selectedStyle.focused = highlight;
            }
            selectedButtonStyles[i] = selectedStyle;
        }

        table.bottom().right().padRight(30).padBottom(60);
        startButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (startButton.isPressed()) {
                    activateOption(0);
                }
            }
        });

        scoreButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (scoreButton.isPressed()) {
                    activateOption(1);
                }
            }
        });

        exitButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (exitButton.isPressed()) {
                    activateOption(2);
                }
            }
        });

        table.add(startButton).padRight(20);
        table.row();
        table.add(scoreButton).padRight(20).padTop(10);
        table.row();
        table.add(exitButton).padRight(20).padTop(10);
        stage.addActor(table);
    }

    @Override
    public void show() {
        resetInitialSelection();
        if (!disposed && Gdx.input != null) {
            inputMultiplexer = new InputMultiplexer(createKeyboardInput(), stage);
            Gdx.input.setInputProcessor(inputMultiplexer);
        }
    }

    @Override
    public void hide() {
        detachInputProcessor();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1f);

        groundX -= 100.0f * delta;
        ground2X -= 100.0f * delta;
        if (groundX <= -320.0f) {
            groundX = ground2X + 320.0f;
        }
        if (ground2X <= -320.0f) {
            ground2X = groundX + 320.0f;
        }

        player.update(colliders, delta);
        if (player.getCurrentPos().x < 48) {
            player.update(player.getCurrentPos().x + delta * 100.0f, 48);
        } else {
            player.update(48, 48);
        }

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.draw(background, 0, 0);
        batch.draw(ground, groundX, 0);
        batch.draw(ground2, ground2X, 0);
        player.render(batch);
        batch.end();

        if (player.getCurrentPos().x >= 48) {
            if (!menuVisible) {
                menuVisible = true;
                resetInitialSelection();
            }
            stage.act(delta);
            stage.draw();
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        detachInputProcessor();
        disposed = true;

        for (int i = 0; i < colliders.size(); i++) {
            Entity entity = colliders.get(i);
            if (entity != null) {
                entity.dispose();
            }
        }
        stage.dispose();
        skin.dispose();
        if (batch != null) {
            batch.dispose();
            batch = null;
        }
        ground.dispose();
        ground2.dispose();
        background.dispose();
    }

    private void detachInputProcessor() {
        if (Gdx.input != null && Gdx.input.getInputProcessor() == inputMultiplexer) {
            Gdx.input.setInputProcessor(null);
        }
        inputMultiplexer = null;
        stage.setKeyboardFocus(null);
    }

    private void resetInitialSelection() {
        selectedIndex = 0;
        keyboardSelectionActive = true;
        applySelection();
    }

    private InputAdapter createKeyboardInput() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (!menuVisible || disposed) {
                    return false;
                }

                if (keycode == Input.Keys.DOWN || keycode == Input.Keys.RIGHT) {
                    moveSelection(1);
                    return true;
                }
                if (keycode == Input.Keys.UP || keycode == Input.Keys.LEFT) {
                    moveSelection(-1);
                    return true;
                }
                if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                    activateOption(selectedIndex);
                    return true;
                }
                return false;
            }

            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                if (Gdx.input != null && (Gdx.input.getDeltaX() != 0 || Gdx.input.getDeltaY() != 0)) {
                    keyboardSelectionActive = false;
                    applySelection();
                }
                return false;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                keyboardSelectionActive = false;
                applySelection();
                return false;
            }
        };
    }

    private void moveSelection(int direction) {
        selectedIndex = (selectedIndex + direction + menuButtons.length) % menuButtons.length;
        keyboardSelectionActive = true;
        applySelection();
    }

    private void applySelection() {
        for (int i = 0; i < menuButtons.length; i++) {
            Button button = menuButtons[i];
            if (button != null) {
                boolean selected = keyboardSelectionActive && i == selectedIndex;
                button.setStyle(selected ? selectedButtonStyles[i] : defaultButtonStyles[i]);
            }
        }

        if (keyboardSelectionActive && menuButtons[selectedIndex] != null) {
            stage.setKeyboardFocus(menuButtons[selectedIndex]);
        } else {
            stage.setKeyboardFocus(null);
        }
    }

    private void activateOption(int index) {
        if (disposed || index < 0 || index >= menuButtons.length) {
            return;
        }
        if (index == 0) {
            game.setScreen(new GameScreen(game));
        } else if (index == 1) {
            game.setScreen(new ScoreScreen(game));
        } else {
            Gdx.app.exit();
        }
    }
}
