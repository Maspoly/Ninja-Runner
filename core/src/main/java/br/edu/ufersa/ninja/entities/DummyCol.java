package br.edu.ufersa.ninja.entities;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import br.edu.ufersa.ninja.entities.MyList.MyList;

public class DummyCol extends Entity {
    public DummyCol(float x, float y, float width, float height) {
        super(x, y, width, height);
    }

    public void update(float delta, MyList<Entity> other) {
        this.update(other);
    }

    @Override
    public void update(MyList<Entity> other, float delta) {
        update(delta, other);
    }

    public void render(ShapeRenderer shapeRenderer) {
        shapeRenderer.rect(hitbox.box.x, hitbox.box.y, hitbox.box.width, hitbox.box.height);
    }

    @Override
    public void dispose() {
        // DummyCol não possui recursos nativos ou GPU para liberar.
    }
}
