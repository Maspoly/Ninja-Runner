
package br.edu.ufersa.ninja.entities.objects;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.MyList.MyList;

public class Platform extends Entity {
    private final float platformWidth;
    private final float platformHeight;
    private final boolean sequenceStart;
    private float spawnWorldX;
    private float spawnWorldY;
    private boolean hasSpawnPosition;

    public Platform(float x, float y, float width, float height) {
        this(x, y, width, height, false);
    }

    public Platform(float x, float y, float width, float height, boolean sequenceStart) {
        super(x, y, width, height);
        platformWidth = width;
        platformHeight = height;
        this.sequenceStart = sequenceStart;
        hitbox.setisActive(true);
    }

    @Override
    public void update(MyList<Entity> other, float delta) {
        // Platform doesn't need any update logic, but the method is required for consistency.
    }

    public void render(ShapeRenderer shapeRenderer) {
        shapeRenderer.rect(
                hitbox.box.x,
                hitbox.box.y,
                hitbox.box.width,
                hitbox.box.height);
    }

    public boolean isSequenceStart() {
        return sequenceStart;
    }

    public void setCollisionEnabled(boolean enabled) {
        hitbox.setisActive(enabled);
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
        hitbox.box.set(x, y, platformWidth, platformHeight);
    }

    @Override
    public void dispose() {
        // Platform não possui recursos nativos ou GPU para liberar.
    }
}
