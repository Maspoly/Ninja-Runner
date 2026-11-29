package br.edu.ufersa.ninja.world;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import br.edu.ufersa.ninja.entities.Entity;
import br.edu.ufersa.ninja.entities.MyList.MyList;
import br.edu.ufersa.ninja.entities.objects.Coin;
import br.edu.ufersa.ninja.entities.objects.Enemy;
import br.edu.ufersa.ninja.entities.objects.Floor;
import br.edu.ufersa.ninja.entities.objects.Heart;
import br.edu.ufersa.ninja.entities.objects.Item;
import br.edu.ufersa.ninja.entities.objects.Jutsu;
import br.edu.ufersa.ninja.entities.objects.Platform;
import br.edu.ufersa.ninja.entities.objects.Shield;
import br.edu.ufersa.ninja.entities.objects.Spike;

public class Mapper {
    private static final int CHUNKS_AHEAD = 2;
    private static final float COIN_VERTICAL_OFFSET = 16f;

    public static final float SPIKE_16_HITBOX_OFFSET_X = 1f;
    public static final float SPIKE_16_HITBOX_OFFSET_Y = 0f;
    public static final float SPIKE_16_HITBOX_WIDTH = 14f;
    public static final float SPIKE_16_HITBOX_HEIGHT = 13f;

    public static final float SPIKE_17_HITBOX_OFFSET_X = 1f;
    public static final float SPIKE_17_HITBOX_OFFSET_Y = 0f;
    public static final float SPIKE_17_HITBOX_WIDTH = 14f;
    public static final float SPIKE_17_HITBOX_HEIGHT = 9f;

    public static final float SPIKE_18_HITBOX_OFFSET_X = 2f;
    public static final float SPIKE_18_HITBOX_OFFSET_Y = 0f;
    public static final float SPIKE_18_HITBOX_WIDTH = 12f;
    public static final float SPIKE_18_HITBOX_HEIGHT = 9f;

    public static final float SPIKE_19_HITBOX_OFFSET_X = 1f;
    public static final float SPIKE_19_HITBOX_OFFSET_Y = 0f;
    public static final float SPIKE_19_HITBOX_WIDTH = 14f;
    public static final float SPIKE_19_HITBOX_HEIGHT = 6f;

    public static final float SPIKE_20_HITBOX_OFFSET_X = 4f;
    public static final float SPIKE_20_HITBOX_OFFSET_Y = 0f;
    public static final float SPIKE_20_HITBOX_WIDTH = 8f;
    public static final float SPIKE_20_HITBOX_HEIGHT = 6f;

    private ChunkNode current;
    private WorldGenerator worldGenerator;
    private float worldOffsetX;
    private int[] spikeCoordinateKeys = new int[0];
    private int[] spikeTileIndices = new int[0];
    private long[] removedEnemySpawnKeys = new long[0];
    private float[] removedEnemySpawnX = new float[0];
    private long[] collectedCoinSpawnKeys = new long[0];
    private float[] collectedCoinSpawnX = new float[0];
    private long[] collectedItemSpawnKeys = new long[0];
    private float[] collectedItemSpawnX = new float[0];

    public Mapper(WorldGenerator worldGenerator) {
        this.worldGenerator = worldGenerator;
        worldGenerator.generateChunk();
        this.current = worldGenerator.getFirst();
        this.worldOffsetX = 0;
    }

    public void moveToNextChunk() {
        if (current.getNext() != null) {
            current = current.getNext();
        } else {
            worldGenerator.generateChunk();
            current = current.getNext();
        }
    }

    public void drawChunk(SpriteBatch batch, MyList<Entity> colliders) {
        drawChunk(batch, colliders, true, 0f);
    }

    public void drawChunk(SpriteBatch batch, MyList<Entity> colliders, boolean createEntities) {
        drawChunk(batch, colliders, createEntities, 0f);
    }

