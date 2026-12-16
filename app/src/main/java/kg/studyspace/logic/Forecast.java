package kg.studyspace.logic;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Прогноз загруженности по часам («AI-прогноз»).
 * 1) Базовый профиль по типу места, часу и дню недели.
 * 2) Отметки «Я здесь» за 4 недели в тот же день недели и час смешиваются с профилем.
 * 3) Отметки за последние 60 минут сильнее всего влияют на «сейчас».
 * 4) «Лучшее время» — час с наименьшей загрузкой среди оставшихся часов 8:00–21:00.
 */
public final class Forecast {
    public record Checkin(LocalDateTime at, String level) { }

    private static final double[] CAFE = {.1, .1, .1, .1, .1, .1, .1, .2, .35, .45, .4, .5, .75, .8, .6, .45, .5, .6, .75, .8, .65, .45, .3, .2};
    private static final double[] COWORK = {.15, .15, .15, .15, .15, .15, .15, .2, .35, .6, .75, .8, .65, .7, .8, .75, .65, .55, .45, .4, .35, .3, .2, .15};
    private static final double[] LIBRARY = {.05, .05, .05, .05, .05, .05, .05, .05, .25, .35, .45, .5, .55, .6, .75, .85, .8, .65, .45, .3, .2, .1, .05, .05};
    private static final double[] PARK = {.05, .05, .05, .05, .05, .05, .05, .15, .2, .25, .3, .35, .45, .5, .5, .55, .6, .6, .55, .45, .3, .2, .1, .05};

    private Forecast() { }

    public static double levelValue(String level) {
        return switch (level) {
            case "low" -> 0.2;
            case "mid" -> 0.55;
            case "high" -> 0.9;
            default -> -1;
        };
    }

    public static String levelOf(double v) {
        return v < 0.45 ? "low" : (v < 0.7 ? "mid" : "high");
    }

    static double base(String type, int weekday, int hour) {
        double[] prof = switch (type == null ? "" : type) {
            case "Коворкинг" -> COWORK;
            case "Библиотека" -> LIBRARY;
            case "Парк" -> PARK;
            default -> CAFE;
        };
        double v = prof[hour];
        if (weekday >= 5) {
            if ("Библиотека".equals(type)) v *= 0.7;
            else if ("Коворкинг".equals(type)) v *= 0.6;
            else v = Math.min(1.0, v * 1.2);
        }
        return v;
    }

    /**
     * @param weekday null — прогноз на сегодня (с учётом «сейчас»), иначе 0..6 — на другой день недели.
     */
    public static Map<String, Object> day(String type, List<Integer> openHours, List<Checkin> checkins,
                                          LocalDateTime now, Integer weekday) {
        int wd = weekday == null ? now.getDayOfWeek().getValue() - 1 : weekday;
        Map<Integer, List<Double>> slot = new HashMap<>();
        List<Double> recent = new ArrayList<>();
        for (Checkin c : checkins) {
            if (c.at().isBefore(now.minusDays(28))) continue;
            double val = levelValue(c.level());
            if (val < 0) continue;
            if (c.at().getDayOfWeek().getValue() - 1 == wd) slot.computeIfAbsent(c.at().getHour(), k -> new ArrayList<>()).add(val);
            if (Duration.between(c.at(), now).toMinutes() <= 60 && !c.at().isAfter(now)) recent.add(val);
        }
        List<Map<String, Object>> hours = new ArrayList<>();
        Map<String, Object> cur = null;
        for (int h : openHours) {
            double b = base(type, wd, h);
            List<Double> obs = slot.getOrDefault(h, List.of());
            double k = 3.0;
            double v = (b * k + obs.stream().mapToDouble(Double::doubleValue).sum()) / (k + obs.size());
            if (weekday == null && h == now.getHour() && !recent.isEmpty()) {
                double r = recent.stream().mapToDouble(Double::doubleValue).average().orElse(v);
                v = 0.3 * v + 0.7 * r;
            }
            v = Math.round(Math.min(1.0, Math.max(0.0, v)) * 100) / 100.0;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("hour", h);
            row.put("value", v);
            row.put("level", levelOf(v));
            row.put("past", weekday == null && h < now.getHour());
            hours.add(row);
            if (weekday == null && h == now.getHour()) cur = row;
        }
        List<Map<String, Object>> future = hours.stream().filter(x -> !(Boolean) x.get("past")).toList();
        if (future.isEmpty()) future = hours;
        List<Map<String, Object>> study = future.stream().filter(x -> (int) x.get("hour") >= 8 && (int) x.get("hour") <= 21).toList();
        if (study.isEmpty()) study = future;
        Integer best = study.stream()
                .min(Comparator.comparingDouble((Map<String, Object> x) -> (double) x.get("value")).thenComparingInt(x -> (int) x.get("hour")))
                .map(x -> (Integer) x.get("hour")).orElse(null);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("hours", hours);
        out.put("now", cur);
        out.put("best_hour", best);
        out.put("based_on_checkins", slot.values().stream().mapToInt(List::size).sum());
        return out;
    }
}
