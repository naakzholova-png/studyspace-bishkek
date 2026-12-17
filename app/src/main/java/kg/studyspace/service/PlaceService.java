package kg.studyspace.service;

import kg.studyspace.logic.Forecast;
import kg.studyspace.logic.Geo;
import kg.studyspace.logic.Hours;
import kg.studyspace.web.ApiException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/** Места: список с фильтрами, расстояния, «открыто сейчас», карточка и прогноз. */
@Service
public class PlaceService {
    private final JdbcTemplate jdbc;

    public PlaceService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Фильтры из адреса /api/places?wifi=true&... */
    public record Filters(String q, String type, boolean free, boolean wifi, boolean sockets, boolean quiet,
                          boolean openNow, boolean bookable, boolean favorites) { }

    public Map<String, Object> row(int placeId) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT * FROM places WHERE id=?", placeId);
        if (r.isEmpty()) throw new ApiException(404, "Место не найдено");
        return r.get(0);
    }

    public List<Forecast.Checkin> checkins(int placeId) {
        List<Forecast.Checkin> out = new ArrayList<>();
        for (Map<String, Object> c : jdbc.queryForList("SELECT created_at, level FROM checkins WHERE place_id=? AND created_at>=?",
                placeId, LocalDateTime.now().minusDays(28))) {
            out.add(new Forecast.Checkin(Db.ts(c.get("created_at")), Db.s(c.get("level"))));
        }
        return out;
    }

    public Map<String, Object> forecast(Map<String, Object> row, Integer weekday) {
        LocalDateTime now = LocalDateTime.now();
        int wd = weekday == null ? now.getDayOfWeek().getValue() - 1 : weekday;
        List<int[]>[] h = Hours.parse(Db.s(row.get("hours_text")));
        return Forecast.day(Db.s(row.get("type")), Hours.openHoursOfDay(h, wd), checkins(Db.i(row.get("id"))), now, weekday);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> summary(Map<String, Object> r, double[] origin, Long userId) {
        LocalDateTime now = LocalDateTime.now();
        int id = Db.i(r.get("id"));
        List<int[]>[] h = Hours.parse(Db.s(r.get("hours_text")));
        Map<String, Object> fc = forecast(r, null);
        Map<String, Object> cur = (Map<String, Object>) fc.get("now");
        Map<String, Object> rating = jdbc.queryForList("SELECT AVG(CAST(rating AS DOUBLE)) a, COUNT(*) n FROM reviews WHERE place_id=?", id).get(0);

        Map<String, Object> d = new LinkedHashMap<>();
        d.put("id", id);
        d.put("name", r.get("name"));
        d.put("type", r.get("type"));
        d.put("address", r.get("address"));
        d.put("lat", Db.d(r.get("lat")));
        d.put("lng", Db.d(r.get("lng")));
        d.put("price_text", r.get("price_text"));
        d.put("is_free", Db.i(r.get("is_free")));
        d.put("price_per_hour", Db.i(r.get("price_per_hour")));
        d.put("wifi", Db.i(r.get("wifi")));
        d.put("sockets", Db.i(r.get("sockets")));
        d.put("quiet", Db.i(r.get("quiet")));
        d.put("food", Db.i(r.get("food")));
        d.put("bookable", Db.isOne(r.get("bookable")));
        Object photo = r.get("photo_url");
        if (photo == null || photo.toString().isBlank()) {
            // нет своей фотки у места — берём последнее фото из отзывов
            List<Map<String, Object>> ph = jdbc.queryForList("SELECT id FROM reviews WHERE place_id=? AND photo IS NOT NULL ORDER BY id DESC LIMIT 1", id);
            photo = ph.isEmpty() ? null : "/api/reviews/" + Db.l(ph.get(0).get("id")) + "/photo";
        }
        d.put("photo_url", photo);
        d.put("open_now", Hours.isOpen(h, now));
        d.put("closes_at", Hours.closesAt(h, now));
        d.put("busy_now", cur == null ? null : cur.get("level"));
        Double avg = Db.d(rating.get("a"));
        d.put("rating", avg == null ? null : Math.round(avg * 10) / 10.0);
        d.put("reviews", Db.i(rating.get("n")));
        d.put("distance_km", null);
        d.put("distance", null);
        Double lat = Db.d(r.get("lat")), lng = Db.d(r.get("lng"));
        if (origin != null && lat != null && lng != null) {
            double km = Geo.distanceKm(origin[0], origin[1], lat, lng);
            d.put("distance_km", Math.round(km * 1000) / 1000.0);
            d.put("distance", Geo.format(km));
        }
        if (userId != null) {
            d.put("is_favorite", !jdbc.queryForList("SELECT 1 FROM favorites WHERE user_id=? AND place_id=?", userId, id).isEmpty());
        }
        return d;
    }

    public List<Map<String, Object>> list(Filters f, double[] origin, Long userId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT * FROM places ORDER BY id")) {
            String hay = (r.get("name") + " " + r.get("address") + " " + r.get("type")).toLowerCase();
            if (f.q() != null && !f.q().isBlank() && !hay.contains(f.q().toLowerCase().trim())) continue;
            if (f.type() != null && !f.type().isBlank() && !f.type().equals(r.get("type"))) continue;
            if (f.free() && !Db.isOne(r.get("is_free"))) continue;
            if (f.wifi() && !Db.isOne(r.get("wifi"))) continue;
            if (f.sockets() && !Db.isOne(r.get("sockets"))) continue;
            if (f.quiet() && !Db.isOne(r.get("quiet"))) continue;
            if (f.bookable() && !Db.isOne(r.get("bookable"))) continue;
            Map<String, Object> s = summary(r, origin, userId);
            if (f.openNow() && !Boolean.TRUE.equals(s.get("open_now"))) continue;
            if (f.favorites() && !Boolean.TRUE.equals(s.get("is_favorite"))) continue;
            out.add(s);
        }
        if (origin != null) {
            out.sort(Comparator.comparing((Map<String, Object> p) -> p.get("distance_km") == null)
                    .thenComparingDouble(p -> p.get("distance_km") == null ? 0 : (Double) p.get("distance_km")));
        }
        return out;
    }

    public Map<String, Object> detail(int placeId, double[] origin, Long userId) {
        Map<String, Object> r = row(placeId);
        Map<String, Object> d = summary(r, origin, userId);
        d.put("hours", Hours.table(Hours.parse(Db.s(r.get("hours_text")))));
        d.put("hours_text", r.get("hours_text"));
        d.put("notes", r.get("notes"));
        d.put("capacity", Db.i(r.get("capacity")));
        d.put("forecast", forecast(r, null));
        Map<String, Object> noise = new LinkedHashMap<>();
        for (Map<String, Object> n : jdbc.queryForList("SELECT noise, COUNT(*) n FROM checkins WHERE place_id=? AND noise IS NOT NULL "
                + "AND created_at>=? GROUP BY noise", placeId, LocalDateTime.now().minusDays(28))) {
            noise.put(Db.s(n.get("noise")), Db.i(n.get("n")));
        }
        d.put("noise_votes", noise);
        return d;
    }
}
