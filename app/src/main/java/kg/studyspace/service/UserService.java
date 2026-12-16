package kg.studyspace.service;

import kg.studyspace.logic.Security;
import kg.studyspace.web.ApiException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/** Регистрация, вход и профиль (адрес дома и учёбы). */
@Service
public class UserService {
    private final JdbcTemplate jdbc;

    public UserService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long register(String name, String email, String password) {
        name = name == null ? "" : name.trim();
        email = email == null ? "" : email.trim().toLowerCase();
        if (name.isEmpty() || name.length() > 60) throw new ApiException(400, "Укажите имя");
        if (!email.contains("@") || email.length() > 120) throw new ApiException(400, "Неверная почта");
        if (password == null || password.length() < 6) throw new ApiException(400, "Пароль — минимум 6 символов");
        if (!jdbc.queryForList("SELECT 1 FROM users WHERE email=?", email).isEmpty()) {
            throw new ApiException(409, "Такая почта уже зарегистрирована");
        }
        jdbc.update("INSERT INTO users (name,email,password_hash,created_at) VALUES (?,?,?,?)",
                name, email, Security.hashPassword(password), LocalDateTime.now());
        return jdbc.queryForObject("SELECT id FROM users WHERE email=?", Long.class, email);
    }

    /** Вход через Google: есть аккаунт с этой почтой — входим, нет — создаём (пароль случайный, вход только через Google). */
    public long loginOrCreateGoogle(String email, String name) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT id FROM users WHERE email=?", email);
        if (!r.isEmpty()) return Db.l(r.get(0).get("id"));
        String n = name == null || name.isBlank() ? email.substring(0, email.indexOf('@')) : name.trim();
        if (n.length() > 60) n = n.substring(0, 60);
        jdbc.update("INSERT INTO users (name,email,password_hash,created_at) VALUES (?,?,?,?)",
                n, email, Security.hashPassword(UUID.randomUUID().toString()), LocalDateTime.now());
        return jdbc.queryForObject("SELECT id FROM users WHERE email=?", Long.class, email);
    }

    public long login(String email, String password) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT id, password_hash FROM users WHERE email=?",
                email == null ? "" : email.trim().toLowerCase());
        if (r.isEmpty() || password == null || !Security.checkPassword(password, Db.s(r.get(0).get("password_hash")))) {
            throw new ApiException(401, "Неверная почта или пароль");
        }
        return Db.l(r.get(0).get("id"));
    }

    public Map<String, Object> get(long id) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT * FROM users WHERE id=?", id);
        if (r.isEmpty()) throw new ApiException(401, "Нужно войти в аккаунт");
        Map<String, Object> u = r.get(0);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", Db.l(u.get("id")));
        m.put("name", u.get("name"));
        m.put("email", u.get("email"));
        for (String k : List.of("home", "study")) {
            m.put(k + "_lat", Db.d(u.get(k + "_lat")));
            m.put(k + "_lng", Db.d(u.get(k + "_lng")));
            m.put(k + "_label", u.get(k + "_label"));
        }
        return m;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> update(long id, Map<String, Object> body) {
        Object name = body.get("name");
        if (name instanceof String s && !s.isBlank()) {
            jdbc.update("UPDATE users SET name=? WHERE id=?", s.trim().substring(0, Math.min(60, s.trim().length())), id);
        }
        for (String k : List.of("home", "study")) {
            if (body.get(k) instanceof Map<?, ?> p) {
                Map<String, Object> pt = (Map<String, Object>) p;
                Double lat = Db.d(pt.get("lat")), lng = Db.d(pt.get("lng"));
                if (lat == null || lng == null) throw new ApiException(400, "Неверная точка");
                String label = Db.s(pt.get("label"));
                jdbc.update("UPDATE users SET " + k + "_lat=?, " + k + "_lng=?, " + k + "_label=? WHERE id=?",
                        lat, lng, label == null ? null : label.substring(0, Math.min(200, label.length())), id);
            }
        }
        return get(id);
    }

    /** Точка дома/учёбы для сортировки «ближе к дому». */
    public double[] point(long id, String kind) {
        Map<String, Object> u = get(id);
        Double lat = (Double) u.get(kind + "_lat"), lng = (Double) u.get(kind + "_lng");
        if (lat == null || lng == null) throw new ApiException(400, "Сначала укажите адрес в профиле");
        return new double[]{lat, lng};
    }
}
