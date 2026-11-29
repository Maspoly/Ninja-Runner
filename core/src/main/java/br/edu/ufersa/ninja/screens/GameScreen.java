package br.edu.ufersa.ninja.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.badlogic.gdx.math.MathUtils;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.Player;
import br.edu.ufersa.ninja.entities.MyList.MyList;
import br.edu.ufersa.ninja.entities.objects.Enemy;
import br.edu.ufersa.ninja.entities.objects.Floor;
import br.edu.ufersa.ninja.entities.objects.Heart;
import br.edu.ufersa.ninja.entities.objects.Item;
import br.edu.ufersa.ninja.entities.objects.Jutsu;
import br.edu.ufersa.ninja.entities.objects.Shield;
import br.edu.ufersa.ninja.entities.objects.Sword;
import br.edu.ufersa.ninja.scores.ScoreHistory;
import br.edu.ufersa.ninja.scores.ScoreRecord;
import br.edu.ufersa.ninja.world.ChunkToTile;
import br.edu.ufersa.ninja.world.Mapper;
import br.edu.ufersa.ninja.world.WorldGenerator;

public class GameScreen extends ScreenAdapter {
    private static final float DAMAGE_FLASH_DURATION = 0.3f;
    private static final float JUTSU_FLASH_DURATION = 0.32f;
    private static final float SCREEN_SHAKE_DURATION = 0.2f;
    private static final float SCREEN_SHAKE_STRENGTH = 3f;
    private static final float JUTSU_SCROLL_BOOST = 620f;
    private static final float BASE_WORLD_SPEED = 100f;
    private static final float WORLD_SPEED_ACCELERATION = 0.4f;
    private static final float MAX_WORLD_SPEED = 150f;
    private static final int DISTANCE_POINTS_PER_10_UNITS = 1;
    private static final int ENEMY_DEFEAT_POINTS = 100;
    private static final int COIN_POINTS = 25;
    private static final float DEATH_PAUSE_DURATION = 0.4f;
    private static final float DEATH_TRANSITION_DURATION = 0.85f;
    private static final float HUD_ICON_SIZE = 14f;
    private static final float HUD_ICON_SPACING = 0f;
    private static final float HUD_BAG_ICON_SIZE = 12f;
    private static final float HUD_BAG_ICON_STEP = 14f;
    private static final float HUD_HEART_STEP = 11f;
    private static final float HUD_COIN_FONT_SCALE = 0.65f;

    private SpriteBatch batch;
    private Texture background;
    private Viewport viewport;
    private Player player;
    private WorldGenerator mapGenerator;
    private Mapper mapper;
    private float worldSpeed;
    private float elapsedRunTime;
    private float distanceTravelled;
    private int enemiesDefeated;
    private int finalScore;
    private MyList<Entity> colliders;
    private ShapeRenderer shapeRenderer;
    private BitmapFont hudFont;
    private final GlyphLayout hudTextLayout = new GlyphLayout();
    private Game game;
    private boolean disposed;
    private float damageFlashTimer;
    private float jutsuFlashTimer;
    private float screenShakeTimer;
    private float cameraShakeX;
    private float cameraShakeY;
    private boolean isGameOver;
    private float deathDelayTimer;
    private boolean isTransitioningToMenu;
    private boolean scoreSubmissionComplete;
    private boolean newRecord;
    private final StringBuilder recordName = new StringBuilder();
    private InputAdapter recordNameInput;

    public GameScreen(Game game) {
        batch = new SpriteBatch();
        background = new Texture("background/viewporttest.png");
        viewport = new FitViewport(320, 180);
        player = new Player(48, 48, 16, 16);
        mapGenerator = new WorldGenerator(8, 7);
        mapper = new Mapper(mapGenerator);
        worldSpeed = BASE_WORLD_SPEED;
        colliders = new MyList<>();
        colliders.add(player);
        player.setDamageListener(this::triggerDamageFeedback);
        player.setDashListener(this::triggerJutsuFeedback);
        shapeRenderer = new ShapeRenderer();
        hudFont = new BitmapFont();
        hudFont.getRegion().getTexture().setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        recordNameInput = new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (!newRecord || scoreSubmissionComplete) {
                    return false;
                }
                if (keycode == Input.Keys.BACKSPACE) {
                    if (recordName.length() > 0) {
                        recordName.deleteCharAt(recordName.length() - 1);
                    }
                    return true;
                }
                if (keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER) {
                    saveRecordName();
                    return true;
                }
                if (keycode == Input.Keys.ESCAPE) {
                    recordName.setLength(0);
                    saveRecordName();
                    return true;
                }
                return false;
            }

