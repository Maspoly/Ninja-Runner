package br.edu.ufersa.ninja.entities.objects;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.Player;
import br.edu.ufersa.ninja.entities.MyList.MyList;
import br.edu.ufersa.ninja.world.ChunkToTile;

public class Spike extends Entity {

    private int health = 1;
    private final int maxHealth = 1;
    private final int tileIndex;
    private boolean hitPlayer = false;
    private final float hitboxOffsetX;
    private final float hitboxOffsetY;
    private float spawnWorldX;
    private float spawnWorldY;
    private boolean hasSpawnPosition;

    public Spike(float x, float y, float width, float height) {
        this(x, y, width, height, 16, 0f, 0f, width, height);
    }

    public Spike(float x, float y, float width, float height,
            float hitboxOffsetX, float hitboxOffsetY, float hitboxWidth, float hitboxHeight) {
        this(x, y, width, height, 16, hitboxOffsetX, hitboxOffsetY, hitboxWidth, hitboxHeight);
    }

    public Spike(float x, float y, float width, float height, int tileIndex,
            float hitboxOffsetX, float hitboxOffsetY, float hitboxWidth, float hitboxHeight) {
        super(x, y, width, height);
        this.tileIndex = tileIndex;
        this.hitboxOffsetX = hitboxOffsetX;
        this.hitboxOffsetY = hitboxOffsetY;
        hitbox.box.set(x + hitboxOffsetX, y + hitboxOffsetY, hitboxWidth, hitboxHeight);
        hitbox.isActive = true;
    }

    // Atualiza o contato do espinho com o jogador.
    @Override
    public void update(MyList<Entity> other, float delta) {
        if (other == null || !isAlive()) {
            return;
        }

        Player player = null;
        for (int i = 0; i < other.size(); i++) {
            Entity entity = other.get(i);
            if (entity instanceof Player) {
                player = (Player) entity;
                break;
            }
        }
        damagePlayerOnContact(player);
    }

    // Aplica dano uma vez até o jogador sair da hitbox.
    public boolean damagePlayerOnContact(Player player) {

        if (player == null) {
            return false;
        }

        if (!hitbox.isActive || player.hitbox == null || !player.hitbox.isActive) {
            return false;
        }

        if (player.isInvulnerable()) {
            hitPlayer = false;
            return false;
        }

        if (hitbox.box.overlaps(player.hitbox.box)) {
            if (!player.isAlive()) {
                return false;
            }
            if (!hitPlayer) {
                player.reduceLives();
                System.out.println("Player hit by Spike! Lives remaining: " + player.getLives());
                hitPlayer = true;
                return true;
            }
        } else {
            hitPlayer = false;
        }

        return false;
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

    public void updateTilePosition(float x, float y) {
        update(x, y);
        hitbox.box.setPosition(x + hitboxOffsetX, y + hitboxOffsetY);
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

    public void render(SpriteBatch batch) {
        batch.draw(ChunkToTile.getTile(tileIndex), currentPos.x, currentPos.y);
    }

    // Desenha o inimigo.
    public void render(ShapeRenderer shapeRenderer) {
        if (hitbox.isActive) {
            shapeRenderer.rect(
                    hitbox.box.x,
                    hitbox.box.y,
                    hitbox.box.width,
                    hitbox.box.height);
        }
    }

    @Override
    public void dispose() {
        hitbox.setisActive(false);
    }
}