    public void drawChunk(SpriteBatch batch, MyList<Entity> colliders, boolean createEntities, float delta) {
        ChunkNode node = worldGenerator.getFirst();
        while (node != null) {
            Chunk chunk = node.getChunkFlipped();
            for (int y = 0; y < chunk.height; y++) {
                for (int x = 0; x < chunk.width; x++) {
                    if (chunk.chunk[y][x] == ChunkElement.FLOOR.ordinal()) {
                        drawGround(batch, node, chunk, x, y, colliders, createEntities);
                    } else if ((chunk.chunk[y][x] == ChunkElement.AIR.ordinal())) {
                        batch.draw(ChunkToTile.getTile(63),
                                x * 16 + chunk.getSection() * chunk.width * 16 - worldOffsetX, y * 16);
                    } else if ((chunk.chunk[y][x] == ChunkElement.PLATFORM.ordinal())) {
                        drawPlatform(batch, node, chunk, x, y, colliders, createEntities);
                    } else if ((chunk.chunk[y][x] == ChunkElement.SPIKE.ordinal())) {
                        drawSpike(batch, node, chunk, x, y, colliders, createEntities);
                    } else if ((chunk.chunk[y][x] == ChunkElement.ENEMY.ordinal())) {
                        universalDrawChunkTest(batch, chunk, x, y, 21, colliders, Enemy.class, createEntities);
                    } else if (chunk.chunk[y][x] == ChunkElement.COIN.ordinal()) {
                        drawCoin(batch, chunk, x, y, colliders, createEntities, delta);
                    } else if (isMapItem(chunk.chunk[y][x])) {
                        drawMapItem(batch, chunk, x, y, colliders, createEntities, delta);
                    }
                }
            }
            node = node.getNext();
        }
    }

    private int randomElement(int... elements) {
        int randomIndex = (int) (Math.random() * elements.length);
        return elements[randomIndex];
    }

    public void drawPlatform(SpriteBatch batch, ChunkNode node, Chunk chunk, int x, int y,
            MyList<Entity> colliders, boolean createEntities) {
        if (chunk.chunk[y][x] != ChunkElement.PLATFORM.ordinal()) {
            return;
        }
        int tile;
        if (getNextElement(node, x, y) == ChunkElement.AIR.ordinal()) {
            if (getPreviousElement(node, x, y) == ChunkElement.AIR.ordinal()) {
                tile = 6;
            } else {
                tile = 7;
            }
        } else if (getPreviousElement(node, x, y) == ChunkElement.AIR.ordinal()) {
            tile = 5;
        } else {
            tile = 6;
        }
        drawPlatformTile(batch, node, chunk, x, y, tile, colliders, createEntities);
    }

    public void drawPlatform(SpriteBatch batch, ChunkNode node, Chunk chunk, int x, int y) {
        drawPlatform(batch, node, chunk, x, y, new MyList<Entity>(), false);
    }

    public void drawSpike(SpriteBatch batch, ChunkNode node, Chunk chunk, int x, int y,
            MyList<Entity> colliders, boolean createEntities) {
        if (chunk.chunk[y][x] != ChunkElement.SPIKE.ordinal()) {
            return;
        }
        int coordinateKey = x + chunk.getSection() * chunk.width;
        int savedTile = getSpikeTile(coordinateKey);
        if (savedTile >= 0) {
            drawSpikeTile(batch, chunk, x, y, savedTile, colliders, createEntities);
        } else if (getNextElement(node, x, y) == ChunkElement.AIR.ordinal()) {
            if (getPreviousElement(node, x, y) == ChunkElement.AIR.ordinal()) {
                int index = randomElement(16, 17, 18, 19, 20);
                storeSpikeTile(coordinateKey, index);
                drawSpikeTile(batch, chunk, x, y, index, colliders, createEntities);
            }
        }
    }

    public void drawSpike(SpriteBatch batch, ChunkNode node, Chunk chunk, int x, int y) {
        drawSpike(batch, node, chunk, x, y, new MyList<Entity>(), false);
    }

    private void drawPlatformTile(SpriteBatch batch, ChunkNode node, Chunk chunk, int x, int y,
            int tile, MyList<Entity> colliders, boolean createEntities) {
        float worldX = (x + chunk.getSection() * chunk.width) * 16f;
        float offsetX = worldX - worldOffsetX;
        float posY = y * 16f;
        if (offsetX + 16f < 0f || offsetX >= 320f) {
            return;
        }

        Platform platform = colliders == null ? null : findPlatform(colliders, worldX, posY);
        if (platform == null && createEntities) {
            boolean sequenceStart = getPreviousElement(node, x, y) != ChunkElement.PLATFORM.ordinal();
            platform = new Platform(offsetX, posY, 16f, 16f, sequenceStart);
            platform.setSpawnPosition(worldX, posY);
            colliders.add(platform);
        }
        if (platform != null) {
            platform.updateTilePosition(offsetX, posY);
        }
        batch.draw(ChunkToTile.getTile(tile), offsetX, posY);
    }

