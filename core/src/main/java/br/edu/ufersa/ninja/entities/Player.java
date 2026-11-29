
package br.edu.ufersa.ninja.entities;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Animation.PlayMode;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.Color;

import br.edu.ufersa.ninja.audio.AudioManager;
import br.edu.ufersa.ninja.input.ControllerVibration;
import br.edu.ufersa.ninja.input.GameInput;
import br.edu.ufersa.ninja.input.InputBindings;
import br.edu.ufersa.ninja.entities.MyList.MyList;
import br.edu.ufersa.ninja.entities.objects.Heart;
import br.edu.ufersa.ninja.entities.objects.Item;
import br.edu.ufersa.ninja.entities.objects.Coin;
import br.edu.ufersa.ninja.entities.objects.Enemy;
import br.edu.ufersa.ninja.entities.objects.Jutsu;
import br.edu.ufersa.ninja.entities.objects.Platform;
import br.edu.ufersa.ninja.entities.objects.Spike;
import br.edu.ufersa.ninja.entities.objects.Shield;
import br.edu.ufersa.ninja.entities.objects.Sword;

public class Player extends Entity {
    private static final float PLATFORM_SUPPORT_TOLERANCE = 1f;
    private float minHorizontalPosition = Float.NEGATIVE_INFINITY;
    private float maxHorizontalPosition = Float.POSITIVE_INFINITY;

    private MyList<Heart> hearts;
    private float speed = 100.0F;
    private float stateTime;
    private Texture idleSheet;
    private Animation<TextureRegion> idleAnimation;
    private Texture armoredIdleSheet;
    private Animation<TextureRegion> armoredIdleAnimation;

    // Física original do pulo.
    private float velocityY = 0;
    private final float GRAVITY = -700;
    private final float JUMP_SPEED = 245;
    private final float JUMP_FORCE = 250;
    private final float MAX_JUMP_TIME = 0.12f;
    private final float MAX_FALL_SPEED = 420;
    private float jumpTime = 0;
    private boolean jumping = false;
    private boolean invulnerableAirJumpUsed;
    private boolean spaceWasPressed = false;
    private boolean xWasPressed;
    private boolean onGround = true;
    public boolean falling = false;
    public boolean cutscene = false;
    public int coinsCollected = 0;
    public float swordTime = 0.0f;

    // Controle de vida.
    private static final int MAX_LIVES = 3;
    private int lives = MAX_LIVES;

    // Controle de dano e proteção.
    private float shieldTimeRemaining = 0.0f;
    private float shieldBlinkTimer;
    private boolean shieldSpriteVisible = true;
    private float dashTimeRemaining;
    private float dashInvulnerabilityRemaining;
    private float postJutsuInvulnerabilityTimer;
    private boolean dashActiveThisFrame;
    private int facingDirection = 1;
    private static final float DASH_DURATION = 0.54f;
    private static final float JUTSU_VERTICAL_IMPULSE = 130f;
    private static final float POST_JUTSU_INVULNERABILITY_DURATION = 1.0f;
    private static final float SHIELD_BLINK_START_TIME = 1.2f;
    private static final float SHIELD_BLINK_INTERVAL = 0.1f;
    private Runnable damageListener;
    private Runnable dashListener;

    public Bag<Item> bag = new Bag<>();

    public Player(float x, float y, float width, float heigth) {
        super(x, y, 14, 12);

        this.idleSheet = new Texture("player/player_idle-Sheet.png");

        this.coinsCollected = 0;
        TextureRegion[][] frames = TextureRegion.split(
                this.idleSheet,
                this.idleSheet.getWidth() / 4,
                this.idleSheet.getHeight());

        this.idleAnimation = new Animation<>(0.14F, frames[0]);
        this.idleAnimation.setPlayMode(PlayMode.LOOP);

        this.armoredIdleSheet = new Texture("player/player_idle_armored-Sheet.png");
        TextureRegion[][] armoredFrames = TextureRegion.split(
                this.armoredIdleSheet,
                this.armoredIdleSheet.getWidth() / 4,
                this.armoredIdleSheet.getHeight());
        this.armoredIdleAnimation = new Animation<>(0.14F, armoredFrames[0]);
        this.armoredIdleAnimation.setPlayMode(PlayMode.LOOP);
        this.stateTime = 0.0F;
    }

