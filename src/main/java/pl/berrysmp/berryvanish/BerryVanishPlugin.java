package pl.berrysmp.berryvanish;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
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
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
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

    private static final String GUI_PERMISSION = "berryvanish.gui";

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
        getLogger().info("BerryVanish został włączony.");
    }

    @Override
    public void onDisable() {
        // Przy wyłączaniu pluginu przywróć widoczność ustawioną przez ten plugin.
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

        if (first.equals("gui") || first.equals("settings")) {
            if (!(sender instanceof Player player)) {
                send(sender, "players-only");
                return true;
            }
            if (!hasPermission(sender, GUI_PERMISSION)) return true;
            openSettingsGui(player);
            return true;
        }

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
        if (sender.hasPermission(GUI_PERMISSION)) suggestions.add("gui");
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

    private void openSettingsGui(Player player) {
        SettingsMenuHolder holder = new SettingsMenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, 27,
                color("&8BerryVanish &7» &fUstawienia"));
        holder.setInventory(inventory);

        ItemStack filler = createMenuItem(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler.clone());
        }

        inventory.setItem(4, createMenuItem(
                Material.BOOK,
                "&bUstawienia Vanisha",
                List.of("&7Kliknij przełącznik, aby zmienić opcję.",
                        "&7Zmiany zapisują się automatycznie.")));

        boolean pickupAllowed = !getConfig().getBoolean("settings.block-item-pickup", true);
        boolean breakAllowed = !getConfig().getBoolean(
                "settings.block-block-break",
                getConfig().getBoolean("settings.block-interactions", true));
        boolean placeAllowed = !getConfig().getBoolean(
                "settings.block-block-place",
                getConfig().getBoolean("settings.block-interactions", true));

        inventory.setItem(10, createToggleItem(
                Material.HOPPER, "&fPodnoszenie itemów", pickupAllowed));
        inventory.setItem(13, createToggleItem(
                Material.DIAMOND_PICKAXE, "&fNiszczenie bloków", breakAllowed));
        inventory.setItem(16, createToggleItem(
                Material.OAK_PLANKS, "&fStawianie bloków", placeAllowed));
        inventory.setItem(22, createMenuItem(
                Material.BARRIER, "&cZamknij", List.of("&7Kliknij, aby zamknąć menu.")));

        player.openInventory(inventory);
    }

    private ItemStack createToggleItem(Material material, String displayName, boolean allowed) {
        String status = allowed ? "&aDOZWOLONE" : "&cZABLOKOWANE";
        return createMenuItem(material, displayName,
                List.of("&7Aktualny status: " + status, "", "&eKliknij, aby przełączyć."));
    }

    private ItemStack createMenuItem(Material material, String displayName, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(displayName));
            meta.setLore(lore.stream().map(this::color).toList());
            item.setItemMeta(meta);
        }
        return item;
    }

    private void toggleSetting(Player player, String path, boolean fallbackBlocked) {
        boolean currentlyBlocked = getConfig().getBoolean(path, fallbackBlocked);
        getConfig().set(path, !currentlyBlocked);
        saveConfig();
        openSettingsGui(player);
    }

    @EventHandler
    public void onSettingsGuiClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof SettingsMenuHolder)) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        if (!player.hasPermission(GUI_PERMISSION)) {
            player.closeInventory();
            send(player, "no-permission");
            return;
        }

        switch (event.getRawSlot()) {
            case 10 -> toggleSetting(player, "settings.block-item-pickup", true);
            case 13 -> toggleSetting(player, "settings.block-block-break",
                    getConfig().getBoolean("settings.block-interactions", true));
            case 16 -> toggleSetting(player, "settings.block-block-place",
                    getConfig().getBoolean("settings.block-interactions", true));
            case 22 -> player.closeInventory();
            default -> {
                // Pozostałe sloty są tylko dekoracją menu.
            }
        }
    }

    @EventHandler
    public void onSettingsGuiDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof SettingsMenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        Player joining = event.getPlayer();

        // Gracze z berryvanish.join automatycznie dołączają w trybie vanish.
        if (joining.hasPermission("berryvanish.join")) {
            vanishedPlayers.add(joining.getUniqueId());
            event.setJoinMessage(null);
        }

        // Ukryj osoby na vanishu także przed graczami, którzy dopiero dołączyli.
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
        Player player = event.getPlayer();
        if (!isVanished(player)
                || !getConfig().getBoolean("settings.block-interactions", true)) {
            return;
        }

        // Lewy klik nie może blokować kopania — tę czynność kontroluje osobny przełącznik GUI.
        if (event.getAction() == Action.LEFT_CLICK_BLOCK
                || event.getAction() == Action.LEFT_CLICK_AIR) {
            return;
        }

        // Pozwól stawiać bloki, jeśli osobny przełącznik stawiania jest włączony.
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK
                && event.getItem() != null
                && event.getItem().getType().isBlock()) {
            boolean placeBlocked = getConfig().getBoolean(
                    "settings.block-block-place",
                    getConfig().getBoolean("settings.block-interactions", true));
            if (!placeBlocked) {
                return;
            }
        }

        event.setCancelled(true);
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
        boolean blocked = getConfig().getBoolean(
                "settings.block-block-break",
                getConfig().getBoolean("settings.block-interactions", true));
        if (isVanished(event.getPlayer()) && blocked) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        boolean blocked = getConfig().getBoolean(
                "settings.block-block-place",
                getConfig().getBoolean("settings.block-interactions", true));
        if (isVanished(event.getPlayer()) && blocked) {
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
        String message = color(getConfig().getString("messages." + key, "&cBrak wiadomości: " + key));
        sender.sendMessage(prefix + message);
    }

    private void send(CommandSender sender, String key, String placeholder, String value) {
        String prefix = color(getConfig().getString("messages.prefix", ""));
        String message = getConfig().getString("messages." + key, "&cBrak wiadomości: " + key);
        message = message.replace(placeholder, value);
        sender.sendMessage(prefix + color(message));
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message == null ? "" : message);
    }

    private static final class SettingsMenuHolder implements InventoryHolder {
        private Inventory inventory;

        private void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