    private void drawSpikeTile(SpriteBatch batch, Chunk chunk, int x, int y, int tile,
            MyList<Entity> colliders, boolean createEntities) {
        float worldX = (x + chunk.getSection() * chunk.width) * 16f;
        float offsetX = worldX - worldOffsetX;
        float posY = y * 16f;
        if (offsetX + 16f >= 0f && offsetX < 320f) {
            Spike spike = colliders == null ? null : findSpike(colliders, worldX, posY);
            if (spike == null && createEntities) {
                spike = createSpike(offsetX, posY, tile);
                spike.setSpawnPosition(worldX, posY);
                colliders.add(spike);
            }
            if (spike != null) {
                spike.updateTilePosition(offsetX, posY);
            }
            batch.draw(ChunkToTile.getTile(tile), offsetX, posY);
        }
    }

    private Spike createSpike(float x, float y, int tile) {
        switch (tile) {
            case 16:
                return new Spike(x, y, 16f, 16f, tile, SPIKE_16_HITBOX_OFFSET_X, SPIKE_16_HITBOX_OFFSET_Y,
                        SPIKE_16_HITBOX_WIDTH, SPIKE_16_HITBOX_HEIGHT);
            case 17:
                return new Spike(x, y, 16f, 16f, tile, SPIKE_17_HITBOX_OFFSET_X, SPIKE_17_HITBOX_OFFSET_Y,
                        SPIKE_17_HITBOX_WIDTH, SPIKE_17_HITBOX_HEIGHT);
            case 18:
                return new Spike(x, y, 16f, 16f, tile, SPIKE_18_HITBOX_OFFSET_X, SPIKE_18_HITBOX_OFFSET_Y,
                        SPIKE_18_HITBOX_WIDTH, SPIKE_18_HITBOX_HEIGHT);
            case 19:
                return new Spike(x, y, 16f, 16f, tile, SPIKE_19_HITBOX_OFFSET_X, SPIKE_19_HITBOX_OFFSET_Y,
                        SPIKE_19_HITBOX_WIDTH, SPIKE_19_HITBOX_HEIGHT);
            default:
                return new Spike(x, y, 16f, 16f, tile, SPIKE_20_HITBOX_OFFSET_X, SPIKE_20_HITBOX_OFFSET_Y,
                        SPIKE_20_HITBOX_WIDTH, SPIKE_20_HITBOX_HEIGHT);
        }
    }

    private Platform findPlatform(MyList<Entity> colliders, float worldX, float worldY) {
        for (int i = 0; i < colliders.size(); i++) {
            Entity entity = colliders.get(i);
            if (entity instanceof Platform && ((Platform) entity).hasSpawnPosition(worldX, worldY)) {
                return (Platform) entity;
            }
        }
        return null;
    }

    private Spike findSpike(MyList<Entity> colliders, float worldX, float worldY) {
        for (int i = 0; i < colliders.size(); i++) {
            Entity entity = colliders.get(i);
            if (entity instanceof Spike && ((Spike) entity).hasSpawnPosition(worldX, worldY)) {
                return (Spike) entity;
            }
        }
        return null;
    }

    private Coin findCoin(MyList<Entity> colliders, float worldX, float worldY) {
        for (int i = 0; i < colliders.size(); i++) {
            Entity entity = colliders.get(i);
            if (entity instanceof Coin && ((Coin) entity).hasSpawnPosition(worldX, worldY)) {
                return (Coin) entity;
            }
        }
        return null;
    }

    private Item findMapItem(MyList<Entity> colliders, float worldX, float worldY) {
        for (int i = 0; i < colliders.size(); i++) {
            Entity entity = colliders.get(i);
            if (entity instanceof Item && !(entity instanceof Coin)
                    && ((Item) entity).hasSpawnPosition(worldX, worldY)) {
                return (Item) entity;
            }
        }
        return null;
    }

