package br.edu.ufersa.ninja.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.badlogic.gdx.math.MathUtils;

import br.edu.ufersa.ninja.audio.AudioManager;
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
import br.edu.ufersa.ninja.input.ControllerVibration;
import br.edu.ufersa.ninja.input.GameInput;
import br.edu.ufersa.ninja.input.InputBindings;
import br.edu.ufersa.ninja.scores.CoinHistory;
import br.edu.ufersa.ninja.scores.CoinRecord;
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
    private static final int COIN_POINTS = 5;
    private static final float ENEMY_SCORE_FEEDBACK_DURATION = 1f;
    private static final float DISTANCE_MILESTONE_INTERVAL = 1000f;
    private static final float DISTANCE_MILESTONE_FLASH_DURATION = 1f;
    private static final float DEATH_PAUSE_DURATION = 0.4f;
    private static final float DEATH_TRANSITION_DURATION = 0.85f;
    private static final float DEATH_CONFIRM_DELAY = 0.25f;
    private static final float HUD_BAG_ICON_STEP = 18f;
    private static final float HUD_HEART_STEP = 18f;
    private static final float PANEL_BORDER_SIZE = 1f;

    private SpriteBatch batch;
    private ParallaxBackground parallaxBackground;
    private Viewport viewport;
    private Player player;
    private WorldGenerator mapGenerator;
    private Mapper mapper;
    private float worldSpeed;
    private float elapsedRunTime;
    private float distanceTravelled;
    private int enemiesDefeated;
    private int finalScore;
    private int finalCoinsCollected;
    private MyList<Entity> colliders;
    private ShapeRenderer shapeRenderer;
    private BitmapFont hudFont;
    private BitmapFont recordTitleFont;
    private final GlyphLayout hudTextLayout = new GlyphLayout();
    private Game game;
    private boolean disposed;
    private float damageFlashTimer;
    private float jutsuFlashTimer;
    private float screenShakeTimer;
    private float cameraShakeX;
    private float cameraShakeY;
    private boolean isGameOver;
    private boolean paused;
    private float deathDelayTimer;
    private boolean deathSummaryConfirmed;
    private boolean deathConfirmArmed;
    private boolean isTransitioningToMenu;
    private boolean registerNameOpen;
    private boolean registerInputArmed;
    private boolean recordSaved;
    private int topSevenScoreRank;
    private int topSevenCoinsRank;
    private int enemyScoreFeedback;
    private float enemyScoreFeedbackTimer;
    private float distanceMilestoneFlashTimer;
    private int nextDistanceMilestone = 1;
    private final StringBuilder recordName = new StringBuilder();
    private final Vector2 inputCoordinates = new Vector2();
    private InputAdapter recordNameInput;

    public GameScreen(Game game) {
        this(game, 0f);
    }

    GameScreen(Game game, float initialParallaxDistance) {
        batch = new SpriteBatch();
        viewport = new FitViewport(320, 180);
        parallaxBackground = new ParallaxBackground(
                viewport.getWorldWidth(), viewport.getWorldHeight(), initialParallaxDistance);
        player = new Player(48, 48, 16, 16);
        updatePlayerHorizontalBounds();
        mapGenerator = new WorldGenerator(8, 7);
        mapper = new Mapper(mapGenerator);
        worldSpeed = BASE_WORLD_SPEED;
        colliders = new MyList<>();
        colliders.add(player);
        player.setDamageListener(this::triggerDamageFeedback);
        player.setDashListener(this::triggerJutsuFeedback);
        shapeRenderer = new ShapeRenderer();
        hudFont = PixelFontFactory.create(8);
        recordTitleFont = PixelFontFactory.create(8);
        recordNameInput = new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (isGameOver && registerNameOpen) {
                    if (keycode == InputBindings.KEY_NAME_BACKSPACE && registerInputArmed) {
                        if (recordName.length() > 0) {
                            recordName.deleteCharAt(recordName.length() - 1);
                        }
                    } else if (isRecordSaveKey(keycode) && registerInputArmed) {
                        saveRegisteredScore();
                    } else if (keycode == InputBindings.KEY_CANCEL && registerInputArmed) {
                        cancelNameRegistration();
                    }
                    return true;
                }
                if (isGameOver && !deathSummaryConfirmed) {
                    if (isRecordSaveKey(keycode)) {
                        if (deathConfirmArmed) {
                            if (isTopSevenEligible() && !recordSaved) {
                                openNameRegistration();
                            } else {
                                confirmDeathSummary();
                            }
                        }
                        return true;
                    }
                    if (keycode == InputBindings.KEY_CANCEL) {
                        if (deathConfirmArmed) {
                            confirmDeathSummary();
                        }
                        return true;
                    }
                }
                return false;
            }

            @Override
            public boolean keyTyped(char character) {
                if (!registerNameOpen || !registerInputArmed) {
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

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (isGameOver && button == Input.Buttons.LEFT) {
                    if (registerNameOpen) {
                        viewport.unproject(inputCoordinates.set(screenX, screenY));
                        if (registerInputArmed && isInsideRegisterButton(inputCoordinates.x,
                                inputCoordinates.y, true)) {
                            saveRegisteredScore();
                        } else if (registerInputArmed && isInsideRegisterButton(inputCoordinates.x,
                                inputCoordinates.y, false)) {
                            cancelNameRegistration();
                        }
                        return true;
                    }
                    if (!deathSummaryConfirmed) {
                        if (deathConfirmArmed) {
                            confirmDeathSummary();
                        }
                        return true;
                    }
                }
                return false;
            }
        };
        mapper.ensureChunksAhead(viewport.getWorldWidth());
        this.game = game;
    }

    @Override
    public void show() {
        AudioManager.playMusic(AudioManager.MusicTrack.GAME);
        if (Gdx.input != null) {
            Gdx.input.setInputProcessor(recordNameInput);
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
        if (!isGameOver && GameInput.consumeJustPressed(InputBindings.PAUSE)) {
            togglePause();
        }
        if (!paused) {
            updateDamageFeedback(delta);
            enemyScoreFeedbackTimer = Math.max(0f, enemyScoreFeedbackTimer - Math.max(0f, delta));
            distanceMilestoneFlashTimer = Math.max(
                    0f,
                    distanceMilestoneFlashTimer - Math.max(0f, delta));
        }
        if (!paused && !isGameOver) {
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

        ScreenUtils.clear(
                NinjaPalette.BACKGROUND.r,
                NinjaPalette.BACKGROUND.g,
                NinjaPalette.BACKGROUND.b,
                1f);
        viewport.apply();
        float scrollDistance = 0f;
        if (!isGameOver && !paused) {
            float frameDelta = Math.max(0f, delta);
            elapsedRunTime += frameDelta;
            worldSpeed = Math.min(
                    MAX_WORLD_SPEED,
                    BASE_WORLD_SPEED + WORLD_SPEED_ACCELERATION * elapsedRunTime);
            float currentWorldSpeed = worldSpeed
                    + (player.isJutsuDashActive() ? JUTSU_SCROLL_BOOST : 0f);
            scrollDistance = frameDelta * currentWorldSpeed;
            distanceTravelled += scrollDistance;
            while (distanceTravelled >= nextDistanceMilestone * DISTANCE_MILESTONE_INTERVAL) {
                nextDistanceMilestone++;
                distanceMilestoneFlashTimer = DISTANCE_MILESTONE_FLASH_DURATION;
                AudioManager.playDistanceMilestone();
            }
            mapper.incrementWorldOffsetX(scrollDistance, colliders);
            mapper.ensureChunksAhead(viewport.getWorldWidth());
        }
        parallaxBackground.update(scrollDistance);

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        parallaxBackground.renderDistantLayers(batch, viewport);
        parallaxBackground.renderLayerBehindGround(batch, viewport);
        mapper.drawChunk(batch, colliders, !isGameOver && !paused, paused ? 0f : delta);
        if (!isGameOver && !paused) {
            mapper.removeOffscreenFloors(colliders);
        }
        player.render(batch);
        for (int i = 0; i < colliders.size(); i++) {
            Entity entity = colliders.get(i);
            if (entity instanceof Sword) {
                ((Sword) entity).render(batch);
            }
        }
        float hudLeft = viewport.getCamera().position.x - viewport.getWorldWidth() * 0.5f + 5f;
        float hudTop = viewport.getCamera().position.y + viewport.getWorldHeight() * 0.5f - 5f;

        for (int i = 0; i < player.getMaxLives(); i++) {
            int heartTile = i < player.getLives() ? 40 : 41;
            TextureRegion heartRegion = ChunkToTile.getTile(heartTile);
            int heartX = Math.round(hudLeft + i * HUD_HEART_STEP);
            int heartY = Math.round(hudTop - heartRegion.getRegionHeight());
            batch.draw(
                    heartRegion,
                    heartX,
                    heartY,
                    heartRegion.getRegionWidth(),
                    heartRegion.getRegionHeight());
        }

        String coinCount = String.valueOf(player.getCoinsCollected());
        hudTextLayout.setText(hudFont, coinCount);
        float hudRight = viewport.getCamera().position.x + viewport.getWorldWidth() * 0.5f - 8f;
        TextureRegion coinHudRegion = ChunkToTile.getTile(42);
        int coinIconX = Math.round(hudRight - coinHudRegion.getRegionWidth());
        int coinIconY = Math.round(hudTop - coinHudRegion.getRegionHeight());
        float coinCountX = coinIconX - 3f - hudTextLayout.width;
        hudFont.draw(batch, coinCount, coinCountX,
                coinIconY + (coinHudRegion.getRegionHeight() + hudTextLayout.height) * 0.5f);
        batch.draw(
                coinHudRegion,
                coinIconX,
                coinIconY,
                coinHudRegion.getRegionWidth(),
                coinHudRegion.getRegionHeight());

        String distanceValue = String.valueOf(Math.round(distanceTravelled));
        String distancePrefix = "DIST: ";
        hudTextLayout.setText(hudFont, distancePrefix);
        float distancePrefixWidth = hudTextLayout.width;
        hudTextLayout.setText(hudFont, distancePrefix + distanceValue);
        float distanceX = hudRight - hudTextLayout.width;
        hudFont.draw(batch, distancePrefix, distanceX, coinIconY - 5f);
        boolean showDistanceValue = distanceMilestoneFlashTimer <= 0f
                || (int) (distanceMilestoneFlashTimer * 8f) % 2 == 0;
        if (showDistanceValue) {
            hudFont.draw(batch, distanceValue, distanceX + distancePrefixWidth, coinIconY - 5f);
        }

        MyList<Item> bagItems = player.bag.getItems();
        int bagY = coinIconY - coinHudRegion.getRegionHeight() - 3;
        for (int position = 0; position < bagItems.size(); position++) {
            int itemIndex = bagItems.size() - 1 - position;
            Item item = bagItems.get(itemIndex);
            boolean isTopItem = itemIndex == bagItems.size() - 1;
            int tile = isTopItem ? getPickupTile(item) : getStoredItemTile(item);
            int iconX = Math.round(hudLeft);
            int iconYInBag = Math.round(bagY - position * HUD_BAG_ICON_STEP);
            TextureRegion region = ChunkToTile.getTile(tile);
            batch.draw(
                    region,
                    iconX,
                    iconYInBag,
                    region.getRegionWidth(),
                    region.getRegionHeight());
        }
        if (enemyScoreFeedbackTimer > 0f) {
            hudTextLayout.setText(hudFont, "+" + enemyScoreFeedback);
            float feedbackX = viewport.getCamera().position.x - hudTextLayout.width * 0.5f;
            float feedbackY = coinIconY - 28f
                    + (ENEMY_SCORE_FEEDBACK_DURATION - enemyScoreFeedbackTimer) * 12f;
            hudFont.draw(batch, "+" + enemyScoreFeedback, feedbackX, feedbackY);
        }
        batch.end();
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        //player.render(shapeRenderer);
        // for (int i = 0; i < colliders.size(); i++) {
        //     Entity entity = colliders.get(i);
        //     if (entity instanceof Sword && entity.hitbox != null) {
        //         ((Sword) entity).render(shapeRenderer);
        //     }
        // }
        shapeRenderer.end();
        renderDamageFlash();
        renderJutsuFlash();

        if (paused) {
            renderPauseOverlay();
        } else if (isGameOver) {
            if (registerNameOpen) {
                if (!registerInputArmed && deathConfirmationInputsReleased()) {
                    registerInputArmed = true;
                }
                if (registerInputArmed
                        && (GameInput.consumeJustPressed(InputBindings.RECORD_SAVE)
                                || GameInput.consumeJustPressed(InputBindings.CONTROLLER_START)
                                || GameInput.consumeJustPressed(InputBindings.CANCEL))) {
                    if (GameInput.isDown(InputBindings.CANCEL)) {
                        cancelNameRegistration();
                    } else {
                        saveRegisteredScore();
                    }
                }
                renderRegisterNameModal();
            } else if (!deathSummaryConfirmed) {
                deathDelayTimer += Math.max(0f, delta);
                if (!deathConfirmArmed
                        && deathDelayTimer >= DEATH_CONFIRM_DELAY
                        && deathConfirmationInputsReleased()) {
                    deathConfirmArmed = true;
                }
                if (deathConfirmArmed && isTopSevenEligible() && !recordSaved) {
                    if (consumeDeathRegistration()) {
                        openNameRegistration();
                    } else if (consumeDeathExit()) {
                        confirmDeathSummary();
                    }
                } else if (deathConfirmArmed && consumeDeathExit()) {
                    confirmDeathSummary();
                }
                if (registerNameOpen) {
                    renderRegisterNameModal();
                } else {
                    renderGameOverSummary();
                }
            } else {
                deathDelayTimer += Math.max(0f, delta);
                renderNinjaDeathTransition();
                if (isTransitioningToMenu
                        && deathDelayTimer >= DEATH_PAUSE_DURATION + DEATH_TRANSITION_DURATION) {
                    game.setScreen(new MenuScreen(game));
                }
            }
        }
    }

    private void beginGameOver() {
        if (isGameOver) {
            return;
        }
        isGameOver = true;
        AudioManager.stopMusic();
        AudioManager.playEffect(AudioManager.Effect.GAME_OVER);
        ControllerVibration.request(ControllerVibration.Event.GAME_OVER);
        deathDelayTimer = 0f;
        worldSpeed = 0f;
        finalCoinsCollected = player.getCoinsCollected();
        finalScore = calculateScore();
        topSevenScoreRank = ScoreHistory.getTopSevenPlacement(finalScore, finalCoinsCollected);
        topSevenCoinsRank = CoinHistory.getTopSevenPlacement(finalCoinsCollected);
        if (isTopSevenEligible()) {
            AudioManager.playEffect(AudioManager.Effect.NEW_RECORD);
        }
        if (Gdx.input != null) {
            Gdx.input.setOnscreenKeyboardVisible(false);
            Gdx.input.setInputProcessor(recordNameInput);
        }
        player.setDamageListener(null);
        player.setDashListener(null);
    }

    private boolean deathConfirmationInputsReleased() {
        return (Gdx.input == null
                || !Gdx.input.isButtonPressed(Input.Buttons.LEFT))
                && !GameInput.isDown(InputBindings.CONFIRM)
                && !GameInput.isDown(InputBindings.CANCEL)
                && !GameInput.isDown(InputBindings.PAUSE);
    }

    private void confirmDeathSummary() {
        if (!isGameOver || deathSummaryConfirmed || !deathConfirmArmed) {
            return;
        }
        AudioManager.playEffect(AudioManager.Effect.UI_CONFIRM);
        deathSummaryConfirmed = true;
        deathConfirmArmed = false;
        deathDelayTimer = 0f;
        isTransitioningToMenu = true;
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
                enemyScoreFeedback = ENEMY_DEFEAT_POINTS;
                enemyScoreFeedbackTimer = ENEMY_SCORE_FEEDBACK_DURATION;
            }
        }
    }

    private static final int MAX_RECORD_NAME_LENGTH = 20;
    private static final float REGISTER_PANEL_WIDTH = 232f;
    private static final float REGISTER_PANEL_HEIGHT = 112f;
    private static final float REGISTER_BUTTON_WIDTH = 76f;
    private static final float REGISTER_BUTTON_HEIGHT = 18f;
    private static final float REGISTER_BUTTON_GAP = 16f;

    private void openNameRegistration() {
        if (!isTopSevenEligible() || recordSaved || registerNameOpen) {
            return;
        }
        registerNameOpen = true;
        registerInputArmed = false;
        deathConfirmArmed = false;
        recordName.setLength(0);
        if (Gdx.input != null) {
            Gdx.input.setOnscreenKeyboardVisible(true);
        }
    }

    private void cancelNameRegistration() {
        if (!registerNameOpen) {
            return;
        }
        registerNameOpen = false;
        registerInputArmed = false;
        deathConfirmArmed = false;
        deathDelayTimer = 0f;
        if (Gdx.input != null) {
            Gdx.input.setOnscreenKeyboardVisible(false);
        }
    }

    private void saveRegisteredScore() {
        if (!registerNameOpen || !registerInputArmed || recordSaved) {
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
                finalCoinsCollected));
        CoinHistory.save(new CoinRecord(name, finalCoinsCollected));
        AudioManager.playEffect(AudioManager.Effect.UI_CONFIRM);
        recordSaved = true;
        registerNameOpen = false;
        registerInputArmed = false;
        deathConfirmArmed = false;
        deathDelayTimer = 0f;
        if (Gdx.input != null) {
            Gdx.input.setOnscreenKeyboardVisible(false);
        }
    }

    private void renderRegisterNameModal() {
        float centerX = viewport.getCamera().position.x;
        float centerY = viewport.getCamera().position.y;
        float panelWidth = REGISTER_PANEL_WIDTH;
        float panelHeight = REGISTER_PANEL_HEIGHT;
        float panelX = Math.round(centerX - panelWidth * 0.5f);
        float panelY = Math.round(centerY - panelHeight * 0.5f);
        renderPanel(panelX, panelY, panelWidth, panelHeight);

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        recordTitleFont.draw(batch, "REGISTER RUN",
                panelX + 14f, panelY + panelHeight - 10f);
        hudFont.draw(batch, "SCORE: " + finalScore + "  COINS: " + finalCoinsCollected,
                panelX + 14f, panelY + panelHeight - 26f);
        hudFont.draw(batch, getRankSummaryText(), panelX + 14f, panelY + panelHeight - 41f);
        hudFont.draw(batch, "NAME (MAX 20):", panelX + 14f, panelY + panelHeight - 56f);
        String visibleName = recordName.length() == 0 ? "_" : recordName + "_";
        hudFont.draw(batch, visibleName, panelX + 14f, panelY + panelHeight - 71f);
        hudFont.draw(batch, "ENTER/A/START SAVE   ESC/B CANCEL", panelX + 14f, panelY + 31f);
        batch.end();

        float buttonsY = Math.round(panelY + 8f);
        float saveX = Math.round(centerX - REGISTER_BUTTON_GAP * 0.5f - REGISTER_BUTTON_WIDTH);
        float cancelX = Math.round(centerX + REGISTER_BUTTON_GAP * 0.5f);
        renderPanel(saveX, buttonsY, REGISTER_BUTTON_WIDTH, REGISTER_BUTTON_HEIGHT);
        renderPanel(cancelX, buttonsY, REGISTER_BUTTON_WIDTH, REGISTER_BUTTON_HEIGHT);
        batch.begin();
        drawCenteredButtonText("SAVE", saveX, buttonsY);
        drawCenteredButtonText("CANCEL", cancelX, buttonsY);
        batch.end();
    }

    private void renderGameOverSummary() {
        float panelWidth = Math.min(viewport.getWorldWidth() - 32f, 256f);
        float panelHeight = 112f;
        float panelX = Math.round(viewport.getCamera().position.x - panelWidth * 0.5f);
        float panelY = Math.round(viewport.getCamera().position.y - panelHeight * 0.5f);
        renderPanel(panelX, panelY, panelWidth, panelHeight);

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        hudFont.draw(batch, "SCORE: " + finalScore, panelX + 12f, panelY + panelHeight - 14f);
        hudFont.draw(batch, "COINS: " + finalCoinsCollected, panelX + 12f, panelY + panelHeight - 28f);
        hudFont.draw(batch, "DISTANCE: " + Math.round(distanceTravelled),
                panelX + 12f, panelY + panelHeight - 42f);
        hudFont.draw(batch, "ENEMIES: " + enemiesDefeated,
                panelX + 12f, panelY + panelHeight - 56f);
        if (isTopSevenEligible()) {
            hudFont.draw(batch, getRankSummaryText(),
                    panelX + 12f, panelY + panelHeight - 70f);
            hudFont.draw(batch,
                    recordSaved ? "SAVED | ESC/B: EXIT" : "ENTER: REGISTER | ESC/B: EXIT",
                    panelX + 12f, panelY + 25f);
        } else {
            hudFont.draw(batch, "ENTER/ESC/B: CONTINUE", panelX + 12f, panelY + 25f);
        }
        hudTextLayout.setText(hudFont, "CLICK TO CONTINUE");
        hudFont.draw(batch, "CLICK TO CONTINUE",
                panelX + (panelWidth - hudTextLayout.width) * 0.5f,
                panelY + 10f);
        batch.end();
    }

    private boolean isTopSevenEligible() {
        return topSevenScoreRank > 0 || topSevenCoinsRank > 0;
    }

    private String getRankSummaryText() {
        if (topSevenScoreRank > 0 && topSevenCoinsRank > 0) {
            return "SCORE #" + topSevenScoreRank + " | COINS #" + topSevenCoinsRank;
        }
        if (topSevenScoreRank > 0) {
            return "SCORE RANK: #" + topSevenScoreRank;
        }
        if (topSevenCoinsRank > 0) {
            return "COINS RANK: #" + topSevenCoinsRank;
        }
        return "";
    }

    private void renderPanel(float x, float y, float width, float height) {
        float panelX = Math.round(x);
        float panelY = Math.round(y);
        float panelWidth = Math.round(width);
        float panelHeight = Math.round(height);
        float border = PANEL_BORDER_SIZE;
        Color panelColor = NinjaPalette.BACKGROUND;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(NinjaPalette.TEXT);
        shapeRenderer.rect(panelX, panelY, panelWidth, panelHeight);
        shapeRenderer.setColor(panelColor.r, panelColor.g, panelColor.b, 0.94f);
        shapeRenderer.rect(
                panelX + border,
                panelY + border,
                panelWidth - border * 2f,
                panelHeight - border * 2f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        shapeRenderer.setColor(Color.WHITE);
    }

    private boolean consumeDeathRegistration() {
        return GameInput.consumeJustPressed(InputBindings.CONFIRM)
                || GameInput.consumeJustPressed(InputBindings.CONTROLLER_START);
    }

    private boolean consumeDeathExit() {
        return GameInput.consumeJustPressed(InputBindings.CANCEL)
                || GameInput.consumeJustPressed(InputBindings.CONTROLLER_START)
                || GameInput.consumeJustPressed(InputBindings.CONFIRM);
    }

    private boolean isRecordSaveKey(int keycode) {
        return keycode == InputBindings.KEY_CONFIRM
                || keycode == InputBindings.KEY_CONFIRM_ALT;
    }

    private boolean isInsideRegisterButton(float x, float y, boolean saveButton) {
        float centerX = viewport.getCamera().position.x;
        float panelY = Math.round(viewport.getCamera().position.y - REGISTER_PANEL_HEIGHT * 0.5f);
        float buttonY = Math.round(panelY + 8f);
        float buttonX = saveButton
                ? Math.round(centerX - REGISTER_BUTTON_GAP * 0.5f - REGISTER_BUTTON_WIDTH)
                : Math.round(centerX + REGISTER_BUTTON_GAP * 0.5f);
        return x >= buttonX && x <= buttonX + REGISTER_BUTTON_WIDTH
                && y >= buttonY && y <= buttonY + REGISTER_BUTTON_HEIGHT;
    }

    private void drawCenteredButtonText(String text, float buttonX, float buttonY) {
        hudTextLayout.setText(hudFont, text);
        hudFont.draw(batch, text,
                buttonX + (REGISTER_BUTTON_WIDTH - hudTextLayout.width) * 0.5f,
                buttonY + (REGISTER_BUTTON_HEIGHT + hudTextLayout.height) * 0.5f);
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

        shapeRenderer.setColor(NinjaPalette.BACKGROUND);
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
        updatePlayerHorizontalBounds();
    }

    private void updatePlayerHorizontalBounds() {
        if (player != null && viewport != null) {
            player.setHorizontalBounds(0f, viewport.getWorldWidth());
        }
    }

    private void renderPauseOverlay() {
        float panelWidth = 208f;
        float panelHeight = 68f;
        float panelX = Math.round(viewport.getCamera().position.x - panelWidth * 0.5f);
        float panelY = Math.round(viewport.getCamera().position.y - panelHeight * 0.5f);
        renderPanel(panelX, panelY, panelWidth, panelHeight);

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        recordTitleFont.draw(batch, "PAUSADO", panelX + 48f, panelY + panelHeight - 12f);
        hudFont.draw(batch, "P / ESC: CONTINUAR", panelX + 40f, panelY + 27f);
        batch.end();
    }

    private void triggerDamageFeedback() {
        damageFlashTimer = DAMAGE_FLASH_DURATION;
        screenShakeTimer = SCREEN_SHAKE_DURATION;
    }

    private void togglePause() {
        paused = !paused;
        if (paused) {
            AudioManager.pauseMusic();
        } else {
            AudioManager.resumeMusic();
        }
        AudioManager.playEffect(AudioManager.Effect.UI_CONFIRM);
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
        if (parallaxBackground != null) {
            parallaxBackground.dispose();
            parallaxBackground = null;
        }
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
        if (hudFont != null) {
            hudFont.dispose();
            hudFont = null;
        }
        if (recordTitleFont != null) {
            recordTitleFont.dispose();
            recordTitleFont = null;
        }
    }
}
