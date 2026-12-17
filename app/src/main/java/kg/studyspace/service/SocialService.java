package kg.studyspace.service;

import kg.studyspace.web.ApiException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/** Отзывы, отметки «Я здесь», избранное и друзья. */
@Service
public class SocialService {
    private final JdbcTemplate jdbc;
    private final PlaceService places;

    public SocialService(JdbcTemplate jdbc, PlaceService places) {
        this.jdbc = jdbc;
        this.places = places;
    }

    // ---------- отзывы ----------
    public void addReview(long userId, int placeId, int rating, String text, List<String> tags) {
        addReview(userId, placeId, rating, text, tags, null);
    }

    public void addReview(long userId, int placeId, int rating, String text, List<String> tags, String photo) {
        if (photo != null && photo.isBlank()) photo = null;
        if (photo != null) {
            if (!photo.startsWith("data:image/jpeg;base64,") && !photo.startsWith("data:image/png;base64,") && !photo.startsWith("data:image/webp;base64,"))
                throw new ApiException(400, "Фото должно быть картинкой");
            if (photo.length() > 2_000_000) throw new ApiException(400, "Фото слишком большое");
        }
        if (rating < 1 || rating > 5) throw new ApiException(400, "Оценка от 1 до 5");
        places.row(placeId); // проверка, что место есть
        String t = text == null ? "" : text.trim();
        if (t.length() > 1000) t = t.substring(0, 1000);
        String tagStr = tags == null ? "" : String.join("|", tags.subList(0, Math.min(6, tags.size())));
        jdbc.update("INSERT INTO reviews (user_id,place_id,rating,text,tags,photo,created_at) VALUES (?,?,?,?,?,?,?)",
                userId, placeId, rating, t, tagStr, photo, LocalDateTime.now());
    }