    private void drawMapItem(SpriteBatch batch, Chunk chunk, int x, int y,
            MyList<Entity> colliders, boolean createEntities, float delta) {
        int element = chunk.chunk[y][x];
        int tile = mapItemTile(element);
        float worldX = (x + chunk.getSection() * chunk.width) * 16f;
        float worldY = y * 16f;
        float offsetX = worldX - worldOffsetX;
        long spawnKey = enemySpawnKey(worldX, worldY);

        if (isCollectedMapItem(spawnKey) || offsetX + 16f < 0f || offsetX >= 320f) {
            if (isCollectedMapItem(spawnKey)) {
                batch.draw(ChunkToTile.getTile(63), offsetX, worldY);
            }
            return;
        }

        Item item = colliders == null ? null : findMapItem(colliders, worldX, worldY);
        if (item == null && createEntities && colliders != null) {
            item = createMapItem(element, offsetX, worldY);
            item.setSpawnPosition(worldX, worldY);
            colliders.add(item);
        }
        if (item != null && item.isCollected()) {
            rememberCollectedMapItem(spawnKey, worldX);
            colliders.remove(item);
            batch.draw(ChunkToTile.getTile(63), offsetX, worldY);
            return;
        }
        float visualY = worldY;
        if (item != null) {
            item.updateTilePosition(offsetX, worldY);
            visualY = item.advanceFloat(delta);
        }
        drawCollectibleTile(batch, tile, offsetX, visualY);
    }

    private void drawCollectibleTile(SpriteBatch batch, int tile, float x, float y) {
        TextureRegion region = ChunkToTile.getTile(tile);
        batch.draw(
                region,
                Math.round(x),
                Math.round(y),
                region.getRegionWidth(),
                region.getRegionHeight());
    }

    private boolean isMapItem(int element) {
        return element == ChunkElement.SHIELD.ordinal()
                || element == ChunkElement.HEART.ordinal()
                || element == ChunkElement.JUTSU.ordinal();
    }

    private int mapItemTile(int element) {
        if (element == ChunkElement.SHIELD.ordinal()) {
            return 32;
        }
        if (element == ChunkElement.HEART.ordinal()) {
            return 33;
        }
        return 34;
    }

    private Item createMapItem(int element, float x, float y) {
        if (element == ChunkElement.SHIELD.ordinal()) {
            return new Shield(x, y, 16f, 16f);
        }
        if (element == ChunkElement.HEART.ordinal()) {
            return new Heart(x, y, 16f, 16f);
        }
        return new Jutsu(x, y, 16f, 16f);
    }

    private boolean isCollectedMapItem(long spawnKey) {
        for (long key : collectedItemSpawnKeys) {
            if (key == spawnKey) {
                return true;
            }
        }
        return false;
    }

    private void rememberCollectedMapItem(long spawnKey, float spawnX) {
        if (isCollectedMapItem(spawnKey)) {
            return;
        }
        int size = collectedItemSpawnKeys.length;
        long[] keys = new long[size + 1];
        float[] spawnXs = new float[size + 1];
        System.arraycopy(collectedItemSpawnKeys, 0, keys, 0, size);
        System.arraycopy(collectedItemSpawnX, 0, spawnXs, 0, size);
        keys[size] = spawnKey;
        spawnXs[size] = spawnX;
        collectedItemSpawnKeys = keys;
        collectedItemSpawnX = spawnXs;
    }

    private void pruneCollectedMapItems() {
        int index = 0;
        while (index < collectedItemSpawnKeys.length) {
            if (collectedItemSpawnX[index] + 16f < worldOffsetX) {
                int newSize = collectedItemSpawnKeys.length - 1;
                long[] keys = new long[newSize];
                float[] spawnXs = new float[newSize];
                System.arraycopy(collectedItemSpawnKeys, 0, keys, 0, index);
                System.arraycopy(collectedItemSpawnX, 0, spawnXs, 0, index);
                System.arraycopy(collectedItemSpawnKeys, index + 1, keys, index, newSize - index);
                System.arraycopy(collectedItemSpawnX, index + 1, spawnXs, index, newSize - index);
                collectedItemSpawnKeys = keys;
                collectedItemSpawnX = spawnXs;
            } else {
                index++;
            }
        }
    }

    private boolean isCollectedCoin(long spawnKey) {
        for (long collectedKey : collectedCoinSpawnKeys) {
            if (collectedKey == spawnKey) {
                return true;
            }
        }
        return false;
    }

    private void rememberCollectedCoin(long spawnKey, float spawnX) {
        if (isCollectedCoin(spawnKey)) {
            return;
        }
        int size = collectedCoinSpawnKeys.length;
        long[] newKeys = new long[size + 1];
        float[] newSpawnX = new float[size + 1];
        System.arraycopy(collectedCoinSpawnKeys, 0, newKeys, 0, size);
        System.arraycopy(collectedCoinSpawnX, 0, newSpawnX, 0, size);
        newKeys[size] = spawnKey;
        newSpawnX[size] = spawnX;
        collectedCoinSpawnKeys = newKeys;
        collectedCoinSpawnX = newSpawnX;
    }

