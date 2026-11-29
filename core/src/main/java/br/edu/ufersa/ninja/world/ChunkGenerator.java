package br.edu.ufersa.ninja.world;

public class ChunkGenerator {
    private static final int MAX_SPIKES_PER_CHUNK = 2;
    private static final int MAX_ENEMIES_PER_CHUNK = 2;
    private static final int MAX_COINS_PER_CHUNK = 3;
    private static final int MAX_ITEMS_PER_CHUNK = 1;
    private static final double ITEM_SPAWN_CHANCE = 0.02;
    private static final int MAX_COIN_RUN_LENGTH = 3;
    private static final int MIN_COIN_RUN_GAP = 4;
    private static final double COIN_RUN_CHANCE = 0.24;

    private int width;
    private int height;
    private int currentColumn;
    private Chunk chunk;
    private Chunk previousChunk;
    private int coinRunRemaining;
    private int coinRunY;
    private int coinSpacingRemaining;
    private final boolean allowSpecialItemSpawn;

    public ChunkGenerator(int width, int height, Chunk previousChunk) {
        this(width, height, previousChunk, true);
    }

    public ChunkGenerator(int width, int height, Chunk previousChunk, boolean allowSpecialItemSpawn) {
        this.width = width;
        this.height = height;
        this.previousChunk = previousChunk;
        this.allowSpecialItemSpawn = allowSpecialItemSpawn;
        currentColumn = 0;
        chunk = new Chunk(width, height);
        chunk.incrementSection(previousChunk);
        coinRunRemaining = 0;
        coinRunY = -1;
        coinSpacingRemaining = countTrailingCoins(previousChunk) > 0
                ? MIN_COIN_RUN_GAP
                : 0;
    }

    public void generateColumn() {
        if (currentColumn >= width) {
            return;
        }

        // Limpa a coluna para evitar sobras entre linhas
        for (int y = 0; y < height; y++) {
            chunk.chunk[y][currentColumn] = ChunkElement.AIR.ordinal();
        }

        // 1. Plataforma (y = 1) com mínimo de 2 em conjunto
        ChunkElement platform = createPlatform(1);
        chunk.chunk[1][currentColumn] = platform.ordinal();

        // 2. Chão (linha inferior) e subsolo imediato
        ChunkElement ground = createGround(height - 1, platform);
        chunk.chunk[height - 1][currentColumn] = ground.ordinal();
        chunk.chunk[height - 2][currentColumn] = ground.ordinal();
        chunk.chunk[height - 3][currentColumn] = ground.ordinal();

        // 3. Espinhos: poucos embaixo (y = 3), bem raros em cima na plataforma (y = 0)
        if (ground == ChunkElement.FLOOR) {
            ChunkElement groundSpike = createGroundSpike(3);
            chunk.chunk[3][currentColumn] = groundSpike.ordinal();
        }

        if (platform == ChunkElement.PLATFORM
                && chunk.chunk[3][currentColumn] != ChunkElement.SPIKE.ordinal()) {
            ChunkElement platformSpike = createPlatformSpike(0);
            chunk.chunk[0][currentColumn] = platformSpike.ordinal();
        }

        // 4. Inimigos: prioridade para a plataforma (y = 0), praticamente zero embaixo (y = 3)
        // Nunca permite inimigo embaixo (y = 3) se houver espinho em cima (y = 0)
        if (platform == ChunkElement.PLATFORM
                && chunk.chunk[0][currentColumn] == ChunkElement.AIR.ordinal()) {
            chunk.chunk[0][currentColumn] = createPlatformEnemy(0).ordinal();
        }

        if (ground == ChunkElement.FLOOR
                && chunk.chunk[3][currentColumn] == ChunkElement.AIR.ordinal()
                && chunk.chunk[0][currentColumn] != ChunkElement.SPIKE.ordinal()
                && getPreviousElement(0, 1) != ChunkElement.SPIKE.ordinal()) {
            chunk.chunk[3][currentColumn] = createGroundEnemy(3).ordinal();
        }

        if (coinRunRemaining > 0) {
            if (canPlaceCoin(coinRunY, ground, platform)) {
                placeCoin(coinRunY);
                coinRunRemaining--;
                if (coinRunRemaining == 0) {
                    endCoinRun();
                }
            } else {
                endCoinRun();
            }
        } else if (coinSpacingRemaining > 0) {
            coinSpacingRemaining--;
        } else if (chunk.getCount(ChunkElement.COIN) < MAX_COINS_PER_CHUNK
                && currentColumn <= width - MAX_COIN_RUN_LENGTH
                && Math.random() < COIN_RUN_CHANCE) {
            int coinY = chooseCoinRow(ground, platform);
            if (coinY >= 0) {
                placeCoin(coinY);
                coinRunY = coinY;
                coinRunRemaining = Math.min(
                        MAX_COIN_RUN_LENGTH - 1,
                        MAX_COINS_PER_CHUNK - chunk.getCount(ChunkElement.COIN));
                coinSpacingRemaining = MIN_COIN_RUN_GAP - 1;
            }
        }

        int itemCount = chunk.getCount(ChunkElement.SHIELD)
                + chunk.getCount(ChunkElement.HEART)
                + chunk.getCount(ChunkElement.JUTSU);
        if (allowSpecialItemSpawn
                && itemCount < MAX_ITEMS_PER_CHUNK
                && Math.random() < ITEM_SPAWN_CHANCE) {
            int itemY = chooseItemRow(ground, platform);
            if (itemY >= 0) {
                ChunkElement item = randomMapItem();
                chunk.chunk[itemY][currentColumn] = item.ordinal();
                chunk.incrementCount(item);
            }
        }

        currentColumn++;
    }

