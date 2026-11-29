package br.edu.ufersa.ninja.entities.objects;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Animation.PlayMode;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.Player;
import br.edu.ufersa.ninja.entities.MyList.MyList;

public class Shield extends Item {
    private static final float DEFAULT_SHIELD_DURATION = 5.0f;

    private float shieldDuration;
    private float stateTime;
    private Texture idleSheet;
    private Animation<TextureRegion> idleAnimation;

    public Shield() {
        this(0, 0, 16, 16, DEFAULT_SHIELD_DURATION);

    }

    public Shield(float x, float y, float width, float height) {
        this(x, y, width, height, DEFAULT_SHIELD_DURATION);
    }

    public Shield(float x, float y, float width, float height, float shieldDuration) {
        super(x, y, width, height);
        this.shieldDuration = Math.max(0, shieldDuration);
        this.idleSheet = new Texture("player/player_idle-Sheet.png");

        TextureRegion[][] frames = TextureRegion.split(
                this.idleSheet,
                this.idleSheet.getWidth() / 4,
                this.idleSheet.getHeight()
        );

        this.idleAnimation = new Animation<>(0.14F, frames[0]);
        this.idleAnimation.setPlayMode(PlayMode.LOOP);
        this.stateTime = 0.0F;
    }

    //Coleta o item e ativa a proteção temporária do jogador.
    public boolean collect(Player player) {
        if (player == null || !hitbox.isActive || !hitbox.box.overlaps(player.hitbox.box)) {
            return false;
        }
        if (shieldDuration <= 0) {
            return false;
        }

        player.activateShield(shieldDuration);
        markCollected();
        return true;
    }

    public float getShieldDuration() {
        return shieldDuration;
    }

    @Override
    public void update(MyList<Entity> other, float delta) {
        if (delta > 0f) {
            stateTime += delta;
        }
    }



    // Desenha a animação do jogador.
    public void render(SpriteBatch batch) {
        TextureRegion currentFrame = idleAnimation.getKeyFrame(stateTime);
        batch.draw(currentFrame, (int) (currentPos.x - hitbox.box.width / 2), (int) currentPos.y - 3);
    }

    public void render(ShapeRenderer shapeRenderer) {
            shapeRenderer.rect(hitbox.box.x, hitbox.box.y, hitbox.box.width, hitbox.box.height);

    }

    @Override
    public void dispose() {
        if (idleSheet != null) {
            idleSheet.dispose();
            idleSheet = null;
        }
    }
}
