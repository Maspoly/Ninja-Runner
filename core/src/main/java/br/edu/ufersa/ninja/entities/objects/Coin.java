package br.edu.ufersa.ninja.entities.objects;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import br.edu.ufersa.ninja.world.ChunkToTile;

public class Coin extends Item {
    private static final float FRAME_DURATION = 0.12f;
    private boolean collected;
    private float animationTimer;
    private int animationFrame;
    private float spawnWorldX;
    private float spawnWorldY;
    private boolean hasSpawnPosition;

    public Coin(float x, float y, float width, float height) {
        super(x, y, width, height);
        hitbox.setisActive(true);
    }

    public boolean collect() {
        if (collected) {
            return false;
        }
        collected = true;
        hitbox.setisActive(false);
        return true;
    }

    public boolean isCollected() {
        return collected;
    }

    public void advanceAnimation(float delta) {
        animationTimer += Math.max(0f, delta);
        int elapsedFrames = (int) (animationTimer / FRAME_DURATION);
        if (elapsedFrames > 0) {
            animationFrame = (animationFrame + elapsedFrames) % 4;
            animationTimer -= elapsedFrames * FRAME_DURATION;
        }
    }

    public int getCurrentTileIndex() {
        return 35 + animationFrame;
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
        update(x, y);
        hitbox.box.set(x, y, hitbox.box.width, hitbox.box.height);
    }

    public void render(SpriteBatch batch) {
        if (!collected) {
            batch.draw(ChunkToTile.getTile(getCurrentTileIndex()), currentPos.x, currentPos.y);
        }
    }

    @Override
    public void dispose() {
        // Coin usa tiles compartilhados e não possui recursos próprios para liberar.
    }
}
