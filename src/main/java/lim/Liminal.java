package lim;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import java.io.File;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class Liminal extends JavaPlugin implements Listener {
    // lim4_: новые миры, старые не используются
    private static String worldName(int i) { return String.format("lim4_%02d", i + 1); }

    private static int index(World w) {
        String n = w.getName();
        if (!n.startsWith("lim4_")) return -1;
        try { return Integer.parseInt(n.substring(5)) - 1; }
        catch (NumberFormatException e) { return -1; }
    }

    /** Нижние блоки порталов в обычном мире. */
    private final Set<Block> portals = new HashSet<>();

    private void buildPortals() {
        saveDefaultConfig();
        World w = Bukkit.getWorlds().get(0);
        for (String line : getConfig().getStringList("portals")) {
            String[] p = line.trim().split("\\s+");
            int x = Integer.parseInt(p[0]), z = Integer.parseInt(p[1]);
            String key = "built." + x + "_" + z; // высоту запоминаем, чтобы порталы не росли
            int y = getConfig().getInt(key, Integer.MIN_VALUE);
            if (y == Integer.MIN_VALUE) {
                y = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 2;
                getConfig().set(key, y);
                saveConfig();
            }
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    w.getBlockAt(x + dx, y - 1, z + dz).setType(Material.SMOOTH_QUARTZ, false);
                    for (int h = 0; h < 4; h++) w.getBlockAt(x + dx, y + h, z + dz).setType(Material.AIR, false);
                }
            Block b = w.getBlockAt(x, y, z);
            Decor.portal(b);
            portals.add(b);
            getLogger().info("Портал: " + x + " " + y + " " + z);
        }
    }

    /** Блок принадлежит порталу обычного мира (рамка, снег или площадка). */
    private boolean protectedBlock(Block b) {
        for (Block p : portals)
            if (b.getWorld().equals(p.getWorld()) && Math.abs(b.getX() - p.getX()) <= 2
                    && Math.abs(b.getZ() - p.getZ()) <= 2 && b.getY() >= p.getY() - 1 && b.getY() <= p.getY() + 2)
                return true;
        return false;
    }

    @Override
    public void onEnable() {
        buildPortals();
        getServer().getPluginManager().registerEvents(this, this);
        for (int i = 0; i < Theme.ALL.length; i++)
            if (new File(Bukkit.getWorldContainer(), worldName(i)).isDirectory()) load(i);
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (int i = 0; i < Theme.ALL.length; i++) {
                World w = Bukkit.getWorld(worldName(i));
                if (w != null) w.setTime(Theme.ALL[i].time());
            }
        }, 1L, 100L);
    }

    private World load(int i) {
        World w = Bukkit.getWorld(worldName(i));
        if (w != null) return w;
        return new WorldCreator(worldName(i))
                .generator(new Gen(Theme.ALL[i]))
                .generateStructures(false)
                .createWorld();
    }

    private void send(Player p, int i) {
        World w = load(i);
        if (w == null) return;
        p.setFallDistance(0);
        p.teleport(Gen.spawn(w, Theme.ALL[i]));
        p.setFreezeTicks(0);
        p.showTitle(Title.title(Component.text(Theme.ALL[i].title()),
                Component.text((i + 1) + " / " + Theme.ALL.length)));
    }

    /** Случайное из непосещённых; когда все пройдены, начинаем заново. */
    private int next(Player p) {
        NamespacedKey key = new NamespacedKey(this, "visited");
        int mask = p.getPersistentDataContainer().getOrDefault(key, PersistentDataType.INTEGER, 0);
        int here = index(p.getWorld());
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < Theme.ALL.length; i++)
            if ((mask & (1 << i)) == 0 && i != here) free.add(i);
        if (free.isEmpty()) {
            mask = 0;
            for (int i = 0; i < Theme.ALL.length; i++) if (i != here) free.add(i);
        }
        int i = free.get(ThreadLocalRandom.current().nextInt(free.size()));
        p.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, mask | (1 << i));
        return i;
    }

    private Location home(Player p) {
        Location bed = p.getRespawnLocation();
        return bed != null ? bed : Bukkit.getWorlds().get(0).getSpawnLocation();
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        if (p.getGameMode() == GameMode.SPECTATOR) return;
        int i = index(p.getWorld());
        if (i < 0 || !Gen.floating(Theme.ALL[i].layout())) {
            if (e.getTo().getY() < p.getWorld().getMinHeight() - 10) send(p, next(p));
        } else if (e.getTo().getY() < 28) {
            send(p, next(p)); // упал в пустоту: следующее измерение
            return;
        }
        Block to = e.getTo().getBlock();
        if (to.getType() == Material.POWDER_SNOW && (i >= 0 || protectedBlock(to))) {
            send(p, next(p)); // белый портал
        }
    }

    /** Сон: клик по кровати в измерении будит у своей кровати, в любое время суток. */
    @EventHandler
    public void onBed(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null) return;
        Player p = e.getPlayer();
        if (index(p.getWorld()) < 0 || !Tag.BEDS.isTagged(e.getClickedBlock().getType())) return;
        e.setCancelled(true); // чтобы точка спавна не переписалась
        p.setFallDistance(0);
        p.teleport(home(p));
        p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 80, 0, false, false));
        p.showTitle(Title.title(Component.text("..."), Component.text("It was only a dream.")));
    }

    @EventHandler
    public void onChunk(ChunkLoadEvent e) {
        int i = index(e.getWorld());
        if (i < 0 || !e.isNewChunk()) return;
        Chunk chunk = e.getChunk();
        Bukkit.getScheduler().runTask(this, () -> Decor.decorate(chunk, Theme.ALL[i]));
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        if (e.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        boolean inLim = index(e.getBlock().getWorld()) >= 0;
        if (protectedBlock(e.getBlock()) || (inLim && e.getBlock().getType() == Material.POWDER_SNOW))
            e.setCancelled(true);
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(this::protectedBlock);
    }

    @EventHandler
    public void onBucket(PlayerBucketFillEvent e) {
        if (protectedBlock(e.getBlock())
                || (index(e.getBlock().getWorld()) >= 0 && e.getBlock().getType() == Material.POWDER_SNOW))
            e.setCancelled(true);
    }

    @EventHandler
    public void onSpawn(CreatureSpawnEvent e) {
        if (index(e.getLocation().getWorld()) >= 0
                && e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL) e.setCancelled(true);
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (!(s instanceof Player p) || a.length == 0) return false;
        if (a[0].equalsIgnoreCase("exit") && p.isOp()) {
            p.teleport(home(p));
        } else if (a[0].equalsIgnoreCase("list")) {
            for (int i = 0; i < Theme.ALL.length; i++) p.sendMessage((i + 1) + ". " + Theme.ALL[i].title());
        } else if (a[0].equalsIgnoreCase("tp") && a.length > 1 && p.isOp()) {
            try {
                int i = Integer.parseInt(a[1]) - 1;
                if (i < 0 || i >= Theme.ALL.length) return false;
                send(p, i);
            } catch (NumberFormatException ex) { return false; }
        } else return false;
        return true;
    }
}
