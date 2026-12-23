package main.model;

import javafx.scene.image.Image;
import main.utils.Grid;
import main.utils.Tile;

import java.security.SecureRandom;
public class Enchantment {
    public enum Type {
        EXTRA_TIME, REVEAL, CLOAK_OF_PROTECTION, LURING_GEM, EXTRA_LIFE
    }

    private Type type;
    private int posX;
    private int posY;
    private long spawnTime;
    private boolean isActive;
    public Enchantment(Type type, int posX, int posY, long spawnTime) {
        this.type = type;
        this.posX = posX;
        this.posY = posY;
        this.spawnTime = spawnTime;
        this.isActive = true;
    }
    // Getters
    public Type getType() {
        return type;
    }

    public int getPosX() {
        return posX;
    }

    public int getPosY() {
        return posY;
    }

    public long getSpawnTime() {
        return spawnTime;
    }

    public void setSpawnTime(long spawnTime) {
        this.spawnTime = spawnTime;
    }

    public boolean isActive() {
        return isActive;
    }

    // Deactivate the enchantment
    public void deactivate() {
        this.isActive = false;
    }

    // Get the image representation for this enchantment
    public Image getImage() {
        return switch (type) {
            case EXTRA_TIME ->  Images.IMAGE_CLOCK_x2;
            case EXTRA_LIFE -> Images.IMAGE_HEART_ENCH_X4;
            case CLOAK_OF_PROTECTION -> Images.IMAGE_CLOAK_x4;
            case LURING_GEM -> Images.IMAGE_ALLURE_x4;
            case REVEAL -> Images.IMAGE_REVEAL_x4;
        };
    }

    public static char getChar (Type type) {
        return switch (type) {
            case EXTRA_TIME ->  'X';
            case EXTRA_LIFE -> 'M';
            case CLOAK_OF_PROTECTION -> 'O';
            case LURING_GEM -> 'N';
            case REVEAL -> 'Q';
        };
    }

    /** Returns the enchantment that is shown with the given character on the grid, or null if there is none. */
    public static Type getTypeFromChar(char c) {
        for (Type type : Type.values()) {
            if (getChar(type) == c) {
                return type;
            }
        }
        return null;
    }

    public char getChar () {
        return getChar(this.type);
    }

    // Spawn a random enchantment at a random empty tile on the grid
    public static Enchantment spawnRandomEnchantment(Grid grid, long spawnTime) {
        SecureRandom random = new SecureRandom();
        Tile randomTile = grid.getRandomEmptyTile();
        if (randomTile == null) return null; // Ensure no null tile

        int posX = grid.findXofTile(randomTile);
        int posY = grid.findYofTile(randomTile);
        Type type = Type.values()[random.nextInt(Type.values().length)];
        char c = Enchantment.getChar(type);
        grid.changeTileWithIndex(posX, posY, c);

        return new Enchantment(type, posX, posY, spawnTime);
    }

    public static Enchantment getEnchantmentFromType(Type type) {
        // Use default or placeholder values
        int defaultPosX = 0;
        int defaultPosY = 0;
        long defaultSpawnTime = System.currentTimeMillis();

        return new Enchantment(type, defaultPosX, defaultPosY, defaultSpawnTime);
    }

    @Override
    public String toString() {
        return "Enchantment{" +
                "type=" + type +
                ", posX=" + posX +
                ", posY=" + posY +
                ", isActive=" + isActive +
                '}';
    }
}