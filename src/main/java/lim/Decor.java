package lim;

import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import java.util.Random;

/** Порталы и таблички в только что созданных чанках. */
final class Decor {
    private static final String[][] STORIES = {
        {"Hello,", "traveler.", "You are", "asleep."},
        {"Welcome.", "Nobody has", "been here", "for years."},
        {"It's all", "not real."},
        {"I built this", "place to", "remember", "my home."},
        {"Day 41.", "The hallway", "got longer", "again."},
        {"If you find", "the white", "door, walk", "through."},
        {"The white", "door is rare.", "Do not", "walk past it."},
        {"We were two.", "I went left.", "He went", "right."},
        {"Stop counting", "the doors.", "They count", "you too."},
        {"You were", "here before.", "You just", "forgot."},
        {"The trees", "are all", "the same", "tree."},
        {"Don't look", "down.", "It looks", "back."},
    };

    static void greeting(World w, Theme th) {
        Location at = Gen.spawn(w, th).add(0, 0, 2);
        sign(at.getBlock(), new String[]{"Welcome to", th.title(), "Find the", "white door."});
    }

    static void decorate(Chunk chunk, Theme th) {
        World w = chunk.getWorld();
        Random r = new Random(Gen.hash(w.getSeed(), chunk.getX(), chunk.getZ(), 99));
        Location spawn = Gen.spawn(w, th);
        if (chunk.getX() == spawn.getBlockX() >> 4 && chunk.getZ() == spawn.getBlockZ() >> 4) {
            greeting(w, th);
            return;
        }
        if (r.nextInt(100) == 0) { // 1% на чанк
            Block b = spot(chunk, r, 3, 3);
            if (b != null) portal(b);
        }
        if (r.nextInt(100) < 8) {
            Block b = spot(chunk, r, 1, 1);
            if (b != null) sign(b, STORIES[r.nextInt(STORIES.length)]);
        }
    }

    /** Свободное место width x height на твёрдом полу внутри чанка. */
    private static Block spot(Chunk chunk, Random r, int width, int height) {
        for (int t = 0; t < 60; t++) {
            int x = 1 + r.nextInt(14), z = 1 + r.nextInt(14);
            for (int y = Gen.FLOOR - 12; y <= Gen.FLOOR + 20; y++) {
                Block b = chunk.getBlock(x, y, z);
                if (!b.getType().isAir() && b.getType() != Material.SHORT_GRASS) continue;
                boolean ok = true;
                for (int i = -(width / 2); i <= width / 2 && ok; i++) {
                    Block base = b.getRelative(i, 0, 0);
                    Material under = base.getRelative(0, -1, 0).getType();
                    ok = under.isSolid() && !under.name().endsWith("LEAVES");
                    for (int h = 0; h < height && ok; h++) {
                        Material m = base.getRelative(0, h, 0).getType();
                        ok = m.isAir() || m == Material.SHORT_GRASS;
                    }
                }
                if (ok) return b;
            }
        }
        return null;
    }

    static void portal(Block b) {
        for (int i = -1; i <= 1; i++)
            for (int h = 0; h <= 2; h++) {
                Material m = i == 0 && h < 2 ? Material.POWDER_SNOW
                        : h == 2 ? Material.SEA_LANTERN : Material.QUARTZ_PILLAR;
                b.getRelative(i, h, 0).setType(m, false);
            }
    }

    private static void sign(Block b, String[] lines) {
        b.setType(Material.OAK_SIGN, false);
        if (!(b.getState() instanceof Sign sign)) return;
        for (int i = 0; i < lines.length && i < 4; i++)
            sign.getSide(Side.FRONT).line(i, Component.text(lines[i]));
        sign.setWaxed(true);
        sign.update(true, false);
    }
}
