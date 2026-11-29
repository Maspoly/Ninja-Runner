package br.edu.ufersa.ninja.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.viewport.Viewport;

final class ParallaxBackground {
    private static final int LAYER_COUNT = 5;
    private static final float[] SPEED_FACTORS = {0.85f, 0.55f, 0.30f, 0.15f, 0.05f};

    private final Texture[] layers = new Texture[LAYER_COUNT];
    private final float[] offsets = new float[LAYER_COUNT];
    private final float layerWidth;
    private final float layerHeight;
    private float worldDistance;

    ParallaxBackground(float layerWidth, float layerHeight) {
        this(layerWidth, layerHeight, 0f);
    }

    ParallaxBackground(float layerWidth, float layerHeight, float initialWorldDistance) {
        this.layerWidth = layerWidth;
        this.layerHeight = layerHeight;
        this.worldDistance = Math.max(0f, initialWorldDistance);

        for (int i = 0; i < LAYER_COUNT; i++) {
            layers[i] = new Texture(Gdx.files.internal("background/parallax" + (i + 1) + ".png"));
            layers[i].setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
            offsets[i] = worldDistance * SPEED_FACTORS[i] % layerWidth;
        }
    }

    void update(float worldScrollDistance) {
        if (worldScrollDistance <= 0f) {
            return;
        }
        worldDistance += worldScrollDistance;
        for (int i = 0; i < LAYER_COUNT; i++) {
            offsets[i] = (offsets[i] + worldScrollDistance * SPEED_FACTORS[i]) % layerWidth;
        }
    }

    float getWorldDistance() {
        return worldDistance;
    }

    void renderDistantLayers(SpriteBatch batch, Viewport viewport) {
        for (int i = LAYER_COUNT - 1; i >= 1; i--) {
            renderLayer(batch, viewport, i);
        }
    }

    void renderLayerBehindGround(SpriteBatch batch, Viewport viewport) {
        renderLayer(batch, viewport, 0);
    }

    private void renderLayer(SpriteBatch batch, Viewport viewport, int layerIndex) {
        float left = viewport.getCamera().position.x - viewport.getWorldWidth() * 0.5f;
        float x = left - offsets[layerIndex];
        batch.draw(layers[layerIndex], x, 0f, layerWidth, layerHeight);
        batch.draw(layers[layerIndex], x + layerWidth, 0f, layerWidth, layerHeight);
    }

    void dispose() {
        for (int i = 0; i < layers.length; i++) {
            if (layers[i] != null) {
                layers[i].dispose();
                layers[i] = null;
            }
        }
    }
}
