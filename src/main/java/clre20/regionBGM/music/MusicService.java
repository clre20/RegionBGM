package clre20.regionBGM.music;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.bedrock.Bedrock;
import clre20.regionBGM.model.Playlist;
import clre20.regionBGM.model.Region;
import clre20.regionBGM.model.Rule;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.sound.SoundStop;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 播放核心：定時（預設每 0.5 秒）檢查每位線上玩家所在的區域與時段，決定要播什麼。
 * 不監聽移動事件；玩家狀態以 UUID 為鍵，離線時移除。時間用現實毫秒計算，不受 TPS 影響。
 * 只在主執行緒使用。
 */
public final class MusicService implements Listener {

    private static final long RETRY_EMPTY_MS = 10_000L;
    private static final long RETRY_UNAVAILABLE_MS = 5_000L;

    /** 一位玩家的播放狀態。 */
    public static final class State {
        final boolean bedrock;
        long readyAt;
        String key;
        String regionName;
        int playlistIndex;
        List<String> order;
        int pos;
        Track playing;
        Sound.Source source;
        long startedAt;
        long endAt;
        long nextAt;
        long lastVanillaStop;
        long previewUntil;

        State(boolean bedrock, long readyAt) {
            this.bedrock = bedrock;
            this.readyAt = readyAt;
        }

        public String regionName() { return regionName; }
        public Track playing() { return playing; }
        public long endAt() { return endAt; }
        public long nextAt() { return nextAt; }
        public boolean previewing(long now) { return previewUntil > now; }
    }

    private final RegionBGM plugin;
    private final Map<UUID, State> states = new HashMap<>();
    private BukkitTask task;

