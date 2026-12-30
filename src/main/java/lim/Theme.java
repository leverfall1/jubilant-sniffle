package lim;

import org.bukkit.Material;
import static org.bukkit.Material.*;

/** 30 измерений: первые 12 по скриншотам. */
public record Theme(String title, Layout layout, Material floor, Material wall,
                    Material ceil, Material light, long time) {

    public enum Layout { PATH, TUNNEL, ISLANDS, LATTICE, LIBRARY, FIELD, SLOTS, ATRIUM,
                         ALLEY, CUBES, CANAL, MAZE, ROOMS, PILLARS }

    private static Theme t(String n, Layout l, Material f, Material w, Material c, Material li, long time) {
        return new Theme(n, l, f, w, c, li, time);
    }

    public static final Theme[] ALL = {
        t("Not Real", Layout.PATH, OAK_PLANKS, COBBLESTONE, AIR, WHITE_CONCRETE, 6000),
        t("Overgrown Hall", Layout.TUNNEL, GRASS_BLOCK, MOSSY_COBBLESTONE, BLACK_CONCRETE, REDSTONE_WALL_TORCH, 18000),
        t("Graveyard Sky", Layout.ISLANDS, GRASS_BLOCK, COBBLESTONE, DIRT, WHITE_CONCRETE, 6000),
        t("Brick Tunnels", Layout.TUNNEL, BRICKS, BRICKS, BRICKS, REDSTONE_WALL_TORCH, 18000),
        t("The Frame", Layout.LATTICE, BRICKS, BRICKS, AIR, BRICKS, 6000),
        t("The Library", Layout.LIBRARY, OAK_PLANKS, BOOKSHELF, OAK_PLANKS, GLOWSTONE, 6000),
        t("Quiet Field", Layout.FIELD, GRASS_BLOCK, OAK_LOG, AIR, OAK_LEAVES, 1000),
        t("The Wall", Layout.SLOTS, OAK_PLANKS, OAK_PLANKS, OAK_PLANKS, GLOWSTONE, 18000),
        t("Wooden Atrium", Layout.ATRIUM, OAK_PLANKS, OAK_PLANKS, OAK_PLANKS, WALL_TORCH, 18000),
        t("Door Alley", Layout.ALLEY, GRASS_BLOCK, COBBLESTONE, AIR, OAK_DOOR, 6000),
        t("Floating Cubes", Layout.CUBES, GRASS_BLOCK, DIRT, AIR, WHITE_CONCRETE, 6000),
        t("The Canal", Layout.CANAL, GRASS_BLOCK, STONE, STONE, GLOWSTONE, 6000),

        t("Arches", Layout.PATH, SPRUCE_PLANKS, SANDSTONE, AIR, SMOOTH_SANDSTONE, 6000),
        t("Crossroads", Layout.PATH, BIRCH_PLANKS, OBSIDIAN, AIR, BLACK_CONCRETE, 18000),
        t("Ice Spikes", Layout.ISLANDS, SNOW_BLOCK, PACKED_ICE, ICE, WHITE_CONCRETE, 6000),
        t("Night Bridges", Layout.ISLANDS, GRASS_BLOCK, MOSSY_COBBLESTONE, DIRT, BLACK_CONCRETE, 18000),
        t("Plank Frame", Layout.LATTICE, OAK_PLANKS, OAK_PLANKS, AIR, OAK_PLANKS, 13000),
        t("Cobble Frame", Layout.LATTICE, COBBLESTONE, COBBLESTONE, AIR, COBBLESTONE, 18000),
        t("Dead Field", Layout.FIELD, COARSE_DIRT, SPRUCE_LOG, AIR, SPRUCE_LEAVES, 13000),
        t("Snow Field", Layout.FIELD, SNOW_BLOCK, BIRCH_LOG, AIR, BIRCH_LEAVES, 6000),
        t("Stone Alley", Layout.ALLEY, COBBLESTONE, STONE_BRICKS, AIR, SPRUCE_DOOR, 18000),
        t("Stone Spheres", Layout.CUBES, STONE_BRICKS, SMOOTH_STONE, AIR, WHITE_CONCRETE, 13000),
        t("Mossy Canal", Layout.CANAL, MOSS_BLOCK, MOSSY_STONE_BRICKS, STONE_BRICKS, GLOWSTONE, 18000),
        t("Deep Tunnels", Layout.TUNNEL, COBBLESTONE, STONE, STONE, WALL_TORCH, 18000),
        t("Old Archive", Layout.LIBRARY, SPRUCE_PLANKS, BOOKSHELF, DARK_OAK_PLANKS, GLOWSTONE, 18000),
        t("Yellow Rooms", Layout.MAZE, YELLOW_WOOL, YELLOW_TERRACOTTA, SMOOTH_SANDSTONE, OCHRE_FROGLIGHT, 6000),
        t("Cobble Maze", Layout.MAZE, ANDESITE, COBBLESTONE, COBBLESTONE, GLOWSTONE, 18000),
        t("Empty Office", Layout.ROOMS, GRAY_WOOL, WHITE_CONCRETE, SMOOTH_STONE, SEA_LANTERN, 6000),
        t("Parking", Layout.PILLARS, GRAY_CONCRETE, LIGHT_GRAY_CONCRETE, STONE, SEA_LANTERN, 6000),
        t("Ice Hall", Layout.PILLARS, PACKED_ICE, BLUE_ICE, SNOW_BLOCK, SEA_LANTERN, 6000),
    };
}
