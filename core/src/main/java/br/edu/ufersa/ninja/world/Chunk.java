package br.edu.ufersa.ninja.world;

public class Chunk {
    private final int[] count;
    int[][] chunk;
    int width;
    int height;
    private int section;

    public Chunk(int width, int height) {
        this.width = width;
        this.height = height;
        this.chunk = new int[height][width];
        this.count = new int[ChunkElement.values().length];
        this.section = 0;
    }

    public int getSection() {
        return section;
    }

    public void setSection(int section) {
        this.section = section;
    }

    public void incrementSection(Chunk chunk) {
        section = chunk.getSection() + 1;
    }

    public void incrementCount(ChunkElement element) {
        count[element.ordinal()]++;
    }

    public int getCount(ChunkElement element) {
        return count[element.ordinal()];
    }
}