    public List<Map<String, Object>> reviews(int placeId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT r.id, r.user_id, r.rating, r.text, r.tags, r.created_at, u.name, (r.photo IS NOT NULL) has_photo FROM reviews r "
                + "JOIN users u ON u.id=r.user_id WHERE r.place_id=? ORDER BY r.id DESC LIMIT 50", placeId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", Db.l(r.get("id")));
            m.put("user", r.get("name"));
            m.put("user_id", Db.l(r.get("user_id")));
            m.put("rating", Db.i(r.get("rating")));
            m.put("text", r.get("text"));
            String tags = Db.s(r.get("tags"));
            m.put("tags", tags == null || tags.isEmpty() ? List.of() : Arrays.asList(tags.split("\\|")));
            m.put("photo_url", Boolean.TRUE.equals(r.get("has_photo")) ? "/api/reviews/" + Db.l(r.get("id")) + "/photo" : null);
            m.put("created_at", Db.ts(r.get("created_at")).toString().replace('T', ' '));
            out.add(m);
        }
        return out;
    }

    /** Удалить свой отзыв (вместе с фото). */
    public void deleteReview(long userId, long reviewId) {
        int n = jdbc.update("DELETE FROM reviews WHERE id=? AND user_id=?", reviewId, userId);
        if (n == 0) throw new ApiException(404, "Отзыв не найден или он не ваш");
    }

    /** Картинка отзыва: [тип, байты] или null. */
    public Object[] reviewPhoto(long reviewId) {
        List<String> r = jdbc.queryForList("SELECT photo FROM reviews WHERE id=?", String.class, reviewId);
        if (r.isEmpty() || r.get(0) == null) return null;
        String s = r.get(0);
        int comma = s.indexOf(',');
        String type = s.substring(5, s.indexOf(';'));
        return new Object[]{type, Base64.getDecoder().decode(s.substring(comma + 1))};
    }

    // ---------- «Я здесь» ----------
    public void checkin(long userId, int placeId, String level, String noise) {
        if (!List.of("low", "mid", "high").contains(level)) throw new ApiException(400, "Неверный уровень");
        if (noise != null && !List.of("quiet", "normal", "loud").contains(noise)) throw new ApiException(400, "Неверный уровень шума");
        places.row(placeId);
        jdbc.update("INSERT INTO checkins (user_id,place_id,level,noise,created_at) VALUES (?,?,?,?,?)",
                userId, placeId, level, noise, LocalDateTime.now());
    }

    // ---------- избранное ----------
    public void addFavorite(long userId, int placeId) {
        places.row(placeId);
        jdbc.update("MERGE INTO favorites (user_id,place_id) KEY(user_id,place_id) VALUES (?,?)", userId, placeId);
    }

    public void removeFavorite(long userId, int placeId) {
        jdbc.update("DELETE FROM favorites WHERE user_id=? AND place_id=?", userId, placeId);
    }

    // ---------- друзья ----------
    private String status(long from, long to) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT status FROM friends WHERE user_id=? AND friend_id=?", from, to);
        return r.isEmpty() ? null : Db.s(r.get(0).get("status"));
    }

    private void setStatus(long from, long to, String status) {
        jdbc.update("MERGE INTO friends (user_id,friend_id,status) KEY(user_id,friend_id) VALUES (?,?,?)", from, to, status);
    }

    public void friendRequest(long userId, String email) {
        List<Map<String, Object>> f = jdbc.queryForList("SELECT id FROM users WHERE LOWER(email)=LOWER(?)", email == null ? "" : email.trim());
        if (f.isEmpty()) throw new ApiException(404, "Пользователь с такой почтой не найден");
        long fid = Db.l(f.get(0).get("id"));
        if (fid == userId) throw new ApiException(400, "Нельзя добавить себя");
        if (status(fid, userId) != null) {      // он уже отправил нам заявку — сразу дружим
            setStatus(fid, userId, "accepted");
            setStatus(userId, fid, "accepted");
        } else if (status(userId, fid) == null) {
            setStatus(userId, fid, "pending");
        }
    }

    public void accept(long userId, long requesterId) {
        if (!"pending".equals(status(requesterId, userId))) throw new ApiException(404, "Заявка не найдена");
        setStatus(requesterId, userId, "accepted");
        setStatus(userId, requesterId, "accepted");
    }

    private List<Map<String, Object>> people(String sql, long userId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList(sql, userId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", Db.l(r.get("id")));
            m.put("name", r.get("name"));
            m.put("email", r.get("email"));
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> overview(long userId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("friends", people("SELECT u.id,u.name,u.email FROM friends f JOIN users u ON u.id=f.friend_id WHERE f.user_id=? AND f.status='accepted'", userId));
        m.put("incoming", people("SELECT u.id,u.name,u.email FROM friends f JOIN users u ON u.id=f.user_id WHERE f.friend_id=? AND f.status='pending'", userId));
        m.put("outgoing", people("SELECT u.id,u.name,u.email FROM friends f JOIN users u ON u.id=f.friend_id WHERE f.user_id=? AND f.status='pending'", userId));
        return m;
    }

    /** Где друзья отметились за последние 3 часа (только место, без точного адреса человека). */
    public List<Map<String, Object>> friendsCheckins(long userId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT u.id uid, u.name, p.id pid, p.name pname, p.lat, p.lng, c.created_at FROM checkins c "
                        + "JOIN users u ON u.id=c.user_id JOIN places p ON p.id=c.place_id "
                        + "WHERE c.user_id IN (SELECT friend_id FROM friends WHERE user_id=? AND status='accepted') "
                        + "AND c.created_at>=? ORDER BY c.id DESC", userId, LocalDateTime.now().minusHours(3));
        Set<Long> seen = new HashSet<>();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            long uid = Db.l(r.get("uid"));
            if (!seen.add(uid)) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("user_id", uid);
            m.put("name", r.get("name"));
            m.put("place_id", Db.i(r.get("pid")));
            m.put("place", r.get("pname"));
            m.put("lat", Db.d(r.get("lat")));
            m.put("lng", Db.d(r.get("lng")));
            m.put("since", Db.ts(r.get("created_at")).toString().replace('T', ' '));
            out.add(m);
        }
        return out;
    }
}