    public void setHorizontalBounds(float left, float right) {
        minHorizontalPosition = left;
        maxHorizontalPosition = right - hitbox.box.width;
        update(currentPos.x, currentPos.y);
    }

    @Override
    public void update(float x, float y) {
        super.update(Math.max(minHorizontalPosition, Math.min(maxHorizontalPosition, x)), y);
    }

    // Atualiza o jogador.
    @Override
    public void update(MyList<Entity> other, float delta) {
        dashActiveThisFrame = false;

        collectCoins(other);
        collectItems(other);
        updateAbilityTimers(delta);

        if (swordTime < 0.5f) {
            for (int i = 0; i < other.size(); i++) {
                Entity entity = other.get(i);
                if (entity instanceof Sword) {
                    Sword sword = (Sword) entity;
                    other.remove(sword);
                    System.out.println("Sword collected by Player!");
                }
            }
        }

        if (swordTime > 0.0f) {
            swordTime -= delta * 5;
        }

        if (other != null) {
            this.update(other);
            refreshPlatformGrounded(other);
        }

        if (falling) {
            if (currentPos.y < 46) {
                hitbox.setisActive(false);
                jumping = false;
                onGround = false;
            } else {
                falling = false;
            }
        }
        if (currentPos.y < 46) {
            falling = true;
        }

        this.stateTime += delta;

        float dx = 0;

        float inputDx = 0f;
        if (!cutscene) {
            if (GameInput.isDown(InputBindings.MOVE_LEFT)) {
                inputDx -= (this.speed * delta);
            }

            if (GameInput.isDown(InputBindings.MOVE_RIGHT)) {
                inputDx += (this.speed * delta);
                facingDirection = 1;
            } else if (GameInput.isDown(InputBindings.MOVE_LEFT)) {
                facingDirection = -1;
            }
            boolean xPressed = GameInput.isDown(InputBindings.USE_ITEM);
            if (xPressed && !xWasPressed) {
                activateTopBagItem();
            }
            xWasPressed = xPressed;
        }

        dashActiveThisFrame = !cutscene && dashTimeRemaining > 0f;
        MyList<Entity> movementColliders = dashActiveThisFrame
                ? getDashMovementColliders(other)
                : other;
        dx = dashActiveThisFrame ? 0f : inputDx;

        if (!cutscene) {
            if (GameInput.isDown(InputBindings.SLASH)) {
                if (swordTime <= 0.0f) {
                    swordTime = 2.0f; // Define o tempo de duração da espada
                    System.out.println("Sword activated!");
                    other.add(new Sword(currentPos.x + 20, currentPos.y, 32, 16));
                    AudioManager.playEffect(AudioManager.Effect.SLASH);
                    ControllerVibration.request(ControllerVibration.Event.SLASH);
                    // adicionar a aparição da espada na tela
                }

                if (swordTime > 0.0f) {
                    hitbox.setisActive(true);
                } else {
                    hitbox.setisActive(false);
                }
            }
            if (dashActiveThisFrame) {
                float dashTimeBeforeUpdate = dashTimeRemaining;
                dashTimeRemaining = Math.max(0f, dashTimeRemaining - Math.max(0f, delta));
                if (dashTimeRemaining == 0f && dashTimeBeforeUpdate > 0f) {
                    float elapsedAfterDash = Math.max(0f, delta - dashTimeBeforeUpdate);
                    postJutsuInvulnerabilityTimer = Math.max(
                            postJutsuInvulnerabilityTimer,
                            POST_JUTSU_INVULNERABILITY_DURATION - elapsedAfterDash);
                }
            }
        }

        // Aplica gravidade com limite de velocidade de queda.
        velocityY = Math.max(velocityY + GRAVITY * delta, -MAX_FALL_SPEED);

        // Verifica o acionamento do pulo.
        boolean spacePressed = GameInput.isDown(InputBindings.JUMP);

        if (onGround) {
            invulnerableAirJumpUsed = false;
        }
        if (spacePressed && !spaceWasPressed) {
            if (onGround) {
                velocityY = JUMP_SPEED;
                jumpTime = 0;
                jumping = true;
                onGround = false;
                AudioManager.playEffect(AudioManager.Effect.JUMP);
            } else if (isInvulnerable() && !invulnerableAirJumpUsed) {
                velocityY = JUMP_SPEED;
                jumpTime = 0;
                jumping = true;
                onGround = false;
                invulnerableAirJumpUsed = true;
                AudioManager.playEffect(AudioManager.Effect.JUMP);
            }
        }

        // Sustentação do pulo enquanto o espaço está pressionado.
        if (spacePressed) {
            if (jumping && jumpTime < MAX_JUMP_TIME) {
                velocityY += JUMP_FORCE * delta;
                jumpTime += delta;
            }
        }

        // Interrompe parte da força do pulo ao soltar o espaço.
        if (!spacePressed && spaceWasPressed) {
            if (jumping) {
                if (velocityY > 0) {
                    velocityY *= 0.5f;
                }

                jumping = false;
            }
        }

        spaceWasPressed = spacePressed;

        // 1. Eixo X
        this.update(currentPos.x + dx, currentPos.y);
        this.update(movementColliders);
        if (dashActiveThisFrame) {
            hitEnemiesWithDash(other);
        }

        // 2. Eixo Y
        if (cutscene) {
            velocityY = 0;
        }
        onGround = false;
        float previousY = currentPos.y;
        float attemptedY = currentPos.y + velocityY * delta;
        this.update(currentPos.x, attemptedY);
        this.update(movementColliders);
        resolvePlatformVertical(other, previousY, attemptedY);
        if (hasShield() && velocityY <= 0f && currentPos.y < 48f) {
            update(currentPos.x, 48f);
            hitbox.setisActive(true);
            falling = false;
            onGround = true;
            velocityY = 0f;
            jumping = false;
        }

        // Atualiza o estado do pulo após uma colisão vertical.
        if (Math.abs(currentPos.y - attemptedY) > 0.001f) {

            if (velocityY < 0) {
                onGround = true;
            } else {
                onGround = false;
            }

            velocityY = 0;
            jumping = false;
        }
    }

