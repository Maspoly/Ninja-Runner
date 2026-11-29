package br.edu.ufersa.ninja.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import br.edu.ufersa.ninja.scores.ScoreHistory;
import br.edu.ufersa.ninja.scores.ScoreRecord;

public class ScoreScreen extends ScreenAdapter {
    private static final int MAX_VISIBLE_RECORDS = 7;

    private final Game game;
    private final Stage stage;
    private final Skin skin;
    private final FitViewport viewport;
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final ScoreRecord[] records;
    private boolean disposed;

    public ScoreScreen(Game game) {
        this.viewport = new FitViewport(320, 180);
        this.game = game;
        this.stage = new Stage(viewport);
        this.skin = new Skin(Gdx.files.internal("ui/buttons/button.json"));
        this.batch = new SpriteBatch();
        this.font = new BitmapFont();
        this.font.getRegion().getTexture().setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        this.records = ScoreHistory.load();

        createMenu();
    }

    public void createMenu() {
        Table table = new Table();
        table.setFillParent(true);
        Button exitButton = new Button(skin, "exit");
        table.bottom().right().padRight(30).padBottom(60);

        exitButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (exitButton.isPressed()) {
                    game.setScreen(new MenuScreen(game));
                }
            }
        });

        table.add(exitButton).padRight(20);
        stage.addActor(table);
    }

    @Override
    public void show() {
        if (!disposed && Gdx.input != null) {
            Gdx.input.setInputProcessor(stage);
        }
    }

    @Override
    public void hide() {
        detachInputProcessor();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1f);

        stage.act(delta);
        stage.draw();

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        font.setColor(Color.WHITE);
        font.getData().setScale(1f);
        font.draw(batch, "HIGH SCORES", 24f, 160f);
        if (records.length == 0) {
            font.draw(batch, "No scores yet", 24f, 138f);
        } else {
            int visibleRecords = Math.min(records.length, MAX_VISIBLE_RECORDS);
            for (int i = 0; i < visibleRecords; i++) {
                ScoreRecord record = records[i];
                String row = (i + 1) + ". " + record.playerName + "  " + record.score;
                font.draw(batch, row, 24f, 140f - i * 16f);
            }
        }
        font.setColor(Color.WHITE);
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
        font.dispose();
    }

    private void detachInputProcessor() {
        if (Gdx.input != null && Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
    }

}
