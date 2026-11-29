package br.edu.ufersa.ninja.entities.objects;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Animation.PlayMode;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.Player;
import br.edu.ufersa.ninja.entities.MyList.MyList;

public class Jutsu extends Item {
    private static final float DEFAULT_SPEED = 250.0f;

    private float stateTime;
    private Texture idleSheet;
    private Animation<TextureRegion> idleAnimation;
    private float speed = DEFAULT_SPEED;
    private int direction = 1;
    private Entity owner;

    public Jutsu(float x, float y, float width, float height) {
        super(x, y, width, height);
        initializeAnimation();
    }

    public Jutsu(float x, float y, float width, float height, int direction, Entity owner) {
        this(x, y, width, height);
        setDirection(direction);
        this.owner = owner;
    }

    private void initializeAnimation() {
        this.idleSheet = new Texture("player/player_idle-Sheet.png");

        TextureRegion[][] frames = TextureRegion.split(
                this.idleSheet,
                this.idleSheet.getWidth() / 4,
                this.idleSheet.getHeight());

        this.idleAnimation = new Animation<>(0.14F, frames[0]);
        this.idleAnimation.setPlayMode(PlayMode.LOOP);
        this.stateTime = 0.0F;
    }

    public Jutsu() {
        this(0, 0, 16, 16, 1, null);
    }

    /** Atualiza o projétil e verifica alvos sem aplicar colisão física. */
    @Override
    public void update(MyList<Entity> other, float delta) {
        stateTime += Math.max(0f, delta);
        if (owner == null || !hitbox.isActive || delta <= 0f) {
            return;
        }

        this.update(hitbox.box.x + direction * speed * delta, hitbox.box.y);

        for (int i = 0; i < other.size(); i++) {
            Entity entity = other.get(i);
            if (entity == null || !hitbox.isActive || entity == this || entity == owner
                    || entity.hitbox == null || !entity.hitbox.isActive
                    || !hitbox.box.overlaps(entity.hitbox.box)) {
                continue;
            }

            if (entity instanceof Player) {
                DamagePlayer((Player) entity, 1);
            }
        }
    }

    public boolean DamagePlayer(Player player, int damage) {
        if (player == null || player == owner || damage <= 0) {
            return false;
        }

        if (!hitbox.isActive || !player.hitbox.isActive) {
            return false;
        }

        if (hitbox.box.overlaps(player.hitbox.box)) {
            if (!player.isAlive()) {
                return false;
            }
            player.reduceLives();
            hitbox.isActive = false;
            return true;
        }

        return false;
    }

    // Verifica se o projétil colidiu com o jogador e aplica dano.
    public void setOwner(Entity owner) {
        this.owner = owner;
    }

    public Entity getOwner() {
        return owner;
    }

    public void setDirection(int direction) {
        if (direction != 0) {
            this.direction = direction > 0 ? 1 : -1;
        }
    }

    public void setSpeed(float speed) {
        this.speed = Math.max(0, speed);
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
