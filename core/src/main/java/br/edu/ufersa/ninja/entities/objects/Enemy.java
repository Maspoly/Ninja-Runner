
package br.edu.ufersa.ninja.entities.objects;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.MathUtils;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.Player;
import br.edu.ufersa.ninja.entities.MyList.MyList;
import br.edu.ufersa.ninja.world.ChunkToTile;

public class Enemy extends Entity {

    private static final float FRAME_DURATION = 0.15f;
    private static final float DETECTION_ABOVE = 144f;
    private static final float DETECTION_BELOW = 48f;
    private static final float DETECTION_HORIZONTAL_MARGIN = 48f;
    private static final float PLAYER_BELOW_TOLERANCE = 16f;
    private static final float RISE_SPEED = 500f;
    private static final float GRAVITY = 900f;
    private static final float MAX_FALL_SPEED = 600f;
    private static final float HIT_FLASH_DURATION = 0.16f;
    private static final float HIT_JITTER_DISTANCE = 2f;

    private final Rectangle upperDetectionArea;
    private int health = 1;
    private final int maxHealth = 1;
    private boolean hitPlayer = false;
    private boolean attacking;
    private boolean falling;
    private boolean rising;
    private boolean scoreCounted;
    private float animTimer;
    private float fallSpeed;
    private float hitEffectTimer;
    private int idleFrame = 21;
    private float spawnWorldX;
    private float spawnWorldY;
    private boolean hasSpawnPosition;

    public Enemy(float x, float y, float width, float height) {
        super(x, y, width, height);
        hitbox.isActive = true;
        upperDetectionArea = new Rectangle(
                x - DETECTION_HORIZONTAL_MARGIN,
                y - DETECTION_BELOW,
                width + DETECTION_HORIZONTAL_MARGIN * 2f,
                height + DETECTION_BELOW + DETECTION_ABOVE);
    }

    @Override
    public void update(MyList<Entity> other, float delta) {
        if (hitEffectTimer > 0f) {
            hitEffectTimer = Math.max(0f, hitEffectTimer - Math.max(0f, delta));
        }
        if (!isAlive() || other == null) {
            rising = false;
            return;
        }

        rising = false;
        animTimer += Math.max(0f, delta);
        while (animTimer >= FRAME_DURATION) {
            animTimer -= FRAME_DURATION;
            idleFrame = idleFrame == 21 ? 22 : 21;
        }

        Player player = null;
        for (int i = 0; i < other.size(); i++) {
            Entity entity = other.get(i);
            if (entity instanceof Player && ((Player) entity).isAlive()) {
                player = (Player) entity;
                break;
            }
        }

        detectedSword(other);
        if (!isAlive()) {
            return;
        }

        syncDetectionArea();
        if (player != null
                && !falling
                && isPlayerWithinAttackBand(player)
                && upperDetectionArea.overlaps(player.hitbox.box)) {
            if (!attacking) {
                attacking = true;
            }
        }

        if (delta > 0f) {
            if (falling) {
                fallSpeed = Math.min(MAX_FALL_SPEED, fallSpeed + GRAVITY * delta);
                update(currentPos.x, currentPos.y - fallSpeed * delta);
            } else if (attacking && player != null) {
                float targetY = getAttackTargetY(player);
                float step = RISE_SPEED * delta;
                float nextY = currentPos.y < targetY
                        ? Math.min(targetY, currentPos.y + step)
                        : Math.max(targetY, currentPos.y - step);
                rising = nextY > currentPos.y;
                update(currentPos.x, nextY);
            }
        }

        syncDetectionArea();
        if (player != null) {
            boolean touchingPlayer = hitbox.box.overlaps(player.hitbox.box);
            if (touchingPlayer && isPlayerWithinAttackBand(player)) {
                damagePlayerOnContact(player);
                if (!falling) {
                    startFalling();
                }
            } else if (!falling) {
                hitPlayer = false;
                if (attacking && (!isPlayerWithinAttackBand(player)
                        || !upperDetectionArea.overlaps(player.hitbox.box))) {
                    startFalling();
                }
            }
        }
    }

    public boolean damagePlayerOnContact(Player player) {
        if (!isAlive() || player == null || !player.isAlive()) {
            return false;
        }
        if (player.isInvulnerable()) {
            return false;
        }

        if (!hitbox.box.overlaps(player.hitbox.box) || !isPlayerWithinAttackBand(player)) {
            hitPlayer = false;
            return false;
        }

        if (!hitPlayer) {
            player.reduceLives();
            System.out.println("Player hit by Enemy! Lives remaining: " + player.getLives());
            hitPlayer = true;
            return true;
        }

        return false;
    }

