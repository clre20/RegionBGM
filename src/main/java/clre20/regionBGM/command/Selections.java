package clre20.regionBGM.command;

import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 管理員用 /bgm pos1、pos2 選的兩個角落（只存世界名稱與座標，離線時清除）。 */
public final class Selections implements Listener {

    public record Corner(String world, int x, int y, int z) {
        public static Corner of(Location loc) {
            return new Corner(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        }

        @Override
        public String toString() {
            return x + ", " + y + ", " + z;
        }
    }

    private final Map<UUID, Corner[]> selections = new HashMap<>();

    public void set(UUID id, int which, Corner c) {
        selections.computeIfAbsent(id, k -> new Corner[2])[which] = c;
    }

    /** 兩個角落都選好而且在同一個世界時回傳，否則回傳 null。 */
    public Corner[] complete(UUID id) {
        Corner[] s = selections.get(id);
        if (s == null || s[0] == null || s[1] == null || !s[0].world().equals(s[1].world())) {
            return null;
        }
        return s;
    }

    public void clear(UUID id) {
        selections.remove(id);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        selections.remove(event.getPlayer().getUniqueId());
    }
}