    private int chooseItemRow(ChunkElement ground, ChunkElement platform) {
        boolean groundAvailable = canPlaceItem(3, ground, platform);
        boolean platformAvailable = canPlaceItem(0, ground, platform);
        if (groundAvailable && platformAvailable) {
            return Math.random() < 0.7 ? 3 : 0;
        }
        if (groundAvailable) {
            return 3;
        }
        return platformAvailable ? 0 : -1;
    }

    private boolean canPlaceItem(int y, ChunkElement ground, ChunkElement platform) {
        if (y < 0 || y >= height || chunk.chunk[y][currentColumn] != ChunkElement.AIR.ordinal()) {
            return false;
        }
        if (y == 3) {
            return ground == ChunkElement.FLOOR && y < height - 3;
        }
        return y == 0 && platform == ChunkElement.PLATFORM;
    }

    private ChunkElement randomMapItem() {
        ChunkElement[] items = { ChunkElement.SHIELD, ChunkElement.HEART, ChunkElement.JUTSU };
        ChunkElement item = items[(int) (Math.random() * items.length)];
        return item;
    }

    private int chooseCoinRow(ChunkElement ground, ChunkElement platform) {
        boolean groundAvailable = canPlaceCoin(3, ground, platform);
        boolean platformAvailable = canPlaceCoin(0, ground, platform);
        if (groundAvailable && platformAvailable) {
            return Math.random() < 0.75 ? 3 : 0;
        }
        if (groundAvailable) {
            return 3;
        }
        return platformAvailable ? 0 : -1;
    }

    private boolean canPlaceCoin(int y, ChunkElement ground, ChunkElement platform) {
        if (y < 0 || y >= height || chunk.chunk[y][currentColumn] != ChunkElement.AIR.ordinal()) {
            return false;
        }
        if (y == 3) {
            return ground == ChunkElement.FLOOR && y < height - 3;
        }
        return y == 0 && platform == ChunkElement.PLATFORM;
    }

    private void placeCoin(int y) {
        chunk.chunk[y][currentColumn] = ChunkElement.COIN.ordinal();
        chunk.incrementCount(ChunkElement.COIN);
    }

    private void endCoinRun() {
        coinRunRemaining = 0;
        coinRunY = -1;
    }

