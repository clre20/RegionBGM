package clre20.regionBGM.command;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.gui.MainMenu;
import clre20.regionBGM.gui.RegionMenu;
import clre20.regionBGM.model.Region;
import clre20.regionBGM.music.MusicService;
import clre20.regionBGM.music.Track;
import clre20.regionBGM.music.TrackLibrary;
import clre20.regionBGM.region.RegionIndex;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /regionbgm（別名 /bgm、/rbgm）。 */
public final class BgmCommand implements TabExecutor {

    private static final String ADMIN = "regionbgm.admin";
    private static final List<String> SUBS = List.of("help", "info", "gui", "pos1", "pos2", "create", "delete", "edit",
            "list", "playlist", "reload", "version");

    private final RegionBGM plugin;

    public BgmCommand(RegionBGM plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String sub = args.length == 0 ? (sender.hasPermission(ADMIN) && sender instanceof Player ? "gui" : "help")
                : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help" -> help(sender, label);
            case "info" -> info(sender);
            case "gui" -> {
                Player p = admin(sender, true);
                if (p != null) {
                    new MainMenu(plugin).open(p);
                }
            }
            case "pos1", "pos2" -> {
                Player p = admin(sender, true);
                if (p != null) {
                    Selections.Corner c = Selections.Corner.of(p.getLocation());
                    plugin.selections().set(p.getUniqueId(), sub.equals("pos1") ? 0 : 1, c);
                    plugin.messages().send(p, sub.equals("pos1") ? "selection.pos1" : "selection.pos2", "pos", c.toString(), "world", c.world());
                }
            }
            case "create" -> {
                if (!checkAdmin(sender)) {
                    return true;
                }
                if (args.length < 2) {
                    plugin.messages().send(sender, "usage.create", "label", label);
                    return true;
                }
                Region r = RegionActions.createRegion(plugin, sender, args[1], args.length >= 3 ? args[2] : null);
                if (r != null && sender instanceof Player p) {
                    plugin.selections().clear(p.getUniqueId());
                }
            }
            case "delete" -> {
                if (!checkAdmin(sender)) {
                    return true;
                }
                if (args.length < 2) {
                    plugin.messages().send(sender, "usage.delete", "label", label);
                    return true;
                }
                RegionActions.deleteRegion(plugin, sender, args[1]);
            }
            case "edit" -> {
                Player p = admin(sender, true);
                if (p == null) {
                    return true;
                }
                if (args.length < 2) {
                    plugin.messages().send(p, "usage.edit", "label", label);
                    return true;
                }
                Region r = plugin.regions().get(args[1]);
                if (r == null) {
                    plugin.messages().send(p, "region.not-found", "name", args[1]);
                    return true;
                }
                new RegionMenu(plugin, r).open(p);
            }
            case "list" -> {
                if (!checkAdmin(sender)) {
                    return true;
                }
                list(sender);
            }
            case "playlist" -> playlist(sender, label, args);
            case "reload" -> {
                if (!sender.hasPermission("regionbgm.reload")) {
                    plugin.messages().send(sender, "no-permission");
                    return true;
                }
                plugin.reload().thenRun(() -> plugin.messages().send(sender, "reloaded",
                        "regions", plugin.regions().all().size(), "playlists", plugin.playlists().all().size(),
                        "sounds", plugin.library().customFiles().size()));
            }
            case "version" -> {
                if (!sender.hasPermission("regionbgm.version")) {
                    plugin.messages().send(sender, "no-permission");
                    return true;
                }
                plugin.updateNotifier().showTo(sender);
            }
            default -> plugin.messages().send(sender, "unknown-command", "label", label);
        }
        return true;
    }

    private boolean checkAdmin(CommandSender sender) {
        if (sender.hasPermission(ADMIN)) {
            return true;
        }
        plugin.messages().send(sender, "no-permission");
        return false;
    }

    /** 需要管理員權限；needPlayer 時也必須是玩家。不符合時回傳 null 並告知原因。 */
    private Player admin(CommandSender sender, boolean needPlayer) {
        if (!checkAdmin(sender)) {
            return null;
        }
        if (sender instanceof Player p) {
            return p;
        }
        if (needPlayer) {
            plugin.messages().send(sender, "player-only");
        }
        return null;
    }

    private void help(CommandSender sender, String label) {
        if (!sender.hasPermission("regionbgm.help")) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        for (String line : plugin.messages().list("help.player", "label", label)) {
            plugin.messages().sendRaw(sender, line);
        }
        if (sender.hasPermission(ADMIN)) {
            for (String line : plugin.messages().list("help.admin", "label", label)) {
                plugin.messages().sendRaw(sender, line);
            }
        }
    }

    private void info(CommandSender sender) {
        if (!sender.hasPermission("regionbgm.info")) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        if (!(sender instanceof Player p)) {
            plugin.messages().send(sender, "player-only");
            return;
        }
        MusicService.State st = plugin.music().state(p.getUniqueId());
        String region = st == null || st.regionName() == null ? plugin.messages().get("info.none") : st.regionName();
        plugin.messages().send(p, "info.region", "region", region);
        long now = System.currentTimeMillis();
        Track t = st == null ? null : st.playing();
        if (t != null) {
            plugin.messages().send(p, "info.playing", "track", TrackLibrary.display(t.ref()),
                    "left", Math.max(0, (st.endAt() - now) / 1000));
        } else if (st != null && st.regionName() != null && st.nextAt() > now) {
            plugin.messages().send(p, "info.waiting", "seconds", (st.nextAt() - now + 999) / 1000);
        } else {
            plugin.messages().send(p, "info.silent");
        }
    }

    private void list(CommandSender sender) {
        List<Region> list = new ArrayList<>(plugin.regions().all());
        list.sort(RegionIndex.ORDER);
        plugin.messages().send(sender, "list.header", "count", list.size());
        for (Region r : list) {
            String range = r.wholeWorld ? plugin.messages().get("gui.region.whole-world")
                    : r.minX + ", " + r.minY + ", " + r.minZ + " ~ " + r.maxX + ", " + r.maxY + ", " + r.maxZ;
            plugin.messages().sendRaw(sender, plugin.messages().get("list.entry", "name", r.name, "world", r.world,
                    "range", range, "priority", r.priority));
        }
    }

    private void playlist(CommandSender sender, String label, String[] args) {
        if (!checkAdmin(sender)) {
            return;
        }
        if (args.length < 3 || !(args[1].equalsIgnoreCase("create") || args[1].equalsIgnoreCase("delete"))) {
            plugin.messages().send(sender, "usage.playlist", "label", label);
            return;
        }
        if (args[1].equalsIgnoreCase("create")) {
            RegionActions.createPlaylist(plugin, sender, args[2]);
        } else {
            RegionActions.deletePlaylist(plugin, sender, args[2]);
        }
    }

    // ------------------------------------------------------------ Tab 補全

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        boolean admin = sender.hasPermission(ADMIN);
        if (args.length == 1) {
            List<String> out = new ArrayList<>();
            for (String s : SUBS) {
                if (allowed(sender, s, admin)) {
                    out.add(s);
                }
            }
            return filter(out, args[0]);
        }
        if (!admin) {
            return List.of();
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            switch (sub) {
                case "delete", "edit" -> {
                    return filter(plugin.regions().names(), args[1]);
                }
                case "playlist" -> {
                    return filter(List.of("create", "delete"), args[1]);
                }
                case "create" -> {
                    return List.of();
                }
                default -> {
                    return List.of();
                }
            }
        }
        if (args.length == 3) {
            if (sub.equals("create")) {
                List<String> worlds = new ArrayList<>();
                for (World w : Bukkit.getWorlds()) {
                    worlds.add(w.getName());
                }
                return filter(worlds, args[2]);
            }
            if (sub.equals("playlist") && args[1].equalsIgnoreCase("delete")) {
                return filter(plugin.playlists().names(), args[2]);
            }
        }
        return List.of();
    }

    private static boolean allowed(CommandSender sender, String sub, boolean admin) {
        return switch (sub) {
            case "help" -> sender.hasPermission("regionbgm.help");
            case "info" -> sender.hasPermission("regionbgm.info");
            case "reload" -> sender.hasPermission("regionbgm.reload");
            case "version" -> sender.hasPermission("regionbgm.version");
            default -> admin;
        };
    }

    private static List<String> filter(List<String> options, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String o : options) {
            if (o.toLowerCase(Locale.ROOT).startsWith(p)) {
                out.add(o);
                if (out.size() >= 100) {
                    break;
                }
            }
        }
        return out;
    }
}
