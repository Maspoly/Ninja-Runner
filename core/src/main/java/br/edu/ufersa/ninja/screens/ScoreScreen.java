package br.edu.ufersa.ninja.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import br.edu.ufersa.ninja.audio.AudioManager;
import br.edu.ufersa.ninja.input.GameInput;
import br.edu.ufersa.ninja.input.InputBindings;
import br.edu.ufersa.ninja.scores.CoinHistory;
import br.edu.ufersa.ninja.scores.CoinRecord;
import br.edu.ufersa.ninja.scores.ScoreHistory;
import br.edu.ufersa.ninja.scores.ScoreRecord;

public class ScoreScreen extends ScreenAdapter {
    private static final int MAX_VISIBLE_RECORDS = 7;

    private final Game game;
    private final Stage stage;
    private final Skin skin;
    private final FitViewport viewport;
    private final SpriteBatch batch;
    private final BitmapFont titleFont;
    private final BitmapFont bodyFont;
    private final ScoreRecord[] records;
    private final CoinRecord[] coinRecords;
    private InputMultiplexer inputMultiplexer;
    private boolean disposed;
    private boolean returningToMenu;

    public ScoreScreen(Game game) {
        this.viewport = new FitViewport(320, 180);
        this.game = game;
        this.stage = new Stage(viewport);
        this.skin = new Skin(Gdx.files.internal("ui/buttons/button.json"));
        this.batch = new SpriteBatch();
        this.titleFont = PixelFontFactory.create(8);
        this.bodyFont = PixelFontFactory.create(8);
        this.records = ScoreHistory.load();
        this.coinRecords = CoinHistory.load();

        createMenu();
    }

    public void createMenu() {
        Table table = new Table();
        table.setFillParent(true);
        Button exitButton = new Button(skin, "exit");
        table.bottom().right().padRight(12).padBottom(12);

        exitButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (exitButton.isPressed()) {
                    returnToMenu();
                }
            }
        });

        table.add(exitButton);
        stage.addActor(table);
    }

    @Override
    public void show() {
        AudioManager.playMusic(AudioManager.MusicTrack.MENU);
        if (!disposed && Gdx.input != null) {
            inputMultiplexer = new InputMultiplexer(new InputAdapter(), stage);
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

        if (GameInput.consumeJustPressed(InputBindings.CONFIRM)
                || GameInput.consumeJustPressed(InputBindings.CANCEL)) {
            returnToMenu();
            return;
        }
        stage.act(delta);
        stage.draw();

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        titleFont.draw(batch, "HIGH SCORE", 12f, 160f);
        titleFont.draw(batch, "COINS", 170f, 160f);
        if (records.length == 0) {
            bodyFont.draw(batch, "NO SCORES", 12f, 140f);
        } else {
            int visibleRecords = Math.min(records.length, MAX_VISIBLE_RECORDS);
            for (int i = 0; i < visibleRecords; i++) {
                ScoreRecord record = records[i];
                String row = (i + 1) + ". " + shortName(record.playerName) + " " + record.score;
                bodyFont.draw(batch, row, 12f, 140f - i * 16f);
            }
        }
        if (coinRecords.length == 0) {
            bodyFont.draw(batch, "NO COINS", 170f, 140f);
        } else {
            int visibleRecords = Math.min(coinRecords.length, MAX_VISIBLE_RECORDS);
            for (int i = 0; i < visibleRecords; i++) {
                CoinRecord record = coinRecords[i];
                String row = (i + 1) + ". " + shortName(record.playerName) + " " + record.coinsCollected;
                bodyFont.draw(batch, row, 170f, 140f - i * 16f);
            }
        }
        batch.end();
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
        stage.dispose();
        skin.dispose();
        batch.dispose();
        titleFont.dispose();
        bodyFont.dispose();
    }

    private void detachInputProcessor() {
        if (Gdx.input != null && Gdx.input.getInputProcessor() == inputMultiplexer) {
            Gdx.input.setInputProcessor(null);
        }
        inputMultiplexer = null;
    }

    private void returnToMenu() {
        if (!disposed && !returningToMenu) {
            returningToMenu = true;
            AudioManager.playEffect(AudioManager.Effect.UI_CONFIRM);
            game.setScreen(new MenuScreen(game));
        }
    }

    private String shortName(String name) {
        return name.length() <= 5 ? name : name.substring(0, 5);
    }

}