    private void removeCollectedCoin(int index) {
        int newSize = collectedCoinSpawnKeys.length - 1;
        long[] newKeys = new long[newSize];
        float[] newSpawnX = new float[newSize];
        System.arraycopy(collectedCoinSpawnKeys, 0, newKeys, 0, index);
        System.arraycopy(collectedCoinSpawnX, 0, newSpawnX, 0, index);
        System.arraycopy(collectedCoinSpawnKeys, index + 1, newKeys, index, newSize - index);
        System.arraycopy(collectedCoinSpawnX, index + 1, newSpawnX, index, newSize - index);
        collectedCoinSpawnKeys = newKeys;
        collectedCoinSpawnX = newSpawnX;
    }

    private void pruneCollectedCoins() {
        int index = 0;
        while (index < collectedCoinSpawnKeys.length) {
            if (collectedCoinSpawnX[index] + 16f < worldOffsetX) {
                removeCollectedCoin(index);
            } else {
                index++;
            }
        }
    }

    private void drawCoin(SpriteBatch batch, Chunk chunk, int x, int y, MyList<Entity> colliders,
            boolean createEntities, float delta) {
        float worldX = (x + chunk.getSection() * chunk.width) * 16f;
        float worldY = y * 16f;
        float coinY = worldY + COIN_VERTICAL_OFFSET;
        float offsetX = worldX - worldOffsetX;
        long spawnKey = enemySpawnKey(worldX, worldY);
        if (isCollectedCoin(spawnKey) || offsetX + 16f < 0f || offsetX >= 320f) {
            return;
        }

        Coin coin = colliders == null ? null : findCoin(colliders, worldX, worldY);
        if (coin == null && createEntities && colliders != null) {
            coin = new Coin(offsetX + 2f, coinY + 2f, 12f, 12f);
            coin.setSpawnPosition(worldX, worldY);
            colliders.add(coin);
        }
        if (coin != null && coin.isCollected()) {
            rememberCollectedCoin(spawnKey, worldX);
            coin.dispose();
            colliders.remove(coin);
            return;
        }
        if (coin != null) {
            coin.updateTilePosition(offsetX + 2f, coinY + 2f);
            coin.advanceAnimation(delta);
        }
        TextureRegion coinRegion = ChunkToTile.getTile(
                coin == null ? 35 : coin.getCurrentTileIndex());
        batch.draw(
                coinRegion,
                Math.round(offsetX),
                Math.round(coinY),
                coinRegion.getRegionWidth(),
                coinRegion.getRegionHeight());
    }

    private int getSpikeTile(int coordinateKey) {
        for (int i = 0; i < spikeCoordinateKeys.length; i++) {
            if (spikeCoordinateKeys[i] == coordinateKey) {
                return spikeTileIndices[i];
            }
        }
        return -1;
    }

    private void storeSpikeTile(int coordinateKey, int tile) {
        if (getSpikeTile(coordinateKey) >= 0) {
            return;
        }
        int size = spikeCoordinateKeys.length;
        int[] newKeys = new int[size + 1];
        int[] newTiles = new int[size + 1];
        System.arraycopy(spikeCoordinateKeys, 0, newKeys, 0, size);
        System.arraycopy(spikeTileIndices, 0, newTiles, 0, size);
        newKeys[size] = coordinateKey;
        newTiles[size] = tile;
        spikeCoordinateKeys = newKeys;
        spikeTileIndices = newTiles;
    }

    private boolean isRemovedEnemySpawn(long spawnKey) {
        for (long removedEnemySpawnKey : removedEnemySpawnKeys) {
            if (removedEnemySpawnKey == spawnKey) {
                return true;
            }
        }
        return false;
    }

    private void addRemovedEnemySpawn(long spawnKey, float spawnX) {
        if (isRemovedEnemySpawn(spawnKey)) {
            return;
        }
        int size = removedEnemySpawnKeys.length;
        long[] newKeys = new long[size + 1];
        float[] newSpawnX = new float[size + 1];
        System.arraycopy(removedEnemySpawnKeys, 0, newKeys, 0, size);
        System.arraycopy(removedEnemySpawnX, 0, newSpawnX, 0, size);
        newKeys[size] = spawnKey;
        newSpawnX[size] = spawnX;
        removedEnemySpawnKeys = newKeys;
        removedEnemySpawnX = newSpawnX;
    }

