package clre20.regionBGM.util;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/** 現實時段：「HH:mm-HH:mm」，結束比開始早時代表跨過午夜（例如 22:00-06:00）。 */
public record RealTime(LocalTime from, LocalTime to) {

    public static RealTime parse(String text) {
        if (text == null) {
            return null;
        }
        String t = text.replace(" ", "").replace('～', '-').replace('~', '-').replace('：', ':');
        int dash = t.indexOf('-');
        if (dash <= 0) {
            return null;
        }
        try {
            LocalTime a = time(t.substring(0, dash));
            LocalTime b = time(t.substring(dash + 1));
            return a.equals(b) ? null : new RealTime(a, b);
        } catch (DateTimeParseException | NumberFormatException e) {
            return null;
        }
    }

    private static LocalTime time(String s) {
        if (s.equals("24:00")) {
            return LocalTime.MAX;
        }
        String[] p = s.split(":");
        if (p.length != 2) {
            throw new NumberFormatException(s);
        }
        return LocalTime.of(Integer.parseInt(p[0]), Integer.parseInt(p[1]));
    }

    public boolean contains(LocalTime now) {
        return from.isBefore(to) ? !now.isBefore(from) && now.isBefore(to) : !now.isBefore(from) || now.isBefore(to);
    }

    @Override
    public String toString() {
        return fmt(from) + "-" + fmt(to);
    }

    private static String fmt(LocalTime t) {
        return t.equals(LocalTime.MAX) ? "24:00" : String.format("%02d:%02d", t.getHour(), t.getMinute());
    }
}