    public void hitByShadowDash() {
        if (!isAlive()) {
            return;
        }
        health = 0;
        hitbox.setisActive(false);
        attacking = false;
        rising = false;
        falling = false;
        hitEffectTimer = HIT_FLASH_DURATION;
        upperDetectionArea.set(0f, 0f, 0f, 0f);
    }

    public void detectedSword(MyList<Entity> other) {
        if (other == null) {
            return;
        }

        Sword sword = null;
        for (int i = 0; i < other.size(); i++) {
            Entity entity = other.get(i);
            if (entity instanceof Sword) {
                sword = (Sword) entity;
            }
        }

        if (sword == null) {
            return;
        }

        if (sword.hitbox != null && hitbox.box.overlaps(sword.hitbox.box)) {
            System.out.println("Enemy hit by Sword! Enemy removed from the game.");
            health = 0;
            hitbox.setisActive(false);
            attacking = false;
            rising = false;
            falling = false;
            hitEffectTimer = HIT_FLASH_DURATION;
            upperDetectionArea.set(0f, 0f, 0f, 0f);
        }
    }

    private void syncDetectionArea() {
        upperDetectionArea.set(
                hitbox.box.x - DETECTION_HORIZONTAL_MARGIN,
                hitbox.box.y - DETECTION_BELOW,
                hitbox.box.width + DETECTION_HORIZONTAL_MARGIN * 2f,
                hitbox.box.height + DETECTION_BELOW + DETECTION_ABOVE);
    }

    private float getAttackTargetY(Player player) {
        float playerCenterY = player.hitbox.box.y + player.hitbox.box.height * 0.5f;
        return playerCenterY - hitbox.box.height * 0.5f;
    }

    private boolean isPlayerWithinAttackBand(Player player) {
        float playerCenterY = player.hitbox.box.y + player.hitbox.box.height * 0.5f;
        float enemyCenterY = hitbox.box.y + hitbox.box.height * 0.5f;
        return playerCenterY >= enemyCenterY - PLAYER_BELOW_TOLERANCE
                && playerCenterY <= enemyCenterY + DETECTION_ABOVE;
    }

    public void setSpawnPosition(float worldX, float worldY) {
        spawnWorldX = worldX;
        spawnWorldY = worldY;
        hasSpawnPosition = true;
    }

    public boolean hasSpawnPosition(float worldX, float worldY) {
        return hasSpawnPosition
                && Math.abs(spawnWorldX - worldX) < 1f
                && Math.abs(spawnWorldY - worldY) < 1f;
    }

    public float getSpawnWorldX() {
        return spawnWorldX;
    }

    public float getSpawnWorldY() {
        return spawnWorldY;
    }

    public void scrollWithWorld(float deltaX) {
        update(currentPos.x - deltaX, currentPos.y);
        syncDetectionArea();
    }

    private void startFalling() {
        falling = true;
        fallSpeed = 0f;
        syncDetectionArea();
    }

    // Retorna a vida atual.
    public int getHealth() {
        return health;
    }

    // Retorna a vida máxima.
    public int getMaxHealth() {
        return maxHealth;
    }

    // Verifica se o inimigo continua vivo.
    public boolean isAlive() {
        return health > 0 && hitbox.isActive;
    }

    public boolean isFalling() {
        return falling;
    }

    public boolean shouldRenderHitEffect() {
        return health <= 0 && hitEffectTimer > 0f;
    }

    public boolean markScoreCounted() {
        if (isAlive() || scoreCounted) {
            return false;
        }
        scoreCounted = true;
        return true;
    }

    public void render(SpriteBatch batch) {
        if (!isAlive() && !shouldRenderHitEffect()) {
            return;
        }

        TextureRegion currentFrame = ChunkToTile.getTile(rising ? 14 : idleFrame);
        float jitterX = 0f;
        if (shouldRenderHitEffect()) {
            float intensity = hitEffectTimer / HIT_FLASH_DURATION;
            jitterX = MathUtils.sin((HIT_FLASH_DURATION - hitEffectTimer) * 90f)
                    * HIT_JITTER_DISTANCE * intensity;
            batch.setColor(1f, 0.25f, 0.25f, intensity);
        }

        batch.draw(currentFrame, hitbox.box.x + jitterX, hitbox.box.y, hitbox.box.width, hitbox.box.height);
        batch.setColor(Color.WHITE);
    }

    // Desenha o inimigo.
    public void render(ShapeRenderer shapeRenderer) {
            shapeRenderer.rect(
                    hitbox.box.x,
                    hitbox.box.y,
                    hitbox.box.width,
                    hitbox.box.height);
    }

    @Override
    public void dispose() {
        hitbox.setisActive(false);
        upperDetectionArea.set(0f, 0f, 0f, 0f);
        attacking = false;
        falling = false;
        hitEffectTimer = 0f;
    }
}