    private void pruneSpikeTiles() {
        int index = 0;
        while (index < spikeCoordinateKeys.length) {
            if ((spikeCoordinateKeys[index] + 1) * 16f < worldOffsetX) {
                removeSpikeTile(index);
            } else {
                index++;
            }
        }
    }

    private void removeSpikeTile(int index) {
        int newSize = spikeCoordinateKeys.length - 1;
        int[] newKeys = new int[newSize];
        int[] newTiles = new int[newSize];
        System.arraycopy(spikeCoordinateKeys, 0, newKeys, 0, index);
        System.arraycopy(spikeTileIndices, 0, newTiles, 0, index);
        System.arraycopy(spikeCoordinateKeys, index + 1, newKeys, index, newSize - index);
        System.arraycopy(spikeTileIndices, index + 1, newTiles, index, newSize - index);
        spikeCoordinateKeys = newKeys;
        spikeTileIndices = newTiles;
    }

    private void removeRemovedEnemySpawn(int index) {
        int newSize = removedEnemySpawnKeys.length - 1;
        long[] newKeys = new long[newSize];
        float[] newSpawnX = new float[newSize];
        System.arraycopy(removedEnemySpawnKeys, 0, newKeys, 0, index);
        System.arraycopy(removedEnemySpawnX, 0, newSpawnX, 0, index);
        System.arraycopy(removedEnemySpawnKeys, index + 1, newKeys, index, newSize - index);
        System.arraycopy(removedEnemySpawnX, index + 1, newSpawnX, index, newSize - index);
        removedEnemySpawnKeys = newKeys;
        removedEnemySpawnX = newSpawnX;
    }

    public void drawGround(SpriteBatch batch, ChunkNode node, Chunk chunk, int x, int y,
            MyList<Entity> colliders) {
        drawGround(batch, node, chunk, x, y, colliders, true);
    }

    private void drawGround(SpriteBatch batch, ChunkNode node, Chunk chunk, int x, int y,
            MyList<Entity> colliders, boolean createEntities) {
        if (chunk.chunk[y][x] != ChunkElement.FLOOR.ordinal()) {
            return;
        }
        int elementAbove = chunk.chunk[y + 1][x];
        if (elementAbove == ChunkElement.AIR.ordinal()
                || elementAbove == ChunkElement.COIN.ordinal()
                || isMapItem(elementAbove)) {
            if (getNextElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                if (getPreviousElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                    universalDrawChunkTest(batch, chunk, x, y, 3, colliders, Floor.class, createEntities);
                } else {
                    universalDrawChunkTest(batch, chunk, x, y, 2, colliders, Floor.class, createEntities);
                }
            } else if (getPreviousElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                if (getNextElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                    universalDrawChunkTest(batch, chunk, x, y, 3, colliders, Floor.class, createEntities);
                } else {
                    universalDrawChunkTest(batch, chunk, x, y, 0, colliders, Floor.class, createEntities);
                }
            } else {
                universalDrawChunkTest(batch, chunk, x, y, 1, colliders, Floor.class, createEntities);
            }
            return;
        } else if (chunk.chunk[y + 1][x] == ChunkElement.SPIKE.ordinal()
                || chunk.chunk[y + 1][x] == ChunkElement.ENEMY.ordinal()) {
            if (getNextElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                if (getPreviousElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                    universalDrawChunkTest(batch, chunk, x, y, 27, colliders, Floor.class, createEntities);
                } else {
                    universalDrawChunkTest(batch, chunk, x, y, 26, colliders, Floor.class, createEntities);
                }
            } else if (getPreviousElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                if (getNextElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                    universalDrawChunkTest(batch, chunk, x, y, 27, colliders, Floor.class, createEntities);
                } else {
                    universalDrawChunkTest(batch, chunk, x, y, 24, colliders, Floor.class, createEntities);
                }
            } else {
                universalDrawChunkTest(batch, chunk, x, y, 25, colliders, Floor.class, createEntities);
            }
            return;
        } else {
            if (getNextElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                if (getPreviousElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                    universalDrawChunkTest(batch, chunk, x, y, 11, colliders, Floor.class, createEntities);
                } else {
                    universalDrawChunkTest(batch, chunk, x, y, 10, colliders, Floor.class, createEntities);
                }
            } else if (getPreviousElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                if (getNextElement(node, x, y) == ChunkElement.HOLE.ordinal()) {
                    universalDrawChunkTest(batch, chunk, x, y, 11, colliders, Floor.class, createEntities);
                } else {
                    universalDrawChunkTest(batch, chunk, x, y, 8, colliders, Floor.class, createEntities);
                }
            } else {
                universalDrawChunkTest(batch, chunk, x, y, 9, colliders, Floor.class, createEntities);
            }
        }
    }

