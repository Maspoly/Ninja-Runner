package br.edu.ufersa.ninja.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import br.edu.ufersa.ninja.audio.AudioManager;
import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.MyList.MyList;
import br.edu.ufersa.ninja.entities.Player;
import br.edu.ufersa.ninja.input.GameInput;
import br.edu.ufersa.ninja.input.InputBindings;

public class MenuScreen extends ScreenAdapter {
    private static final float START_TRANSITION_DURATION = 0.55f;
    private static final float MENU_PANEL_PADDING_X = 16f;
    private static final float MENU_PANEL_PADDING_Y = 10f;
    private static final float MENU_PANEL_BORDER_SIZE = 1f;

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
    private boolean startingGame;
    private float startTransitionTime;
    private SpriteBatch batch;
    private ShapeRenderer shapeRenderer;
    private final Texture title;
    private final Texture ground;
    private final Texture ground2;
    private final ParallaxBackground parallaxBackground;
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
        this.parallaxBackground = new ParallaxBackground(
                viewport.getWorldWidth(), viewport.getWorldHeight());
        this.batch = new SpriteBatch();
        this.shapeRenderer = new ShapeRenderer();
        this.title = new Texture(Gdx.files.internal("ui/title.png"));
        this.title.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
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

        table.bottom().right().padRight(30).padBottom(48);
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
        AudioManager.playMusic(AudioManager.MusicTrack.MENU);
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
        ScreenUtils.clear(
                NinjaPalette.BACKGROUND.r,
                NinjaPalette.BACKGROUND.g,
                NinjaPalette.BACKGROUND.b,
                1f);

        boolean transitionComplete = false;
        if (startingGame) {
            startTransitionTime += Math.max(0f, delta);
            transitionComplete = startTransitionTime >= START_TRANSITION_DURATION;
        }

        viewport.apply();
        groundX -= 100.0f * delta;
        ground2X -= 100.0f * delta;
        parallaxBackground.update(100.0f * Math.max(0f, delta));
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

        float transitionProgress = startingGame
                ? Interpolation.smooth.apply(Math.min(1f, startTransitionTime / START_TRANSITION_DURATION))
                : 0f;
        float slideOffsetX = transitionProgress * (viewport.getWorldWidth() + 96f);

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        parallaxBackground.renderDistantLayers(batch, viewport);
        parallaxBackground.renderLayerBehindGround(batch, viewport);
        batch.draw(ground, groundX, 0);
        batch.draw(ground2, ground2X, 0);
        player.render(batch);
        batch.end();

        if (player.getCurrentPos().x >= 48) {
            if (!menuVisible) {
                menuVisible = true;
                resetInitialSelection();
            }
            if (!startingGame) {
                if (GameInput.consumeJustPressed(InputBindings.MENU_DOWN)
                        || GameInput.consumeJustPressed(InputBindings.MENU_RIGHT)) {
                    moveSelection(1);
                } else if (GameInput.consumeJustPressed(InputBindings.MENU_UP)
                        || GameInput.consumeJustPressed(InputBindings.MENU_LEFT)) {
                    moveSelection(-1);
                }
                if (GameInput.consumeJustPressed(InputBindings.CONFIRM)) {
                    activateOption(selectedIndex);
                }
            }
            stage.act(delta);
            stage.getRoot().setPosition(slideOffsetX, 0f);
            renderMenuPanel();
            stage.draw();
        }

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        int titleScale = Math.max(1,
                (int) ((viewport.getWorldWidth() - 32f) / title.getWidth()));
        int titleWidth = title.getWidth() * titleScale;
        int titleHeight = title.getHeight() * titleScale;
        int titleX = 12 + Math.round(slideOffsetX);
        int titleY = Math.round(viewport.getWorldHeight()) - titleHeight - 12;
        batch.draw(title, titleX, titleY, titleWidth, titleHeight);
        batch.end();

        if (transitionComplete) {
            game.setScreen(new GameScreen(game, parallaxBackground.getWorldDistance()));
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
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
        ground.dispose();
        ground2.dispose();
        parallaxBackground.dispose();
        title.dispose();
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
        AudioManager.playEffect(AudioManager.Effect.UI_MOVE);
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
        if (disposed || startingGame || index < 0 || index >= menuButtons.length) {
            return;
        }
        AudioManager.playEffect(AudioManager.Effect.UI_CONFIRM);
        if (index == 0) {
            startingGame = true;
            startTransitionTime = 0f;
            if (Gdx.input != null) {
                Gdx.input.setInputProcessor(null);
            }
        } else if (index == 1) {
            game.setScreen(new ScoreScreen(game));
        } else {
            Gdx.app.exit();
        }
    }

    private void renderMenuPanel() {
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;

        for (int i = 0; i < menuButtons.length; i++) {
            Button button = menuButtons[i];
            Vector2 bottomLeft = button.localToStageCoordinates(new Vector2());
            Vector2 topRight = button.localToStageCoordinates(
                    new Vector2(button.getWidth(), button.getHeight()));
            minX = Math.min(minX, bottomLeft.x);
            minY = Math.min(minY, bottomLeft.y);
            maxX = Math.max(maxX, topRight.x);
            maxY = Math.max(maxY, topRight.y);
        }

        int panelWidth = Math.round(maxX - minX + MENU_PANEL_PADDING_X * 2f);
        int panelHeight = Math.round(maxY - minY + MENU_PANEL_PADDING_Y * 2f);
        float buttonsCenterX = (minX + maxX) * 0.5f;
        float buttonsCenterY = (minY + maxY) * 0.5f;
        int panelX = Math.round(buttonsCenterX - panelWidth * 0.5f);
        int panelY = Math.round(buttonsCenterY - panelHeight * 0.5f);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        Color panelColor = NinjaPalette.BACKGROUND;
        shapeRenderer.setColor(panelColor.r, panelColor.g, panelColor.b, 0.58f);
        shapeRenderer.rect(panelX, panelY, panelWidth, panelHeight);
        shapeRenderer.setColor(NinjaPalette.TEXT);
        int border = Math.round(MENU_PANEL_BORDER_SIZE);
        shapeRenderer.rect(panelX, panelY, panelWidth, border);
        shapeRenderer.rect(panelX, panelY + panelHeight - border, panelWidth, border);
        shapeRenderer.rect(panelX, panelY + border, border, panelHeight - border * 2f);
        shapeRenderer.rect(panelX + panelWidth - border, panelY + border,
                border, panelHeight - border * 2f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }
}
