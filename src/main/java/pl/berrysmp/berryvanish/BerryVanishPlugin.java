package pl.berrysmp.berryvanish;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.projectiles.ProjectileSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public final class BerryVanishPlugin extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {

    private final Set<UUID> vanishedPlayers = ConcurrentHashMap.newKeySet();
    private volatile boolean allowVanishedChat = true;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        refreshCachedSettings();
        getServer().getPluginManager().registerEvents(this, this);

        if (getCommand("vanish") == null) {
            getLogger().severe("Nie znaleziono komendy /vanish w plugin.yml!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getCommand("vanish").setExecutor(this);
        getCommand("vanish").setTabCompleter(this);
        getLogger().info("BerryVanish zostal wlaczony.");
    }

    @Override
    public void onDisable() {
        // Przy wylaczaniu pluginu przywroc widocznosc ustawiona przez ten plugin.
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (Player target : Bukkit.getOnlinePlayers()) {
                if (!viewer.getUniqueId().equals(target.getUniqueId())) {
                    viewer.showPlayer(this, target);
                }
            }
        }
        vanishedPlayers.clear();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                send(sender, "players-only");
                return true;
            }
            if (!hasPermission(sender, "berryvanish.use")) return true;
            setVanished(player, !isVanished(player));
            return true;
        }

        String first = args[0].toLowerCase();

        if (first.equals("on") || first.equals("off")) {
            if (!(sender instanceof Player player)) {
                send(sender, "players-only");
                return true;
            }
            if (!hasPermission(sender, "berryvanish.use")) return true;
            setVanished(player, first.equals("on"));
            return true;
        }

        if (first.equals("list")) {
            if (!hasPermission(sender, "berryvanish.see")) return true;
            List<String> names = getVanishedPlayers().stream()
                    .map(Player::getName)
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
            if (names.isEmpty()) {
                send(sender, "list-empty");
            } else {
                send(sender, "list-header", "{players}", String.join(", ", names));
            }
            return true;
        }

        if (first.equals("reload")) {
            if (!hasPermission(sender, "berryvanish.reload")) return true;
            reloadConfig();
            refreshCachedSettings();
            send(sender, "reloaded");
            return true;
        }

        if (args.length != 1) {
            send(sender, "usage");
            return true;
        }

        if (!hasPermission(sender, "berryvanish.others")) return true;
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            send(sender, "player-not-found", "{player}", args[0]);
            return true;
        }

        boolean newState = !isVanished(target);
        setVanished(target, newState, false);
        send(sender, newState ? "enabled-other" : "disabled-other", "{player}", target.getName());
        send(target, newState ? "target-enabled" : "target-disabled");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) return List.of();

        List<String> suggestions = new ArrayList<>();
        if (sender.hasPermission("berryvanish.use")) {
            suggestions.add("on");
            suggestions.add("off");
        }
        if (sender.hasPermission("berryvanish.see")) suggestions.add("list");
        if (sender.hasPermission("berryvanish.reload")) suggestions.add("reload");
        if (sender.hasPermission("berryvanish.others")) {
            Bukkit.getOnlinePlayers().stream().map(Player::getName).forEach(suggestions::add);
        }

        String typed = args[0].toLowerCase();
        return suggestions.stream()
                .filter(value -> value.toLowerCase().startsWith(typed))
                .distinct()
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.toList());
    }

    public boolean isVanished(Player player) {
        return vanishedPlayers.contains(player.getUniqueId());
    }

    private void setVanished(Player target, boolean vanish) {
        setVanished(target, vanish, true);
    }

    private void setVanished(Player target, boolean vanish, boolean notifyTarget) {
        if (vanish) {
            vanishedPlayers.add(target.getUniqueId());
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (viewer.getUniqueId().equals(target.getUniqueId())) continue;
                if (viewer.hasPermission("berryvanish.see")) {
                    viewer.showPlayer(this, target);
                } else {
                    viewer.hidePlayer(this, target);
                }
            }
            if (notifyTarget) send(target, "enabled");
        } else {
            vanishedPlayers.remove(target.getUniqueId());
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (!viewer.getUniqueId().equals(target.getUniqueId())) {
                    viewer.showPlayer(this, target);
                }
            }
            if (notifyTarget) send(target, "disabled");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        Player joining = event.getPlayer();

        // Gracze z berryvanish.join automatycznie dolaczaja w trybie vanish.
        if (joining.hasPermission("berryvanish.join")) {
            vanishedPlayers.add(joining.getUniqueId());
            event.setJoinMessage(null);
        }

        // Ukryj osoby na vanishu takze przed graczami, ktorzy dopiero dolaczyli.
        Bukkit.getScheduler().runTask(this, () -> {
            if (!joining.isOnline()) return;

            if (isVanished(joining)) {
                for (Player viewer : Bukkit.getOnlinePlayers()) {
                    if (!viewer.getUniqueId().equals(joining.getUniqueId())
                            && !viewer.hasPermission("berryvanish.see")) {
                        viewer.hidePlayer(this, joining);
                    }
                }
            }

            if (!joining.hasPermission("berryvanish.see")) {
                for (Player vanished : getVanishedPlayers()) {
                    if (!joining.getUniqueId().equals(vanished.getUniqueId())) {
                        joining.hidePlayer(this, vanished);
                    }
                }
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (isVanished(player)) {
            event.setQuitMessage(null);
            vanishedPlayers.remove(player.getUniqueId());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && isVanished(player)
                && getConfig().getBoolean("settings.block-item-pickup", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isVanished(event.getPlayer())
                && getConfig().getBoolean("settings.block-item-drop", true)) {
            event.setCancelled(true);
            send(event.getPlayer(), "blocked-action");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (isVanished(event.getPlayer())
                && getConfig().getBoolean("settings.block-interactions", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (isVanished(event.getPlayer())
                && getConfig().getBoolean("settings.block-interactions", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (isVanished(event.getPlayer())
                && getConfig().getBoolean("settings.block-interactions", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (isVanished(event.getPlayer())
                && getConfig().getBoolean("settings.block-interactions", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!getConfig().getBoolean("settings.block-damage", true)) return;

        Player attacker = getAttackingPlayer(event.getDamager());
        if (attacker != null && isVanished(attacker)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (isVanished(event.getPlayer()) && !allowVanishedChat) {
            event.setCancelled(true);
        }
    }

    private Player getAttackingPlayer(Entity damager) {
        if (damager instanceof Player player) return player;
        if (damager instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();
            if (shooter instanceof Player player) return player;
        }
        return null;
    }

    private List<Player> getVanishedPlayers() {
        return vanishedPlayers.stream()
                .map(Bukkit::getPlayer)
                .filter(player -> player != null && player.isOnline())
                .toList();
    }

    private void refreshCachedSettings() {
        allowVanishedChat = getConfig().getBoolean("settings.allow-chat", true);
    }

    private boolean hasPermission(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) return true;
        send(sender, "no-permission");
        return false;
    }

    private void send(CommandSender sender, String key) {
        String prefix = color(getConfig().getString("messages.prefix", ""));
        String message = color(getConfig().getString("messages." + key, "&cBrak wiadomosci: " + key));
        sender.sendMessage(prefix + message);
    }

    private void send(CommandSender sender, String key, String placeholder, String value) {
        String prefix = color(getConfig().getString("messages.prefix", ""));
        String message = getConfig().getString("messages." + key, "&cBrak wiadomosci: " + key);
        message = message.replace(placeholder, value);
        sender.sendMessage(prefix + color(message));
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message == null ? "" : message);
    }
}