    public MusicService(RegionBGM plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stopTask();
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            states.computeIfAbsent(p.getUniqueId(), k -> new State(Bedrock.is(k), now));
        }
        int every = plugin.config().checkIntervalTicks();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, every, every);
    }

    private void stopTask() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /** 關服：停掉所有人的音樂。 */
    public void shutdown() {
        stopTask();
        stopAll();
        states.clear();
    }

    /** 重載或大幅修改後：停掉所有人的音樂，重新判斷。 */
    public void stopAll() {
        for (Map.Entry<UUID, State> e : states.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            State st = e.getValue();
            if (p != null) {
                stopCurrent(p, st);
            }
            st.key = null;
            st.regionName = null;
            st.order = null;
            st.previewUntil = 0;
        }
    }

    public State state(UUID id) {
        return states.get(id);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        long ready = System.currentTimeMillis() + plugin.config().joinDelaySeconds() * 1000L;
        states.put(id, new State(Bedrock.is(id), ready));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        states.remove(event.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------ 每次檢查

    private void tick() {
        long now = System.currentTimeMillis();
        LocalTime clock = LocalTime.now(plugin.config().zone());
        for (Player p : Bukkit.getOnlinePlayers()) {
            State st = states.get(p.getUniqueId());
            if (st == null || now < st.readyAt) {
                continue;
            }
            if (st.previewUntil != 0) {
                if (now < st.previewUntil) {
                    continue;
                }
                st.previewUntil = 0;
                st.playing = null;
                st.key = null;
                st.nextAt = now;
            }
            try {
                update(p, st, now, clock);
            } catch (RuntimeException e) {
                plugin.getLogger().warning(plugin.messages().console("tick-error", "player", p.getName(), "reason", String.valueOf(e)));
            }
        }
    }

    private void update(Player p, State st, long now, LocalTime clock) {
        Location loc = p.getLocation();
        World world = loc.getWorld();
        Region region = world == null ? null
                : plugin.index().find(world.getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        Rule rule = null;
        int ruleIndex = -1;
        if (region != null) {
            ruleIndex = region.match(world.getTime(), clock);
            rule = ruleIndex < 0 ? null : region.rules.get(ruleIndex);
        }
        String key = rule == null || rule.silent || rule.playlists.isEmpty() ? null
                : region.name + "#" + region.revision + "#" + ruleIndex;
        if (!Objects.equals(key, st.key)) {
            switchTo(p, st, key, rule, now);
        }
        st.regionName = region == null ? null : region.name;
        if (key == null) {
            return;
        }
        if (st.playing != null && now >= st.endAt) {
            st.playing = null;
            st.nextAt = now + (region.gap != null ? region.gap : plugin.config().defaultGap()).randomMillis();
        }
        if (st.playing == null) {
            if (now >= st.nextAt) {
                startNext(p, st, region, rule, now);
            }
        } else {
            repeatVanillaStop(p, st, now);
        }
    }

    private void switchTo(Player p, State st, String key, Rule rule, long now) {
        boolean keep = st.playing != null && key != null && contains(rule, st.playing.ref());
        if (!keep) {
            stopCurrent(p, st);
            st.nextAt = now + plugin.config().switchDelaySeconds() * 1000L;
        }
        st.key = key;
        st.playlistIndex = 0;
        st.order = null;
        st.pos = 0;
    }

    /** 規則的播放清單裡有沒有這首（換區域時有的話不打斷）。 */
    private boolean contains(Rule rule, String ref) {
        for (String name : rule.playlists) {
            Playlist pl = plugin.playlists().get(name);
            if (pl == null) {
                continue;
            }
            for (String entry : pl.tracks) {
                if (refOf(entry).equalsIgnoreCase(ref)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 去掉 |秒數 的寫法。 */
    public static String refOf(String entry) {
        int bar = entry.lastIndexOf('|');
        return (bar > 0 ? entry.substring(0, bar) : entry).trim();
    }

    private void startNext(Player p, State st, Region region, Rule rule, long now) {
        for (int attempt = 0; attempt < 50; attempt++) {
            String entry = nextEntry(st, rule);
            if (entry == null) {
                st.nextAt = now + RETRY_EMPTY_MS;
                return;
            }
            Track t = plugin.library().resolve(entry);
            if (t == null || t.custom() && !plugin.packs().ready(p, st.bedrock)) {
                continue;
            }
            Sound.Source source = region.category != null ? region.category : plugin.config().defaultCategory();
            play(p, st, t, source, now);
            return;
        }
        st.nextAt = now + RETRY_UNAVAILABLE_MS;
    }

    /** 規則裡的下一首：一個播放清單播完一輪就換下一個清單。 */
    private String nextEntry(State st, Rule rule) {
        int n = rule.playlists.size();
        for (int guard = 0; guard <= n; guard++) {
            if (st.order != null && st.pos < st.order.size()) {
                return st.order.get(st.pos++);
            }
            if (st.order != null) {
                st.playlistIndex = (st.playlistIndex + 1) % n;
            }
            Playlist pl = plugin.playlists().get(rule.playlists.get(st.playlistIndex % n));
            st.order = pl == null ? List.of() : order(pl);
            st.pos = 0;
        }
        return null;
    }

    private static List<String> order(Playlist pl) {
        List<String> out = new ArrayList<>(pl.tracks);
        switch (pl.mode) {
            case SHUFFLE -> Collections.shuffle(out);
            case RANDOM -> {
                List<String> picks = new ArrayList<>(out.size());
                for (int i = 0; i < out.size(); i++) {
                    picks.add(out.get(ThreadLocalRandom.current().nextInt(out.size())));
                }
                return picks;
            }
            default -> {
            }
        }
        return out;
    }

    private void play(Player p, State st, Track t, Sound.Source source, long now) {
        if (plugin.config().stopVanillaOnStart()) {
            p.stopSound(SoundStop.source(Sound.Source.MUSIC));
        }
        // 跟著玩家播放：玩家走動時不會因為距離變小聲
        p.playSound(Sound.sound(t.sound(), source, 1f, 1f), Sound.Emitter.self());
        st.playing = t;
        st.source = source;
        st.startedAt = now;
        st.endAt = now + t.millis();
        st.lastVanillaStop = now;
    }

    /** 播放期間定時停掉客戶端自己開始播的原版背景音樂。 */
    private void repeatVanillaStop(Player p, State st, long now) {
        int every = plugin.config().stopVanillaIntervalSeconds();
        if (every <= 0 || now - st.lastVanillaStop < every * 1000L) {
            return;
        }
        st.lastVanillaStop = now;
        if (st.source != Sound.Source.MUSIC) {
            p.stopSound(SoundStop.source(Sound.Source.MUSIC));
            return;
        }
        // 我們也在「音樂」類別：只停原版背景音樂的音效，不停自己這首
        Key own = st.playing.sound();
        for (Key k : plugin.library().vanillaMusic()) {
            if (!k.equals(own)) {
                p.stopSound(SoundStop.named(k));
            }
        }
    }

    private void stopCurrent(Player p, State st) {
        if (st.playing != null) {
            p.stopSound(SoundStop.namedOnSource(st.playing.sound(), st.source));
            st.playing = null;
        }
    }

    // ------------------------------------------------------------ 試聽

    /** 管理員試聽：暫停區域音樂，播完（或按停止）後恢復。 */
    public boolean preview(Player p, String entry) {
        State st = states.get(p.getUniqueId());
        Track t = plugin.library().resolve(entry);
        if (st == null || t == null) {
            return false;
        }
        stopCurrent(p, st);
        long now = System.currentTimeMillis();
        Sound.Source source = plugin.config().defaultCategory();
        play(p, st, t, source, now);
        st.previewUntil = st.endAt;
        st.key = null;
        return true;
    }

    public void stopPreview(Player p) {
        State st = states.get(p.getUniqueId());
        if (st == null || st.previewUntil == 0) {
            return;
        }
        stopCurrent(p, st);
        st.previewUntil = 1;
    }
}
