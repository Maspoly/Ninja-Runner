package br.edu.ufersa.ninja.world;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

public class ChunkToTile extends ApplicationAdapter {
    private static final Texture tileTexture = createTileTexture();
    private static final TextureRegion[][] tileSet = TextureRegion.split(tileTexture, 16, 16);

    private static Texture createTileTexture() {
        Texture texture = new Texture("assets/tile/tileset.png");
        texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        return texture;
    }

    private ChunkToTile() {
        // Construtor privado para evitar instâncias
    }

    public static TextureRegion getTile(int tileIndex) {
        int tilesPerRow = 8; // Número de tiles por linha no tileset
        int row = tileIndex / tilesPerRow;
        int col = tileIndex % tilesPerRow;
        return tileSet[row][col];
    }

    @Override
    public void dispose() {
        tileTexture.dispose();
    }
}