    private int countTrailingCoins(Chunk sourceChunk) {
        if (sourceChunk == null) {
            return 0;
        }
        int count = 0;
        for (int x = sourceChunk.width - 1; x >= 0 && count < MAX_COIN_RUN_LENGTH; x--) {
            if (sourceChunk.chunk[0][x] == ChunkElement.COIN.ordinal()
                    || sourceChunk.chunk[3][x] == ChunkElement.COIN.ordinal()) {
                count++;
            } else {
                break;
            }
        }
        return count;
    }

    private ChunkElement randomElement(ChunkElement... elements) {
        int randomIndex = (int) (Math.random() * elements.length);
        chunk.incrementCount(elements[randomIndex]);
        return elements[randomIndex];
    }

    // Bem menos espinhos embaixo (~6% de chance, no máximo 1 por chunk)
    private ChunkElement createGroundSpike(int y) {
        if (chunk.chunk[height - 1][currentColumn] == ChunkElement.HOLE.ordinal()) {
            return randomElement(ChunkElement.AIR);
        }

        if (chunk.getCount(ChunkElement.SPIKE) >= MAX_SPIKES_PER_CHUNK) {
            return randomElement(ChunkElement.AIR);
        }

        if (getPreviousElement(y, 1) == ChunkElement.ENEMY.ordinal()
                || getPreviousElement(y, 1) == ChunkElement.SPIKE.ordinal()
                || getPreviousElement(y, 2) == ChunkElement.SPIKE.ordinal()
                || getPreviousElement(y, 3) == ChunkElement.SPIKE.ordinal()) {
            return randomElement(ChunkElement.AIR);
        }

        if (Math.random() < 0.07) {
            return randomElement(ChunkElement.SPIKE);
        }

        return randomElement(ChunkElement.AIR);
    }

    // Espinhos de plataforma continuam raros e respeitam o limite do chunk.
    private ChunkElement createPlatformSpike(int y) {
        if (chunk.getCount(ChunkElement.SPIKE) >= MAX_SPIKES_PER_CHUNK) {
            return randomElement(ChunkElement.AIR);
        }

        if (getPreviousElement(y, 1) == ChunkElement.SPIKE.ordinal()
                || getPreviousElement(y, 2) == ChunkElement.SPIKE.ordinal()
                || getPreviousElement(y, 1) == ChunkElement.ENEMY.ordinal()) {
            return randomElement(ChunkElement.AIR);
        }

        if (Math.random() < 0.007) {
            return randomElement(ChunkElement.SPIKE);
        }

        return randomElement(ChunkElement.AIR);
    }

    // Inimigos continuam priorizados nas plataformas e limitados por chunk.
    private ChunkElement createPlatformEnemy(int y) {
        if (chunk.getCount(ChunkElement.ENEMY) >= MAX_ENEMIES_PER_CHUNK) {
            return randomElement(ChunkElement.AIR);
        }

        if (getPreviousElement(y, 1) == ChunkElement.ENEMY.ordinal()
                || getPreviousElement(y, 2) == ChunkElement.ENEMY.ordinal()
                || getPreviousElement(y, 3) == ChunkElement.ENEMY.ordinal()
                || getPreviousElement(y, 4) == ChunkElement.ENEMY.ordinal()
                || getPreviousElement(y, 1) == ChunkElement.SPIKE.ordinal()) {
            return randomElement(ChunkElement.AIR);
        }

        if (Math.random() < 0.08) {
            return randomElement(ChunkElement.ENEMY);
        }

        return randomElement(ChunkElement.AIR);
    }

    // Praticamente zero inimigos embaixo (~0.2% de chance, bloqueado se houver espinho em cima)
    private ChunkElement createGroundEnemy(int y) {
        int floor = chunk.chunk[height - 1][currentColumn];

        if (floor == ChunkElement.HOLE.ordinal() || floor == ChunkElement.AIR.ordinal()) {
            return randomElement(ChunkElement.AIR);
        }

        if (chunk.getCount(ChunkElement.ENEMY) >= MAX_ENEMIES_PER_CHUNK) {
            return randomElement(ChunkElement.AIR);
        }

        if (getPreviousElement(3, 1) == ChunkElement.SPIKE.ordinal()
                || getPreviousElement(3, 2) == ChunkElement.SPIKE.ordinal()
                || getPreviousElement(y, 1) == ChunkElement.ENEMY.ordinal()
                || getPreviousElement(y, 2) == ChunkElement.ENEMY.ordinal()
                || getPreviousElement(y, 3) == ChunkElement.ENEMY.ordinal()
                || getPreviousElement(y, 4) == ChunkElement.ENEMY.ordinal()) {
            return randomElement(ChunkElement.AIR);
        }

        if (Math.random() < 0.003) {
            return randomElement(ChunkElement.ENEMY);
        }

        return randomElement(ChunkElement.AIR);
    }

