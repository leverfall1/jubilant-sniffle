package lim;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import java.util.Random;

/** Бесконечная генерация: каждый блок зависит только от сида и координат. */
public class Gen extends ChunkGenerator {
    static final int FLOOR = 64;
    private final Theme th;

    private final int v; // какой по счёту мир с такой же планировкой

    Gen(Theme th) {
        this.th = th;
        int n = 0;
        for (Theme other : Theme.ALL) {
            if (other == th) break;
            if (other.layout() == th.layout()) n++;
        }
        v = n;
    }

    static int hash(long seed, int a, int b, int salt) {
        long h = seed + a * 341873128712L + b * 132897987541L + salt * 42317861L;
        h = (h ^ (h >>> 30)) * 0xbf58476d1ce4e5b9L;
        h = (h ^ (h >>> 27)) * 0x94d049bb133111ebL;
        return (int) ((h ^ (h >>> 31)) >>> 33);
    }

    private static int mod(int a, int b) { return Math.floorMod(a, b); }
    private static int div(int a, int b) { return Math.floorDiv(a, b); }

    /** Миры, где под ногами пустота. */
    static boolean floating(Theme.Layout l) {
        return l == Theme.Layout.PATH || l == Theme.Layout.ISLANDS
                || l == Theme.Layout.LATTICE || l == Theme.Layout.CUBES;
    }

    static Location spawn(World w, Theme th) {
        return switch (th.layout()) {
            case PATH -> new Location(w, 12.5, FLOOR + 1, 8.5);
            case LATTICE -> new Location(w, 0.5, FLOOR + 1, 5.5);
            default -> new Location(w, 8.5, FLOOR + 1, 8.5);
        };
    }

