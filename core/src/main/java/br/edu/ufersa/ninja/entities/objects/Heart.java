package br.edu.ufersa.ninja.entities.objects;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.Player;
import br.edu.ufersa.ninja.entities.MyList.MyList;

public class Heart extends Item {

    private static final int MAX_LIVES = 3;

    public Heart(float x, float y, float width, float height) {
        super(x, y, width, height);
    }

    public boolean collect(Player player) {
        if (player == null || !hitbox.isActive || !hitbox.box.overlaps(player.hitbox.box)) {
            return false;
        }

        if (player.heal(1)) {
            markCollected();
            return true;
        }
        return false;
    }

    @Override
    public void update(MyList<Entity> other, float delta) {

        for (int i = 0; i < other.size(); i++) {
            Entity entity = other.get(i);
            if (entity instanceof Player) {
                Player player = (Player) entity;
            }
        }
    }

    public void render(ShapeRenderer shapeRenderer) {
        if (hitbox.isActive) {
            shapeRenderer.rect(hitbox.box.x, hitbox.box.y, hitbox.box.width, hitbox.box.height);
        }
    }

    public static void updateHearts(MyList<Heart> hearts, int lives) {
        if (hearts == null) {
            return;
        }

        int activeCount = Math.max(0, Math.min(MAX_LIVES, lives));

        for (int i = 0; i < hearts.size(); i++) {
            Heart heart = hearts.get(i);
            if (heart == null || heart.hitbox == null) {
                continue;
            }
        }

        int index = 0;
        for (int i = 0; i < hearts.size(); i++) {
            Heart heart = hearts.get(i);
            if (heart != null && heart.hitbox != null) {
                heart.hitbox.isActive = index < activeCount;
                index++;
            }
        }
    }

    @Override
    public void dispose() {
        // Heart não possui recursos nativos ou GPU para liberar.
    }
}
