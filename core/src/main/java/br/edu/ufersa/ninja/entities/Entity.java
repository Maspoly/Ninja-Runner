package br.edu.ufersa.ninja.entities;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import br.edu.ufersa.ninja.entities.MyList.MyList;
import br.edu.ufersa.ninja.entities.collision.HitBox;

public abstract class Entity implements GameEntity {
    public HitBox hitbox;
    protected Vector2 previousPos;
    protected Vector2 currentPos; // Posição atual

    public Entity(float x, float y, float width, float height) {
        this.hitbox = new HitBox(x, y, width, height);
        previousPos = new Vector2(x, y);
        currentPos = new Vector2(x, y);
    }

    // Atualiza a posição dele de acordo com o que estiver colidindo
    public void update(MyList<Entity> other) {
        if (other == null) {
            return;
        }
        MyList<Entity> perfectList = new MyList<Entity>(other);
        perfectList.remove(this);
        HitBox collider = hitbox.isOverlapping(perfectList) != null ? hitbox.isOverlapping(perfectList).hitbox : null;
        if (collider != null && hitbox.isActive && collider.isActive) {
            Rectangle colliderRect = collider.box;
            Vector2 overlap = new Vector2();
            overlap = hitbox.box.getPosition(new Vector2()).sub(previousPos);
            if (overlap.x > 0 && previousPos.x + hitbox.box.width <= colliderRect.x) {
                this.update(colliderRect.x - hitbox.box.width, currentPos.y);
            } else if (overlap.x < 0 && previousPos.x >= colliderRect.x + colliderRect.width) {
                this.update(colliderRect.x + colliderRect.width, currentPos.y);
            } else if (overlap.y > 0 && previousPos.y + hitbox.box.height <= colliderRect.y) {
                this.update(currentPos.x, colliderRect.y - hitbox.box.height);
            } else if (overlap.y < 0 && previousPos.y >= colliderRect.y + colliderRect.height) {
                this.update(currentPos.x, colliderRect.y + colliderRect.height);
            }
        }
    }

    @Override
    public void update(MyList<Entity> other, float delta) {
        update(other);
    }

    // Atualiza posição dele
    public void update(float x, float y) {
        previousPos.set(currentPos);
        currentPos.set(x, y);
        hitbox.box.setPosition(x, y);
    }

    public void setCurrentPos(Vector2 pos) {
        this.currentPos.set(pos);
    }

    public Vector2 getCurrentPos() {
        return currentPos;
    }

    @Override
    public void dispose() {
        // Entity possui apenas recursos de memória gerenciados pela JVM.
    }
}