    private ChunkElement createGround(int y, ChunkElement currentPlatform) {
        // Se houver sequência longa de plataformas (3+ colunas incluindo a atual), tira a terra (gera HOLE)
        int consecutivePlatforms = (currentPlatform == ChunkElement.PLATFORM) ? 1 : 0;
        for (int dist = 1; dist <= 3; dist++) {
            if (getPreviousElement(1, dist) == ChunkElement.PLATFORM.ordinal()) {
                consecutivePlatforms++;
            } else {
                break;
            }
        }

        if (consecutivePlatforms >= 3) {
            return randomElement(ChunkElement.HOLE);
        }

        // Evita abrir buraco colado em outro buraco para manter buracos raros e espaçados
        if (getPreviousElement(y, 1) == ChunkElement.HOLE.ordinal()
                || getPreviousElement(y, 2) == ChunkElement.HOLE.ordinal()
                || getPreviousElement(y, 3) == ChunkElement.HOLE.ordinal()) {
            return randomElement(ChunkElement.FLOOR);
        }

        // No máximo 1 buraco por chunk fora das sequências longas de plataforma
        if (chunk.getCount(ChunkElement.HOLE) >= 1) {
            return randomElement(ChunkElement.FLOOR);
        }

        // ~6% de chance de buraco
        if (Math.random() < 0.06) {
            return randomElement(ChunkElement.HOLE);
        }

        return randomElement(ChunkElement.FLOOR);
    }

    private ChunkElement createPlatform(int y) {
        boolean prev1Platform = getPreviousElement(y, 1) == ChunkElement.PLATFORM.ordinal();
        boolean prev2Platform = getPreviousElement(y, 2) == ChunkElement.PLATFORM.ordinal();

        // Garante no mínimo 2 plataformas seguidas
        if (prev1Platform && !prev2Platform) {
            return randomElement(ChunkElement.PLATFORM);
        }

        if (!prev1Platform && currentColumn >= width - 1) {
            return randomElement(ChunkElement.AIR);
        }

        boolean longGroundStreak = getPreviousElement(height - 1, 1) == ChunkElement.FLOOR.ordinal()
                && getPreviousElement(height - 1, 2) == ChunkElement.FLOOR.ordinal()
                && getPreviousElement(height - 1, 3) == ChunkElement.FLOOR.ordinal()
                && getPreviousElement(height - 1, 4) == ChunkElement.FLOOR.ordinal();

        if (longGroundStreak) {
            if (!prev1Platform && Math.random() < 0.06) {
                return randomElement(ChunkElement.PLATFORM);
            }
            if (prev1Platform) {
                return randomElement(ChunkElement.AIR, ChunkElement.PLATFORM);
            }
            return randomElement(ChunkElement.AIR);
        }

        if (prev1Platform) {
            return randomElement(
                    ChunkElement.AIR,
                    ChunkElement.PLATFORM,
                    ChunkElement.PLATFORM,
                    ChunkElement.PLATFORM);
        }

        return randomElement(
                ChunkElement.AIR,
                ChunkElement.AIR,
                ChunkElement.PLATFORM,
                ChunkElement.PLATFORM);
    }

    private int getPreviousElement(int y, int distance) {
        int x = currentColumn - distance;

        if (x >= 0) {
            return chunk.chunk[y][x];
        }

        if (previousChunk != null) {
            return previousChunk.chunk[y][previousChunk.width + x];
        }

        return ChunkElement.AIR.ordinal();
    }

    public Chunk getChunk() {
        return chunk;
    }
}