            @Override
            public boolean keyTyped(char character) {
                if (!newRecord || scoreSubmissionComplete) {
                    return false;
                }
                if (Character.isLetterOrDigit(character) || character == ' ') {
                    if (recordName.length() < MAX_RECORD_NAME_LENGTH
                            && (character != ' ' || recordName.length() == 0
                                    || recordName.charAt(recordName.length() - 1) != ' ')) {
                        recordName.append(character);
                    }
                }
                return true;
            }
        };
        mapper.ensureChunksAhead(viewport.getWorldWidth());
        this.game = game;
    }

    @Override
    public void show() {
        if (Gdx.input != null) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void hide() {
        if (Gdx.input != null) {
            Gdx.input.setOnscreenKeyboardVisible(false);
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void render(float delta) {
        updateDamageFeedback(delta);
        if (!isGameOver) {
            player.update(colliders, delta);
            countDefeatedEnemies();
            if (!player.isAlive() || player.getCurrentPos().y + player.hitbox.box.height <= 0f) {
                beginGameOver();
            } else {
                for (int i = 0; i < colliders.size(); i++) {
                    Entity entity = colliders.get(i);
                    if (!(entity instanceof Floor) && !(entity instanceof Player)) {
                        entity.update(colliders, delta);
                    }
                }
                countDefeatedEnemies();
            }
        }

        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1f);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.draw(background, 0, 0);
        if (!isGameOver) {
            float frameDelta = Math.max(0f, delta);
            elapsedRunTime += frameDelta;
            worldSpeed = Math.min(
                    MAX_WORLD_SPEED,
                    BASE_WORLD_SPEED + WORLD_SPEED_ACCELERATION * elapsedRunTime);
            float currentWorldSpeed = worldSpeed
                    + (player.isJutsuDashActive() ? JUTSU_SCROLL_BOOST : 0f);
            float scrollDistance = frameDelta * currentWorldSpeed;
            distanceTravelled += scrollDistance;
            mapper.incrementWorldOffsetX(scrollDistance, colliders);
            mapper.ensureChunksAhead(viewport.getWorldWidth());
        }
        mapper.drawChunk(batch, colliders, !isGameOver, delta);
        if (!isGameOver) {
            mapper.removeOffscreenFloors(colliders);
        }
        player.render(batch);
        hudFont.setColor(Color.WHITE);
        hudFont.getData().setScale(HUD_COIN_FONT_SCALE);
        float hudLeft = viewport.getCamera().position.x - viewport.getWorldWidth() * 0.5f + 5f;
        float hudTop = viewport.getCamera().position.y + viewport.getWorldHeight() * 0.5f - 5f;
        float iconY = hudTop - HUD_ICON_SIZE;

        for (int i = 0; i < player.getMaxLives(); i++) {
            int heartTile = i < player.getLives() ? 40 : 41;
            float heartX = hudLeft + i * HUD_HEART_STEP;
            batch.draw(ChunkToTile.getTile(heartTile), heartX, iconY, HUD_ICON_SIZE, HUD_ICON_SIZE);
        }

        int currentScore = calculateScore();
        hudFont.draw(batch, "Score: " + currentScore, hudLeft, iconY - 5f);

        String coinCount = String.valueOf(player.getCoinsCollected());
        hudTextLayout.setText(hudFont, coinCount);
        float coinGroupWidth = HUD_ICON_SIZE + HUD_ICON_SPACING + hudTextLayout.width;
        float hudRight = viewport.getCamera().position.x + viewport.getWorldWidth() * 0.5f - 8f;
        float coinCountX = hudRight - coinGroupWidth;
        float coinIconX = coinCountX + hudTextLayout.width + HUD_ICON_SPACING;
        hudFont.draw(batch, coinCount, coinCountX,
                iconY + (HUD_ICON_SIZE + hudTextLayout.height) * 0.5f);
        batch.draw(ChunkToTile.getTile(42), coinIconX, iconY, HUD_ICON_SIZE, HUD_ICON_SIZE);

        MyList<Item> bagItems = player.bag.getItems();
        float bagY = iconY - HUD_BAG_ICON_SIZE - 3f;
        float bagRight = viewport.getCamera().position.x + viewport.getWorldWidth() * 0.5f - 8f;
        for (int position = 0; position < bagItems.size(); position++) {
            int itemIndex = bagItems.size() - 1 - position;
            Item item = bagItems.get(itemIndex);
            boolean isTopItem = itemIndex == bagItems.size() - 1;
            int tile = isTopItem ? getPickupTile(item) : getStoredItemTile(item);
            float iconX = bagRight - HUD_BAG_ICON_SIZE - position * HUD_BAG_ICON_STEP;
            batch.draw(
                    ChunkToTile.getTile(tile),
                    iconX,
                    bagY,
                    HUD_BAG_ICON_SIZE,
                    HUD_BAG_ICON_SIZE);
        }
        hudFont.getData().setScale(1f);
        batch.end();
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        //player.render(shapeRenderer);
        for (int i = 0; i < colliders.size(); i++) {
            Entity entity = colliders.get(i);
            if (entity instanceof Sword && entity.hitbox != null) {
                ((Sword) entity).render(shapeRenderer);
            }
        }
        shapeRenderer.end();
        renderDamageFlash();
        renderJutsuFlash();

        if (isGameOver) {
            deathDelayTimer += Math.max(0f, delta);
            renderNinjaDeathTransition();
            if (newRecord && !scoreSubmissionComplete) {
                renderRecordNamePrompt();
            }
            if (scoreSubmissionComplete
                    && !isTransitioningToMenu
                    && deathDelayTimer >= DEATH_PAUSE_DURATION + DEATH_TRANSITION_DURATION) {
                isTransitioningToMenu = true;
                game.setScreen(new MenuScreen(game));
            }
        }
    }

    private void beginGameOver() {
        if (isGameOver) {
            return;
        }
        isGameOver = true;
        deathDelayTimer = 0f;
        worldSpeed = 0f;
        finalScore = calculateScore();
        if (Gdx.input != null) {
            Gdx.input.setInputProcessor(null);
        }
        submitFinalScore();
        player.setDamageListener(null);
        player.setDashListener(null);
    }

    private int calculateScore() {
        int distancePoints = (int) (distanceTravelled / 10f) * DISTANCE_POINTS_PER_10_UNITS;
        return distancePoints
                + enemiesDefeated * ENEMY_DEFEAT_POINTS
                + player.getCoinsCollected() * COIN_POINTS;
    }

    private void countDefeatedEnemies() {
        for (int i = 0; i < colliders.size(); i++) {
            Entity entity = colliders.get(i);
            if (entity instanceof Enemy && ((Enemy) entity).markScoreCounted()) {
                enemiesDefeated++;
            }
        }
    }

    private void submitFinalScore() {
        int highestScore = ScoreHistory.getHighestScore();
        int finalDistance = Math.round(distanceTravelled);
        int finalEnemiesDefeated = enemiesDefeated;
        int finalCoinsCollected = player.getCoinsCollected();
        newRecord = finalScore > highestScore;

        if (!newRecord || Gdx.input == null) {
            ScoreHistory.save(new ScoreRecord(
                    "Ninja", finalScore, finalDistance, finalEnemiesDefeated, finalCoinsCollected));
            scoreSubmissionComplete = true;
            return;
        }

        recordName.setLength(0);
        Gdx.input.setInputProcessor(recordNameInput);
        Gdx.input.setOnscreenKeyboardVisible(true);
    }

    private static final int MAX_RECORD_NAME_LENGTH = 20;

    private void saveRecordName() {
        if (scoreSubmissionComplete) {
            return;
        }
        String name = recordName.toString().trim();
        if (name.isEmpty()) {
            name = "Ninja";
        }
        ScoreHistory.save(new ScoreRecord(
                name,
                finalScore,
                Math.round(distanceTravelled),
                enemiesDefeated,
                player.getCoinsCollected()));
        scoreSubmissionComplete = true;
        if (Gdx.input != null) {
            Gdx.input.setOnscreenKeyboardVisible(false);
            if (Gdx.input.getInputProcessor() == recordNameInput) {
                Gdx.input.setInputProcessor(null);
            }
        }
    }

    private void renderRecordNamePrompt() {
        float centerX = viewport.getCamera().position.x;
        float centerY = viewport.getCamera().position.y;
        float panelWidth = viewport.getWorldWidth() * 0.72f;
        float panelHeight = 62f;
        float panelX = centerX - panelWidth * 0.5f;
        float panelY = centerY - panelHeight * 0.5f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.025f, 0.025f, 0.04f, 0.94f);
        shapeRenderer.rect(panelX, panelY, panelWidth, panelHeight);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.55f, 0.42f, 0.95f, 1f);
        shapeRenderer.rect(panelX, panelY, panelWidth, panelHeight);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        shapeRenderer.setColor(Color.WHITE);

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        hudFont.setColor(Color.WHITE);
        hudFont.getData().setScale(0.8f);
        hudFont.draw(batch, "NOVO RECORDE!", panelX + 14f, panelY + panelHeight - 13f);
        hudFont.draw(batch, "Score: " + finalScore, panelX + 14f, panelY + panelHeight - 27f);
        String visibleName = recordName.length() == 0 ? "_" : recordName + "_";
        hudFont.draw(batch, visibleName, panelX + 14f, panelY + 25f);
        hudFont.getData().setScale(0.55f);
        hudFont.draw(batch, "Digite seu nome e pressione ENTER (ESC para Ninja)",
                panelX + 14f, panelY + 10f);
        hudFont.getData().setScale(1f);
        batch.end();
    }

    private void renderNinjaDeathTransition() {
        if (deathDelayTimer <= DEATH_PAUSE_DURATION) {
            return;
        }

        float transitionTime = deathDelayTimer - DEATH_PAUSE_DURATION;
        float progress = MathUtils.clamp(transitionTime / DEATH_TRANSITION_DURATION, 0f, 1f);
        float halfWidth = viewport.getWorldWidth() * 0.5f;
        float halfHeight = viewport.getWorldHeight() * 0.5f;
        float left = viewport.getCamera().position.x - halfWidth;
        float right = viewport.getCamera().position.x + halfWidth;
        float bottom = viewport.getCamera().position.y - halfHeight;
        float top = viewport.getCamera().position.y + halfHeight;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        float curtainProgress = MathUtils.clamp(
                (transitionTime - 0.08f) / (DEATH_TRANSITION_DURATION - 0.08f),
                0f, 1f);
        float curtainWidth = halfWidth * Interpolation.smooth.apply(curtainProgress);
        float diagonalOffset = 10f * curtainProgress;
        float topInnerLeft = left + curtainWidth + diagonalOffset;
        float bottomInnerLeft = left + curtainWidth - diagonalOffset;
        float topInnerRight = right - curtainWidth - diagonalOffset;
        float bottomInnerRight = right - curtainWidth + diagonalOffset;

        shapeRenderer.setColor(0.025f, 0.025f, 0.035f, 1f);
        drawQuad(shapeRenderer,
                left, bottom, left, top, topInnerLeft, top, bottomInnerLeft, bottom);
        drawQuad(shapeRenderer,
                bottomInnerRight, bottom, topInnerRight, top, right, top, right, bottom);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawQuad(ShapeRenderer renderer,
            float x1, float y1, float x2, float y2,
            float x3, float y3, float x4, float y4) {
        renderer.triangle(x1, y1, x2, y2, x3, y3);
        renderer.triangle(x1, y1, x3, y3, x4, y4);
    }

    @Override
    public void resize(int width, int height) {
        restoreCameraPosition();
        viewport.update(width, height, true);
    }

    private void triggerDamageFeedback() {
        damageFlashTimer = DAMAGE_FLASH_DURATION;
        screenShakeTimer = SCREEN_SHAKE_DURATION;
    }

    private void triggerJutsuFeedback() {
        jutsuFlashTimer = JUTSU_FLASH_DURATION;
        screenShakeTimer = Math.max(screenShakeTimer, SCREEN_SHAKE_DURATION);
    }

    private void updateDamageFeedback(float delta) {
        float frameDelta = Math.max(0f, delta);
        damageFlashTimer = Math.max(0f, damageFlashTimer - frameDelta);
        jutsuFlashTimer = Math.max(0f, jutsuFlashTimer - frameDelta);
        screenShakeTimer = Math.max(0f, screenShakeTimer - frameDelta);

        restoreCameraPosition();
        if (screenShakeTimer > 0f) {
            float intensity = screenShakeTimer / SCREEN_SHAKE_DURATION;
            cameraShakeX = MathUtils.random(-SCREEN_SHAKE_STRENGTH, SCREEN_SHAKE_STRENGTH) * intensity;
            cameraShakeY = MathUtils.random(-SCREEN_SHAKE_STRENGTH, SCREEN_SHAKE_STRENGTH) * intensity;
            viewport.getCamera().position.add(cameraShakeX, cameraShakeY, 0f);
        }
        viewport.getCamera().update();
    }

    private void restoreCameraPosition() {
        if (viewport == null) {
            return;
        }
        viewport.getCamera().position.sub(cameraShakeX, cameraShakeY, 0f);
        cameraShakeX = 0f;
        cameraShakeY = 0f;
    }

    private void renderDamageFlash() {
        if (damageFlashTimer <= 0f) {
            return;
        }

        float alpha = 0.35f * (damageFlashTimer / DAMAGE_FLASH_DURATION);
        float halfWidth = viewport.getWorldWidth() * 0.5f;
        float halfHeight = viewport.getWorldHeight() * 0.5f;
        float centerX = viewport.getCamera().position.x;
        float centerY = viewport.getCamera().position.y;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(1f, 0f, 0f, alpha);
        shapeRenderer.rect(centerX - halfWidth, centerY - halfHeight,
                viewport.getWorldWidth(), viewport.getWorldHeight());
        shapeRenderer.end();
        shapeRenderer.setColor(Color.WHITE);
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void renderJutsuFlash() {
        if (jutsuFlashTimer <= 0f) {
            return;
        }

        float progress = jutsuFlashTimer / JUTSU_FLASH_DURATION;
        float alpha = 0.26f * progress;
        float halfWidth = viewport.getWorldWidth() * 0.5f;
        float halfHeight = viewport.getWorldHeight() * 0.5f;
        float centerX = viewport.getCamera().position.x;
        float centerY = viewport.getCamera().position.y;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.19f, 0.08f, 0.42f, alpha);
        shapeRenderer.rect(centerX - halfWidth, centerY - halfHeight,
                viewport.getWorldWidth(), viewport.getWorldHeight());
        shapeRenderer.end();
        shapeRenderer.setColor(Color.WHITE);
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private int getPickupTile(Item item) {
        if (item instanceof Shield) {
            return 32;
        }
        if (item instanceof Heart) {
            return 33;
        }
        if (item instanceof Jutsu) {
            return 34;
        }
        return 63;
    }

    private int getStoredItemTile(Item item) {
        if (item instanceof Shield) {
            return 48;
        }
        if (item instanceof Heart) {
            return 49;
        }
        if (item instanceof Jutsu) {
            return 50;
        }
        return 63;
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        restoreCameraPosition();
        damageFlashTimer = 0f;
        jutsuFlashTimer = 0f;
        screenShakeTimer = 0f;
        if (player != null) {
            player.setDamageListener(null);
            player.setDashListener(null);
        }
        if (Gdx.input != null && Gdx.input.getInputProcessor() == recordNameInput) {
            Gdx.input.setInputProcessor(null);
        }
        if (Gdx.input != null) {
            Gdx.input.setOnscreenKeyboardVisible(false);
        }
        if (colliders != null) {
            for (int i = 0; i < colliders.size(); i++) {
                Entity entity = colliders.get(i);
                if (entity != null) {
                    entity.dispose();
                }
            }
        }
        if (batch != null) {
            batch.dispose();
            batch = null;
        }
        if (background != null) {
            background.dispose();
            background = null;
        }
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
        if (hudFont != null) {
            hudFont.dispose();
            hudFont = null;
        }
    }
}
