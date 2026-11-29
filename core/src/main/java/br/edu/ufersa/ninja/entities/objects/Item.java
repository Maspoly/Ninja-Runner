package br.edu.ufersa.ninja.entities.objects;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.Player;
import br.edu.ufersa.ninja.entities.MyList.MyList;

public abstract class Item extends Entity {
    private static final float FLOAT_AMPLITUDE = 2f;
    private static final float FLOAT_ANGULAR_SPEED = 3.5f;

    private boolean collected;
    private float spawnWorldX;
    private float spawnWorldY;
    private boolean hasSpawnPosition;
    private float baseY;
    private float floatTime;

    public Item(float x, float y, float width, float height) {
        super(x, y, width, height);
        hitbox.isActive = true;
        baseY = y;
    }

    @Override
    public void update(MyList<Entity> other, float delta) {
    }

    public Entity verifyPlayer(Player player, Entity entity) {
        if (player != null && this.hitbox.isActive && this.hitbox.box.overlaps(player.hitbox.box)) {
            return entity;
        }

        return null;
    }

    public boolean isCollected() {
        return collected;
    }

    public boolean markCollected() {
        if (collected) {
            return false;
        }
        collected = true;
        hitbox.setisActive(false);
        return true;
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

    public void updateTilePosition(float x, float y) {
        baseY = y;
        float visualY = getFloatingY();
        update(x, visualY);
        hitbox.box.set(x, visualY, hitbox.box.width, hitbox.box.height);
    }

    public float advanceFloat(float delta) {
        floatTime += Math.max(0f, delta);
        float visualY = getFloatingY();
        update(currentPos.x, visualY);
        return visualY;
    }

    public float getFloatingY() {
        return baseY + (float) Math.sin(floatTime * FLOAT_ANGULAR_SPEED) * FLOAT_AMPLITUDE;
    }

    public void render(ShapeRenderer shapeRenderer) {
        shapeRenderer.rect(hitbox.box.x, hitbox.box.y, hitbox.box.width, hitbox.box.height);
    }

    @Override
    public void dispose() {
        // Item não possui recursos nativos ou GPU próprios para liberar.
    }
}
