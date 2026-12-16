package kg.studyspace.logic;

import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Разбор строк с часами работы вида «Пн–Пт: 08:00–22:00; Сб–Вс: 09:00–22:00».
 * Результат: массив из 7 списков интервалов (0 = понедельник). Интервал — int[]{начало, конец} в минутах.
 * Если место работает после полуночи, конец больше 1440 (02:00 → 1560). null — часы неизвестны.
 */
public final class Hours {
    private static final List<String> DAYS = List.of("пн", "вт", "ср", "чт", "пт", "сб", "вс");
    public static final String[] DAY_NAMES = {"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};
    private static final String DASH = "[–—-]";
    private static final Pattern TIME = Pattern.compile("(\\d{1,2}:\\d{2})\\s*" + DASH + "\\s*(\\d{1,2}:\\d{2})");

    private Hours() { }

    @SuppressWarnings("unchecked")
    public static List<int[]>[] parse(String text) {
        if (text == null || text.isBlank()) return null;
        String low = text.trim().toLowerCase();
        List<int[]>[] res = new List[7];
        for (int d = 0; d < 7; d++) res[d] = new ArrayList<>();
        if (low.equals("круглосуточно") || low.equals("24/7")) {
            for (int d = 0; d < 7; d++) res[d].add(new int[]{0, 1440});
            return res;
        }
        boolean found = false;
        for (String chunk : text.split(";")) {
            int colon = chunk.indexOf(':');
            if (colon < 0) continue;
            List<Integer> days = parseDays(chunk.substring(0, colon));
            String timePart = chunk.substring(colon + 1).trim().toLowerCase();
            if (days.isEmpty()) continue;
            if (timePart.contains("круглосуточно") || timePart.contains("24/7")) {
                for (int d : days) { res[d].clear(); res[d].add(new int[]{0, 1440}); }
                found = true;
                continue;
            }
            Matcher m = TIME.matcher(timePart);
            if (!m.find()) continue;
            int start = minutes(m.group(1)), end = minutes(m.group(2));
            if (end <= start) end += 1440;
            for (int d : days) { res[d].clear(); res[d].add(new int[]{start, end}); }
            found = true;
        }
        return found ? res : null;
    }

    private static int minutes(String t) {
        String[] p = t.trim().split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    private static Integer dayIndex(String token) {
        String t = token.trim().toLowerCase();
        if (t.length() < 2) return null;
        int i = DAYS.indexOf(t.substring(0, 2));
        return i < 0 ? null : i;
    }

    private static List<Integer> parseDays(String spec) {
        List<Integer> out = new ArrayList<>();
        for (String part : spec.split(",")) {
            part = part.trim();
            if (part.isEmpty()) continue;
            String[] bits = part.split(DASH);
            if (bits.length == 2) {
                Integer a = dayIndex(bits[0]), b = dayIndex(bits[1]);
                if (a == null || b == null) continue;
                int i = a;
                while (true) {
                    out.add(i);
                    if (i == b) break;
                    i = (i + 1) % 7;
                }
            } else {
                Integer i = dayIndex(part);
                if (i != null) out.add(i);
            }
        }
        return out;
    }

    /** true / false, или null если часы неизвестны. */
    public static Boolean isOpen(List<int[]>[] h, LocalDateTime now) {
        if (h == null) return null;
        int d = now.getDayOfWeek().getValue() - 1;
        int minute = now.getHour() * 60 + now.getMinute();
        for (int[] iv : h[d]) if (iv[0] <= minute && minute < iv[1]) return true;
        for (int[] iv : h[(d + 6) % 7]) if (iv[1] > 1440 && minute < iv[1] - 1440) return true;
        return false;
    }

    /** «21:00», «круглосуточно» или null, если сейчас закрыто. */
    public static String closesAt(List<int[]>[] h, LocalDateTime now) {
        if (!Boolean.TRUE.equals(isOpen(h, now))) return null;
        int d = now.getDayOfWeek().getValue() - 1;
        int minute = now.getHour() * 60 + now.getMinute();
        for (int[] iv : h[d]) {
            if (iv[0] <= minute && minute < iv[1]) {
                if (iv[0] == 0 && iv[1] == 1440) return "круглосуточно";
                return fmt(iv[1]);
            }
        }
        for (int[] iv : h[(d + 6) % 7]) if (iv[1] > 1440) return fmt(iv[1] - 1440);
        return null;
    }

    private static String fmt(int m) {
        return String.format("%02d:%02d", (m / 60) % 24, m % 60);
    }

    /** Таблица для карточки места: 7 строк {day, text}. */
    public static List<Map<String, Object>> table(List<int[]>[] h) {
        if (h == null) return null;
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int d = 0; d < 7; d++) {
            String txt;
            if (h[d].isEmpty()) txt = "Выходной";
            else if (h[d].get(0)[0] == 0 && h[d].get(0)[1] == 1440) txt = "Круглосуточно";
            else txt = fmt(h[d].get(0)[0]) + " – " + fmt(h[d].get(0)[1]);
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("day", DAY_NAMES[d]);
            r.put("text", txt);
            rows.add(r);
        }
        return rows;
    }

    /** Часы (целые), когда место открыто в этот день — для прогноза. */
    public static List<Integer> openHoursOfDay(List<int[]>[] h, int weekday) {
        List<Integer> out = new ArrayList<>();
        if (h == null) {
            for (int i = 8; i <= 22; i++) out.add(i);
            return out;
        }
        TreeSet<Integer> set = new TreeSet<>();
        for (int[] iv : h[weekday]) {
            int end = Math.min(iv[1], 1440);
            int last = end / 60 + (end % 60 != 0 ? 1 : 0);
            for (int hr = iv[0] / 60; hr < last; hr++) if (hr >= 0 && hr < 24) set.add(hr);
        }
        out.addAll(set);
        return out;
    }
}
