package br.edu.ufersa.ninja.entities.objects;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.Player;
import br.edu.ufersa.ninja.entities.MyList.MyList;
import br.edu.ufersa.ninja.world.ChunkToTile;

public class Sword extends Entity {
    private static final int SWORD_TILE_FIRST = 43;
    private static final int SWORD_TILE_SECOND = 44;
    private static final float TILE_SIZE = 16f;

    public Sword(float x, float y, float width, float height) {
        super(x, y, 32, 5);
        hitbox.isActive = false;
    }

    public void render(ShapeRenderer shapeRenderer) {
        shapeRenderer.rect(hitbox.box.x, hitbox.box.y, hitbox.box.width, hitbox.box.height);

    }

    public void render(SpriteBatch batch) {
        TextureRegion firstHalf = ChunkToTile.getTile(SWORD_TILE_FIRST);
        TextureRegion secondHalf = ChunkToTile.getTile(SWORD_TILE_SECOND);
        float swordX = Math.round(hitbox.box.x);
        float swordY = Math.round(hitbox.box.y + (hitbox.box.height - TILE_SIZE) * 0.5f);
        batch.draw(firstHalf, swordX, swordY, firstHalf.getRegionWidth(), firstHalf.getRegionHeight());
        batch.draw(secondHalf, swordX + TILE_SIZE, swordY,
                secondHalf.getRegionWidth(), secondHalf.getRegionHeight());
    }

    @Override
    public void update(MyList<Entity> other, float delta) {

        Player player = null;
        for (int i = 0; i < other.size(); i++) {
            Entity entity = other.get(i);
            if (entity instanceof Player) {
                player = (Player) entity;
            }
        }

        if (player == null) {
            return;
        }

        float offsetX = 32f;
        float offsetY = 8f;

        this.currentPos.set(player.getCurrentPos().x + offsetX, player.getCurrentPos().y + offsetY);

        if (this.hitbox != null && this.hitbox.box != null) {
            this.hitbox.box.setPosition(
                    this.currentPos.x - this.hitbox.box.width / 2f,
                    this.currentPos.y - 3f);
        }
    }

    @Override
    public void dispose() {
        // Sword uses shared tileset regions owned by ChunkToTile.
    }
}
