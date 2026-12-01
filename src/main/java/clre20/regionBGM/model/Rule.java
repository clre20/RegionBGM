package clre20.regionBGM.model;

import clre20.regionBGM.util.GameTime;
import clre20.regionBGM.util.RealTime;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 區域的一條時段規則：條件（遊戲時段、現實時段，沒設定的條件視為符合）都符合時，
 * 播放這些播放清單（依序輪流），或設為無配樂。區域由上往下找，第一條符合的生效。
 */
public final class Rule {

    public final List<String> playlists = new ArrayList<>();
    public boolean silent;
    public GameTime gameTime;
    public RealTime realTime;

    public boolean matches(long dayTime, LocalTime now) {
        return (gameTime == null || gameTime.contains(dayTime)) && (realTime == null || realTime.contains(now));
    }

    public Rule copy() {
        Rule r = new Rule();
        r.playlists.addAll(playlists);
        r.silent = silent;
        r.gameTime = gameTime;
        r.realTime = realTime;
        return r;
    }
}