    private void refreshPlatformGrounded(MyList<Entity> entities) {
        if (entities == null || velocityY > 0f || jumping || !hitbox.isActive) {
            return;
        }

        for (int i = 0; i < entities.size(); i++) {
            Entity entity = entities.get(i);
            if (!(entity instanceof Platform) || !entity.hitbox.isActive) {
                continue;
            }

            Platform platform = (Platform) entity;
            float platformTop = platform.hitbox.box.y + platform.hitbox.box.height;
            boolean overlapsHorizontally = hitbox.box.x + hitbox.box.width > platform.hitbox.box.x
                    && hitbox.box.x < platform.hitbox.box.x + platform.hitbox.box.width;
            if (overlapsHorizontally
                    && Math.abs(currentPos.y - platformTop) <= PLATFORM_SUPPORT_TOLERANCE) {
                onGround = true;
                velocityY = 0f;
                return;
            }
        }
    }

    private void resolvePlatformVertical(MyList<Entity> entities, float previousY, float attemptedY) {
        if (entities == null || !hitbox.isActive) {
            return;
        }

        float landingY = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < entities.size(); i++) {
            Entity entity = entities.get(i);
            if (!(entity instanceof Platform) || !entity.hitbox.isActive) {
                continue;
            }

            Platform platform = (Platform) entity;
            if (currentPos.x + hitbox.box.width <= platform.hitbox.box.x
                    || currentPos.x >= platform.hitbox.box.x + platform.hitbox.box.width) {
                continue;
            }

            float platformBottom = platform.hitbox.box.y;
            float platformTop = platformBottom + platform.hitbox.box.height;
            if (velocityY <= 0f
                    && attemptedY <= platformTop
                    && previousY >= platformTop
                    && platformTop > landingY) {
                landingY = platformTop;
            }
        }