    public int getNextElement(ChunkNode node, int x, int y) {
        if (node == null) {
            return 0;
        }
        if (x >= node.getChunk().width - 1) {
            return node.getNext() != null ? getNextElement(node.getNext(), x - node.getChunk().width, y) : 0;
        }
        Chunk chunk = node.getChunkFlipped();
        return chunk.chunk[y][x + 1];
    }

    public int getPreviousElement(ChunkNode node, int x, int y) {
        if (node == null) {
            return 0;
        }
        if (x <= 0) {
            return node.getPrevious() != null ? getPreviousElement(node.getPrevious(), x + node.getChunk().width, y)
                    : 0;
        }
        Chunk chunk = node.getChunkFlipped();
        return chunk.chunk[y][x - 1];
    }

    public void incrementWorldOffsetX(float dx, MyList<Entity> colliders) {
        this.worldOffsetX += dx;
        for (int i = 0; i < colliders.size(); i++) {
            Entity entity = colliders.get(i);
            if (entity instanceof Floor) {
                entity.update(entity.getCurrentPos().x - dx, entity.getCurrentPos().y);
            } else if (entity instanceof Enemy) {
                ((Enemy) entity).scrollWithWorld(dx);
            } else if (entity instanceof Platform) {
                entity.update(entity.getCurrentPos().x - dx, entity.getCurrentPos().y);
            } else if (entity instanceof Spike) {
                ((Spike) entity).updateTilePosition(
                        entity.getCurrentPos().x - dx, entity.getCurrentPos().y);
            } else if (entity instanceof Coin) {
                ((Coin) entity).updateTilePosition(
                        entity.getCurrentPos().x - dx, entity.getCurrentPos().y);
            } else if (entity instanceof Item) {
                ((Item) entity).updateTilePosition(
                        entity.getCurrentPos().x - dx, entity.getCurrentPos().y);
            }
        }
    }

    public void ensureChunksAhead(float viewportWidth) {
        ChunkNode lastNode = worldGenerator.getLast();
        if (lastNode == null) {
            worldGenerator.generateChunk();
            lastNode = worldGenerator.getLast();
        }

        int chunkPixelWidth = lastNode.getChunk().width * 16;
        float requiredRightEdge = worldOffsetX + viewportWidth + chunkPixelWidth * CHUNKS_AHEAD;
        while ((lastNode.getChunk().getSection() + 1) * chunkPixelWidth < requiredRightEdge) {
            worldGenerator.generateChunk();
            lastNode = worldGenerator.getLast();
        }
    }

    public void universalDrawChunk(SpriteBatch batch, Chunk chunk, int x, int y, int tile) {
        float offsetX = (x * 16 + chunk.getSection() * chunk.width * 16) - worldOffsetX;
        batch.draw(ChunkToTile.getTile(tile), offsetX, y * 16);
    }

    public void universalDrawChunkTest(SpriteBatch batch, Chunk chunk, int x, int y, int tile,
            MyList<Entity> colliders, Class<? extends Entity> entityClass) {
        universalDrawChunkTest(batch, chunk, x, y, tile, colliders, entityClass, true);
    }