    @Override
    public void generateNoise(WorldInfo info, Random random, int cx, int cz, ChunkData d) {
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                column(info.getSeed(), cx * 16 + dx, cz * 16 + dz, new Col(d, dx, dz));
            }
        }
    }

    private record Col(ChunkData d, int x, int z) {
        void set(int y, Material m) { d.setBlock(x, y, z, m); }
        void set(int y, String data) { d.setBlock(x, y, z, Bukkit.createBlockData(data)); }
        void fill(int from, int to, Material m) { for (int y = from; y <= to; y++) set(y, m); }
    }

    private void column(long seed, int x, int z, Col c) {
        switch (th.layout()) {
            case PATH -> path(seed, x, z, c);
            case TUNNEL, CANAL -> tunnel(x, z, c);
            case ISLANDS -> islands(seed, x, z, c);
            case LATTICE -> lattice(x, z, c);
            case LIBRARY -> library(seed, x, z, c);
            case FIELD -> field(seed, x, z, c);
            case SLOTS -> slots(x, z, c);
            case ATRIUM -> atrium(x, z, c);
            case ALLEY -> alley(x, z, c);
            case CUBES -> cubes(seed, x, z, c);
            case MAZE, ROOMS, PILLARS -> rooms(seed, x, z, c);
        }
    }

    private void path(long seed, int x, int z, Col c) {
        int lx = mod(x, 24);
        c.set(20, th.light());
        boolean crossing = v == 2 && mod(z, 24) >= 7 && mod(z, 24) <= 9;
        if ((lx >= 11 && lx <= 13) || crossing) c.set(FLOOR, th.floor());
        if (v == 1 && mod(z, 18) <= 1) { // арки над дорожкой
            c.fill(FLOOR + 9, FLOOR + 10, th.wall());
            if (lx == 7 || lx == 17) c.fill(40, FLOOR + 8, th.wall());
        }
        if (v == 2) { // круглые башни вразнобой
            int tz = mod(z, 24) - 18, tx = lx - (hash(seed, div(x, 24), div(z, 24), 2) % 2 == 0 ? 4 : 20);
            if (tx * tx + tz * tz <= 12) c.fill(40, 76 + hash(seed, div(x, 24), div(z, 24), 1) % 30, th.wall());
            return;
        }
        boolean side = lx <= 6 || lx >= 18;
        if (side && mod(z, 9) < 6) {
            int top = 82 + hash(seed, div(x + 6, 24), div(z, 9), 1) % 20;
            c.fill(40, top, th.wall());
        }
    }

    private void tunnel(int x, int z, Col c) {
        int lx = mod(x, 16), lz = mod(z, 32);
        boolean canal = th.layout() == Theme.Layout.CANAL;
        int half = canal ? 4 : th.floor() == Material.BRICKS ? 2 : 3;
        boolean cross = lz >= 22 && lz <= 24;
        boolean chamber = !canal && v == 2 && mod(z, 48) >= 34; // залы с колоннами
        boolean open = Math.abs(lx - 8) <= half || cross || (chamber && !(lx % 4 == 0 && mod(z, 48) % 4 == 0));
        int top = FLOOR + (canal ? 6 : 5);
        c.fill(FLOOR - 3, FLOOR, th.floor() == Material.GRASS_BLOCK || canal ? Material.DIRT : th.floor());
        c.set(FLOOR, th.floor());
        if (!open) {
            c.fill(FLOOR + 1, top, th.wall());
            return;
        }
        c.set(top, th.ceil());
        if (canal) {
            if (v == 1 && mod(z, 20) == 16) { // мостики и опоры
                if (lx >= 4 && lx <= 12) c.set(FLOOR + 1, Material.MOSSY_STONE_BRICK_SLAB);
                if (lx == 5 || lx == 11) c.fill(FLOOR + 2, top - 1, th.wall());
            }
            boolean water = !cross && lx >= 7 && lx <= 10 && !(mod(z, 64) < 14);
            if (water) { c.set(FLOOR, Material.WATER); c.set(FLOOR - 1, Material.WATER); }
            else if ((lx == 4 || lx == 12) && hash(7, x, z, 2) % 2 == 0) c.set(FLOOR + 1, Material.SHORT_GRASS);
            if (lx == 8 && mod(z, 8) == 0) c.set(top, th.light());
            return;
        }
        // факелы на стенах туннеля
        String torch = th.light() == Material.REDSTONE_WALL_TORCH ? "redstone_wall_torch" : "wall_torch";
        if (!cross && mod(z, 8) == 3) {
            if (lx == 8 - half) c.set(FLOOR + 3, "minecraft:" + torch + "[facing=east]");
            if (lx == 8 + half) c.set(FLOOR + 3, "minecraft:" + torch + "[facing=west]");
        }
        boolean spawnArea = Math.abs(x - 8) <= 2 && Math.abs(z - 8) <= 3;
        if (th.floor() == Material.GRASS_BLOCK && !spawnArea && hash(3, x, z, 3) % 3 == 0)
            c.set(FLOOR + 1, Material.SHORT_GRASS);
    }

    private void islands(long seed, int x, int z, Col c) {
        c.set(20, th.light());
        int gx = div(x, 16), gz = div(z, 16), lx = mod(x, 16) - 8, lz = mod(z, 16) - 8;
        boolean spawn = gx == 0 && gz == 0;
        int r = 6 + hash(seed, gx, gz, 1) % 3;
        int h = spawn ? FLOOR : FLOOR + hash(seed, gx, gz, 2) % 3 - 1;
        int dist = Math.abs(lx) + Math.abs(lz);
        if (v == 2 && !spawn && (lx == 0 || lz == 0) && dist > r + 1) c.set(FLOOR, Material.SPRUCE_PLANKS);
        if (v == 2 && spawn && (lx == 0 || lz == 0)) c.set(FLOOR, th.floor());
        if (Math.abs(lx) > 7 || Math.abs(lz) > 7 || dist > r + 3) return;
        c.set(h, th.floor());
        c.fill(h - 3, h - 1, th.ceil());
        if (dist < r) c.fill(h - 5, h - 4, Material.STONE);
        if (spawn) return;
        if (v == 1) { // ледяные шипы
            int sp = 10 + hash(seed, gx, gz, 6) % 12 - dist * 5;
            if (sp > 0) c.fill(h + 1, h + sp, th.wall());
            return;
        }
        if (v == 2) {
            if (lx == 2 && lz == 2) {
                c.fill(h + 1, h + 3, Material.DARK_OAK_FENCE);
                c.set(h + 4, Material.OCHRE_FROGLIGHT);
            }
            return;
        }
        int deco = hash(seed, gx, gz, 3) % 3;
        if (deco == 0 && lz == -2) { // крест
            if (lx == 0) c.fill(h + 1, h + 5, th.wall());
            if (Math.abs(lx) <= 2) c.set(h + 4, th.wall());
        } else if (deco == 1) {
            if (lx == 0 && lz == 0) c.fill(h + 1, h + 4, Material.OAK_LOG);
            if (Math.abs(lx) <= 2 && Math.abs(lz) <= 2 && (lx != 0 || lz != 0))
                c.fill(h + 4, h + 5, th.floor() == Material.SNOW_BLOCK ? Material.SNOW_BLOCK : Material.OAK_LEAVES);
            if (lx == 0 && lz == 0) c.set(h + 5, Material.OAK_LEAVES);
        } else if (deco == 2 && lz == 3 && Math.abs(lx) <= 4) { // руины
            c.fill(h + 1, h + 1 + mod(lx, 3), th.wall());
        }
    }

    private void lattice(int x, int z, Col c) {
        int gap = v == 0 ? 10 : v == 1 ? 14 : 7;
        boolean bx = mod(x, gap) == 0, bz = mod(z, gap) == 0;
        for (int y = 34; y <= 114; y++) {
            boolean by = mod(y - FLOOR, gap) == 0;
            boolean beam = (bx && by) || (bz && by) || (bx && bz);
            // v1: дощатые площадки; v2: часть балок обломана
            if (v == 1 && by && hash(5, div(x, gap), div(z, gap), y) % 5 == 0) beam = true;
            if (v == 2 && y != FLOOR && hash(6, div(x, 4), div(z, 4), div(y, 4)) % 4 == 0) beam = false;
            if (beam) c.set(y, th.wall());
        }
    }

    private void library(long seed, int x, int z, Col c) {
        int lx = mod(x, 14), lz = mod(z, 14), top = FLOOR + 16;
        if (v == 1) { // архив: низкий потолок и длинные ряды полок
            c.set(FLOOR, th.floor());
            c.set(FLOOR + 6, mod(x, 6) == 2 && mod(z, 8) == 0 ? th.light() : th.ceil());
            if (mod(x, 6) == 0 && mod(z, 20) > 2) c.fill(FLOOR + 1, FLOOR + 5, th.wall());
            return;
        }
        c.set(FLOOR, th.floor());
        c.set(top, lx >= 4 && lx <= 9 && lz >= 4 && lz <= 9 ? Material.AIR : th.ceil());
        boolean wall = (lx == 0 && Math.abs(lz - 7) > 2) || (lz == 0 && Math.abs(lx - 7) > 2);
        if (wall) {
            boolean window = (lx == 3 || lz == 3) && hash(seed, div(x, 14), div(z, 14), 4) % 3 == 0;
            c.fill(FLOOR + 1, top - 1, window ? Material.GLASS : th.wall());
        }
        boolean spawn = Math.abs(x - 8) <= 2 && Math.abs(z - 8) <= 3;
        if (!spawn && lx >= 2 && lx <= 3 && lz >= 2 && lz <= 3)
            c.fill(FLOOR + 1, FLOOR + 3 + hash(seed, div(x, 14), div(z, 14), 5) % 10, th.wall());
        if (lx == 7 && lz == 1) c.set(FLOOR, th.light());
    }

    private void field(long seed, int x, int z, Col c) {
        c.fill(FLOOR - 3, FLOOR - 1, Material.DIRT);
        c.set(FLOOR, th.floor());
        int lx = mod(x, 18) - 9, lz = mod(z, 18) - 9;
        if (v == 1) { // мёртвые голые стволы
            int h = 6 + hash(seed, div(x, 18), div(z, 18), 1) % 8;
            if (lx == 0 && lz == 0) c.fill(FLOOR + 1, FLOOR + h, th.wall());
            if (lz == 0 && Math.abs(lx) <= 3 && lx != 0) c.set(FLOOR + h - Math.abs(lx) % 2 - 1, th.wall());
            return;
        }
        if (v == 2) { // ели и фонари
            int d = Math.abs(lx) + Math.abs(lz);
            if (d == 0) c.fill(FLOOR + 1, FLOOR + 8, th.wall());
            for (int y = 3; y <= 10; y++)
                if (d <= (11 - y) / 2 && (d > 0 || y > 8))
                    c.set(FLOOR + y, th.light().name().toLowerCase() + "[persistent=true]");
            if (lx == -9 && lz == -9) {
                c.fill(FLOOR + 1, FLOOR + 3, Material.SPRUCE_FENCE);
                c.set(FLOOR + 4, Material.GLOWSTONE);
            }
            return;
        }
        if (lx == 0 && lz == 0) c.fill(FLOOR + 1, FLOOR + 5, th.wall());
        for (int y = 4; y <= 8; y++) {
            int r = y == 4 ? 3 : y <= 6 ? 4 : y == 7 ? 3 : 1;
            if (Math.abs(lx) + Math.abs(lz) <= r + 1 && Math.max(Math.abs(lx), Math.abs(lz)) <= r
                    && !(lx == 0 && lz == 0 && y <= 5))
                c.set(FLOOR + y, th.light().name().toLowerCase() + "[persistent=true]");
        }
    }

    private void slots(int x, int z, Col c) {
        int lx = mod(x, 32), lz = mod(z, 20), top = FLOOR + 18;
        c.set(FLOOR, th.floor());
        c.set(top, th.ceil());
        if (lx == 0 && (lz < 8 || lz > 11)) c.fill(FLOOR + 1, top - 1, th.wall());
        if (lz == 0) { // стена с прорезями и светом за ней
            for (int y = FLOOR + 1; y < top; y++) {
                boolean door = Math.abs(lx - 16) <= 1 && y <= FLOOR + 3;
                boolean slot = mod(y - FLOOR, 2) == 0 && mod(lx, 4) >= 2;
                if (!door && !slot) c.set(y, th.wall());
            }
        }
        if (lz == 1 && mod(lx, 4) == 2)
            for (int y = FLOOR + 2; y < top; y += 4) c.set(y, th.light());
    }

    private void atrium(int x, int z, Col c) {
        int lx = mod(x, 24), lz = mod(z, 24), top = FLOOR + 19;
        c.set(FLOOR, th.floor());
        c.set(top, th.ceil());
        boolean wall = lx == 0 && (lz < 10 || lz > 13);
        if (wall) c.fill(FLOOR + 1, top - 1, th.wall());
        for (int floor = FLOOR + 6; floor < top; floor += 6) // балконы
            if (lx >= 1 && lx <= 5) c.set(floor, th.floor());
        if (lx == 5 && lz % 8 == 4) c.fill(FLOOR + 1, top - 1, th.wall());
        if (lx == 1) {
            for (int base = FLOOR; base < top - 1; base += 6) {
                if (lz == 3 || lz == 18) {
                    c.set(base + 1, "oak_door[half=lower,facing=west]");
                    c.set(base + 2, "oak_door[half=upper,facing=west]");
                }
                if (lz % 6 == 0) c.set(base + 4, "wall_torch[facing=east]");
            }
        }
        if (lz == 0 && lx >= 14 && Math.abs(lx - 19) > 1) c.fill(FLOOR + 1, top - 1, th.wall());
    }

    private void alley(int x, int z, Col c) {
        int lx = mod(x, 16), lz = mod(z, 8);
        c.fill(FLOOR - 3, FLOOR - 1, Material.DIRT);
        c.set(FLOOR, th.floor());
        boolean cross = mod(z, 64) >= 40 && mod(z, 64) <= 43;
        if (cross) return;
        if (v == 1 && lx >= 2 && lx <= 14) { // крытый переулок с окнами
            c.set(FLOOR + 7, lx == 8 && mod(z, 8) == 7 ? Material.GLOWSTONE : th.wall());
        }
        if (v == 1 && (lx == 2 || lx == 14) && lz == 7) {
            c.fill(FLOOR + 1, FLOOR + 2, th.wall());
            c.set(FLOOR + 3, Material.GLASS);
            c.fill(FLOOR + 4, FLOOR + 6, th.wall());
        } else if (lx == 2 || lx == 14) {
            c.fill(FLOOR + 1, FLOOR + 6, th.wall());
            if (lz == 3) { // дверь в нише со стороны дорожки
                String door = th.light().name().toLowerCase();
                String face = lx == 2 ? "west" : "east";
                c.set(FLOOR + 1, door + "[half=lower,facing=" + face + "]");
                c.set(FLOOR + 2, door + "[half=upper,facing=" + face + "]");
            }
        }
    }

    private void cubes(long seed, int x, int z, Col c) {
        c.set(20, th.light());
        int gx = div(x, 16), gz = div(z, 16), lx = mod(x, 16), lz = mod(z, 16);
        boolean spawn = gx == 0 && gz == 0;
        if (v == 1) { // сферы
            int mid = spawn ? FLOOR - 6 : FLOOR - 12 + hash(seed, gx, gz, 1) % 30;
            for (int y = -6; y <= 6; y++)
                if ((lx - 8) * (lx - 8) + (lz - 8) * (lz - 8) + y * y <= 40)
                    c.set(mid + y, y >= 4 ? th.floor() : th.wall());
            return;
        }
        if (lx < 4 || lx > 12 || lz < 4 || lz > 12) return;
        int top = spawn ? FLOOR : FLOOR - 10 + hash(seed, gx, gz, 1) % 28;
        c.fill(top - 8, top - 1, th.wall());
        c.set(top, th.floor());
        if (!spawn && lx == 6 && lz == 6) c.fill(top + 1, top + 3, Material.OAK_LOG);
        if (!spawn && Math.abs(lx - 6) <= 1 && Math.abs(lz - 6) <= 1) c.set(top + 4, Material.OAK_LEAVES);
    }

    private void rooms(long seed, int x, int z, Col c) {
        int s = th.layout() == Theme.Layout.MAZE ? 6 : 9;
        int gx = div(x, s), gz = div(z, s), lx = mod(x, s), lz = mod(z, s), mid = s / 2, top = FLOOR + 5;
        c.set(FLOOR, th.floor());
        boolean openSky = v == 1 && th.layout() == Theme.Layout.MAZE;
        if (openSky) { top = FLOOR + 10; if (lx == mid && lz == mid) c.set(FLOOR, th.light()); }
        else c.set(top, lx == mid && lz == mid ? th.light() : th.ceil());
        if (v == 1 && th.layout() == Theme.Layout.PILLARS) { // круглые колонны разной толщины
            int rad = 1 + hash(seed, gx, gz, 8) % 3;
            int px = lx - 2, pz = lz - 2;
            if (!(Math.abs(x - 8) <= 3 && Math.abs(z - 8) <= 3) && px * px + pz * pz <= rad * rad)
                c.fill(FLOOR + 1, top - 1, th.wall());
            if (lx == 2 || lz == 2) c.set(top - 1, Material.PACKED_ICE);
            return;
        }
        if (Math.abs(x - 8) <= 2 && Math.abs(z - 8) <= 3) return;
        boolean west = lx == 0, north = lz == 0;
        boolean wall = switch (th.layout()) {
            case MAZE -> (west && hash(seed, gx, gz, 1) % 5 < 3 && lz != mid)
                    || (north && hash(seed, gx, gz, 2) % 5 < 3 && lx != mid);
            case ROOMS -> (west && Math.abs(lz - mid) > 1) || (north && Math.abs(lx - mid) > 1);
            default -> lx < 2 && lz < 2;
        };
        if (wall) c.fill(FLOOR + 1, top - 1, th.wall());
    }

    @Override
    public Location getFixedSpawnLocation(World w, Random r) {
        return spawn(w, th);
    }
}
