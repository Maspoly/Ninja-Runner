package br.edu.ufersa.ninja.entities;

import br.edu.ufersa.ninja.entities.MyList.MyList;

public interface GameEntity {
    void update(MyList<Entity> entities, float delta);

    void dispose();
}