    private void universalDrawChunkTest(SpriteBatch batch, Chunk chunk, int x, int y, int tile,
            MyList<Entity> colliders, Class<? extends Entity> entityClass, boolean createEntities) {
        float worldX = x * 16 + chunk.getSection() * chunk.width * 16;
        float offsetX = worldX - worldOffsetX;
        float posY = y * 16;

        if (offsetX + 16f >= 0f && offsetX < 320f) {
            long enemySpawnKey = enemySpawnKey(worldX, posY);
            if (entityClass == Enemy.class && isRemovedEnemySpawn(enemySpawnKey)) {
                batch.draw(ChunkToTile.getTile(63), offsetX, posY);
                return;
            }

            Entity targetEntity = null;

            for (int i = 0; i < colliders.size(); i++) {
                Entity e = colliders.get(i);
                if (entityClass.isInstance(e)
                        && (entityClass != Enemy.class
                                ? Math.abs(e.getCurrentPos().x - offsetX) < 2f
                                        && Math.abs(e.getCurrentPos().y - posY) < 2f
                                : ((Enemy) e).hasSpawnPosition(worldX, posY))) {
                    targetEntity = e;
                    break;
                }
            }

            if (targetEntity == null && createEntities) {
                try {
                    Entity newEntity = entityClass
                            .getDeclaredConstructor(float.class, float.class, float.class, float.class)
                            .newInstance(offsetX, posY, 16f, 16f);
                    if (newEntity instanceof Enemy) {
                        ((Enemy) newEntity).setSpawnPosition(worldX, posY);
                    }
                    colliders.add(newEntity);
                    targetEntity = newEntity;
                } catch (ReflectiveOperationException e) {
                    throw new RuntimeException("Erro ao criar instância de " + entityClass.getSimpleName(), e);
                }
            }

            if (targetEntity == null) {
                batch.draw(ChunkToTile.getTile(tile), offsetX, posY);
                return;
            }

            if (targetEntity instanceof Enemy enemy) {
                if (enemy.isAlive() || enemy.shouldRenderHitEffect()) {
                    enemy.render(batch);
                } else {
                    batch.draw(ChunkToTile.getTile(63), offsetX, posY);
                }
                return;
            }

            targetEntity.update(offsetX, posY);
        }

        batch.draw(ChunkToTile.getTile(tile), offsetX, posY);
    }

    public void removeOffscreenFloors(MyList<Entity> colliders) {
        int i = 0;
        while (i < colliders.size()) {
            Entity entity = colliders.get(i);
            boolean offscreen = false;
            if (entity instanceof Enemy) {
                Enemy enemy = (Enemy) entity;
                offscreen = (enemy.isFalling()
                        && entity.hitbox.box.y + entity.hitbox.box.height < -200f)
                        || enemy.getSpawnWorldX() - worldOffsetX + entity.hitbox.box.width < 0f;
                if (offscreen && enemy.hasSpawnPosition(enemy.getSpawnWorldX(), enemy.getSpawnWorldY())) {
                    long spawnKey = enemySpawnKey(enemy.getSpawnWorldX(), enemy.getSpawnWorldY());
                    addRemovedEnemySpawn(spawnKey, enemy.getSpawnWorldX());
                }
            } else if (entity instanceof Coin) {
                Coin coin = (Coin) entity;
                offscreen = coin.isCollected()
                        || entity.hitbox.box.x + entity.hitbox.box.width < 0f;
                if (coin.isCollected()) {
                    rememberCollectedCoin(
                            enemySpawnKey(coin.getSpawnWorldX(), coin.getSpawnWorldY()),
                            coin.getSpawnWorldX());
                }
            } else if (entity instanceof Item) {
                Item item = (Item) entity;
                offscreen = item.isCollected()
                        || entity.hitbox.box.x + entity.hitbox.box.width < 0f;
                if (item.isCollected()) {
                    rememberCollectedMapItem(
                            enemySpawnKey(item.getSpawnWorldX(), item.getSpawnWorldY()),
                            item.getSpawnWorldX());
                }
            } else if (entity != null && entity.hitbox != null) {
                offscreen = entity.hitbox.box.x + entity.hitbox.box.width < 0f;
            }
            if (offscreen) {
                if (!(entity instanceof Item && ((Item) entity).isCollected())) {
                    entity.dispose();
                }
                colliders.remove(entity);
                continue;
            }
            i++;
        }

        int removedIndex = 0;
        while (removedIndex < removedEnemySpawnKeys.length) {
            if (removedEnemySpawnX[removedIndex] + 16f < worldOffsetX) {
                removeRemovedEnemySpawn(removedIndex);
            } else {
                removedIndex++;
            }
        }
        pruneSpikeTiles();
        pruneCollectedCoins();
        pruneCollectedMapItems();

        ChunkNode firstNode = worldGenerator.getFirst();
        while (firstNode != null) {
            Chunk c = firstNode.getChunk();
            float chunkRightEdge = (c.getSection() + 1) * c.width * 16 - worldOffsetX;
            if (chunkRightEdge < 0f) {
                worldGenerator.removeFirstChunk();
                firstNode = worldGenerator.getFirst();
            } else {
                break;
            }
        }
    }

    private long enemySpawnKey(float worldX, float worldY) {
        long tileX = Math.round(worldX / 16f);
        long tileY = Math.round(worldY / 16f);
        return (tileX << 32) ^ (tileY & 0xffffffffL);
    }
}