        if (landingY != Float.NEGATIVE_INFINITY) {
            update(currentPos.x, landingY);
            onGround = true;
            velocityY = 0f;
            jumping = false;
        }
    }

    // Ativa ou renova a proteção temporária.
    public void activateShield(float duration) {

        if (duration > 0) {
            shieldTimeRemaining = Math.max(
                    shieldTimeRemaining,
                    duration);
        }
    }

    // Verifica se o escudo está ativo.
    public boolean hasShield() {
        return shieldTimeRemaining > 0f || postJutsuInvulnerabilityTimer > 0f;
    }

    public boolean shouldRenderShield() {
        return hasShield() && shieldSpriteVisible;
    }

    public boolean isInvulnerable() {
        return hasShield()
                || dashInvulnerabilityRemaining > 0f
                || postJutsuInvulnerabilityTimer > 0f;
    }

    public boolean isJutsuDashActive() {
        return dashActiveThisFrame;
    }

    // Recupera vida sem ultrapassar o limite máximo.
    public boolean heal(int amount) {

        if (amount <= 0 || lives <= 0 || lives >= MAX_LIVES) {
            return false;
        }

        int previousLives = lives;

        lives = Math.min(MAX_LIVES, lives + amount);

        return lives > previousLives;
    }

    // Retorna a quantidade atual de vidas.
    public int getLives() {
        return lives;
    }

    // Retorna a quantidade máxima de vidas.
    public int getMaxLives() {
        return MAX_LIVES;
    }

    // Verifica se o jogador ainda está vivo.
    public boolean isAlive() {
        return lives > 0;
    }

    // Desenha a animação do jogador.
    public void render(SpriteBatch batch) {

        if (!hasShield() || shieldSpriteVisible) {
            Animation<TextureRegion> currentAnimation = hasShield()
                    ? armoredIdleAnimation
                    : idleAnimation;
            TextureRegion currentFrame = currentAnimation.getKeyFrame(stateTime);
            if (dashActiveThisFrame) {
                Color previousColor = batch.getColor();
                float previousRed = previousColor.r;
                float previousGreen = previousColor.g;
                float previousBlue = previousColor.b;
                float previousAlpha = previousColor.a;
                batch.setColor(0.35f, 0.2f, 0.8f, 0.48f);
                batch.draw(currentFrame,
                        (int) (currentPos.x - hitbox.box.width / 2 - facingDirection * 9f),
                        (int) currentPos.y - 3);
                batch.setColor(previousRed, previousGreen, previousBlue, previousAlpha);
            }
            batch.draw(currentFrame, (int) (currentPos.x - hitbox.box.width / 2), (int) currentPos.y - 3);
        }
    }

    // Desenha a hitbox do jogador.
    public void render(ShapeRenderer shapeRenderer) {

        shapeRenderer.rect(
                hitbox.box.x,
                hitbox.box.y,
                hitbox.box.width,
                hitbox.box.height);
    }

    // Libera a textura utilizada pelo jogador.
    @Override
    public void dispose() {
        if (idleSheet != null) {
            idleSheet.dispose();
            idleSheet = null;
        }
        if (armoredIdleSheet != null) {
            armoredIdleSheet.dispose();
            armoredIdleSheet = null;
        }
        shieldTimeRemaining = 0f;
        shieldBlinkTimer = 0f;
        shieldSpriteVisible = true;
        dashTimeRemaining = 0f;
        dashInvulnerabilityRemaining = 0f;
        postJutsuInvulnerabilityTimer = 0f;
        dashActiveThisFrame = false;
        invulnerableAirJumpUsed = false;
        if (bag != null) {
            MyList<Item> items = bag.getItems();
            for (int i = 0; i < items.size(); i++) {
                Item item = items.get(i);
                if (item != null) {
                    item.dispose();
                }
            }
        }
    }

    public void setHearts(MyList<Heart> hearts) {
        this.hearts = hearts;
        Heart.updateHearts(this.hearts, this.lives);
    }

    // Reduz a quantidade de vidas do jogador e atualiza os corações
    public void reduceLives() {
        if (lives <= 0 || isInvulnerable()) {
            return;
        }
        this.lives = this.lives - 1;
        AudioManager.playEffect(AudioManager.Effect.PLAYER_HURT);
        ControllerVibration.request(ControllerVibration.Event.DAMAGE);
        Heart.updateHearts(this.hearts, this.lives);
        if (damageListener != null) {
            damageListener.run();
        }
    }

    public void setDamageListener(Runnable damageListener) {
        this.damageListener = damageListener;
    }

    public void setDashListener(Runnable dashListener) {
        this.dashListener = dashListener;
    }

    // Adiciona moedas ao jogador.
    public void addCoins() {
        this.coinsCollected += 1;
    }

    public int getCoinsCollected() {
        return coinsCollected;
    }

    private void collectCoins(MyList<Entity> entities) {
        if (entities == null || !hitbox.isActive) {
            return;
        }

        for (int i = 0; i < entities.size(); i++) {
            Entity entity = entities.get(i);
            if (entity instanceof Coin) {
                Coin coin = (Coin) entity;
                if (!coin.isCollected() && coin.hitbox.isActive
                        && hitbox.box.overlaps(coin.hitbox.box)
                        && coin.collect()) {
                    addCoins();
                    AudioManager.playEffect(AudioManager.Effect.COIN);
                }
            }
        }
    }

    private void collectItems(MyList<Entity> entities) {
        if (entities == null || !hitbox.isActive) {
            return;
        }

        for (int i = 0; i < entities.size(); i++) {
            Entity entity = entities.get(i);
            if (!(entity instanceof Item) || entity instanceof Coin
                    || entity instanceof Jutsu && ((Jutsu) entity).getOwner() != null) {
                continue;
            }

            Item item = (Item) entity;
            if (!item.isCollected() && item.hitbox.isActive
                    && hitbox.box.overlaps(item.hitbox.box)
                    && item.markCollected()) {
                Item replacedItem = bag.add(item);
                AudioManager.playEffect(AudioManager.Effect.ITEM_PICKUP);
                if (replacedItem != null) {
                    replacedItem.dispose();
                }
            }
        }
    }

    private void updateAbilityTimers(float delta) {
        float elapsed = Math.max(0f, delta);
        float previousShieldTime = shieldTimeRemaining;
        shieldTimeRemaining = Math.max(0f, shieldTimeRemaining - elapsed);
        if (previousShieldTime > 0f && shieldTimeRemaining <= 0f) {
            AudioManager.playEffect(AudioManager.Effect.SHIELD_BREAK);
            ControllerVibration.request(ControllerVibration.Event.SHIELD_BREAK);
        }
        dashInvulnerabilityRemaining = Math.max(0f, dashInvulnerabilityRemaining - elapsed);
        postJutsuInvulnerabilityTimer = Math.max(0f, postJutsuInvulnerabilityTimer - elapsed);
        float armorTimeRemaining = Math.max(shieldTimeRemaining, postJutsuInvulnerabilityTimer);
        if (armorTimeRemaining <= 0f) {
            shieldBlinkTimer = 0f;
            shieldSpriteVisible = true;
        } else if (armorTimeRemaining <= SHIELD_BLINK_START_TIME) {
            shieldBlinkTimer += elapsed;
            while (shieldBlinkTimer >= SHIELD_BLINK_INTERVAL) {
                shieldBlinkTimer -= SHIELD_BLINK_INTERVAL;
                shieldSpriteVisible = !shieldSpriteVisible;
            }
        } else {
            shieldBlinkTimer = 0f;
            shieldSpriteVisible = true;
        }
    }

    private void activateTopBagItem() {
        if (bag.isEmpty()) {
            return;
        }

        Item item = bag.remove();
        if (item instanceof Heart) {
            if (heal(1)) {
                AudioManager.playEffect(AudioManager.Effect.HEAL);
                ControllerVibration.request(ControllerVibration.Event.HEAL);
            }
        } else if (item instanceof Shield) {
            activateShield(5f);
            AudioManager.playEffect(AudioManager.Effect.SHIELD_ON);
        } else if (item instanceof Jutsu) {
            AudioManager.playEffect(AudioManager.Effect.JUTSU);
            ControllerVibration.request(ControllerVibration.Event.JUTSU);
            dashTimeRemaining = DASH_DURATION;
            dashInvulnerabilityRemaining = DASH_DURATION;
            postJutsuInvulnerabilityTimer = 0f;
            velocityY = Math.max(velocityY, JUTSU_VERTICAL_IMPULSE);
            onGround = false;
            jumping = false;
            if (dashListener != null) {
                dashListener.run();
            }
        }
        item.dispose();
    }

    private MyList<Entity> getDashMovementColliders(MyList<Entity> entities) {
        if (entities == null) {
            return null;
        }
        MyList<Entity> dashColliders = new MyList<>(entities);
        for (int i = dashColliders.size() - 1; i >= 0; i--) {
            Entity entity = dashColliders.get(i);
            if (entity instanceof Enemy || entity instanceof Spike) {
                dashColliders.remove(entity);
            }
        }
        return dashColliders;
    }

    private void hitEnemiesWithDash(MyList<Entity> entities) {
        if (entities == null) {
            return;
        }
        for (int i = 0; i < entities.size(); i++) {
            Entity entity = entities.get(i);
            if (entity instanceof Enemy && entity.hitbox.isActive
                    && hitbox.box.overlaps(entity.hitbox.box)) {
                ((Enemy) entity).hitByShadowDash();
            }
        }
    }

    public Item removeTopBagItem() {
        return bag.isEmpty() ? null : bag.remove();
    }

}
