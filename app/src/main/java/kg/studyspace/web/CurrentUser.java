package kg.studyspace.web;

import kg.studyspace.logic.Security;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Достаёт id пользователя из заголовка «Authorization: Bearer токен».
 * Токен привязан к «эпохе» базы: если база создана заново (на Render она стирается при деплое и перезапуске),
 * старые токены перестают работать и сайт просит войти снова — вместо «ошибки сервера».
 */
@Component
public class CurrentUser {
    private final String secret;
    private final JdbcTemplate jdbc;
    private volatile String epoch;

    public CurrentUser(@Value("${studyspace.secret}") String secret, JdbcTemplate jdbc) {
        this.secret = secret;
        this.jdbc = jdbc;
    }

    private String key() {
        if (epoch == null) {
            synchronized (this) {
                if (epoch == null) {
                    jdbc.execute("CREATE TABLE IF NOT EXISTS app_meta (k VARCHAR(40) PRIMARY KEY, v VARCHAR(100))");
                    List<String> r = jdbc.queryForList("SELECT v FROM app_meta WHERE k='epoch'", String.class);
                    if (r.isEmpty()) {
                        String e = UUID.randomUUID().toString();
                        jdbc.update("INSERT INTO app_meta (k,v) VALUES ('epoch',?)", e);
                        epoch = e;
                    } else {
                        epoch = r.get(0);
                    }
                }
            }
        }
        return secret + ":" + epoch;
    }

    public String token(long userId) {
        return Security.makeToken(userId, key());
    }

    /** id или null, если человек не вошёл (или его аккаунта уже нет в базе). */
    public Long optional(String authHeader) {
        if (authHeader == null || !authHeader.toLowerCase().startsWith("bearer ")) return null;
        Long id = Security.readToken(authHeader.substring(7).trim(), key());
        if (id == null) return null;
        if (jdbc.queryForList("SELECT 1 FROM users WHERE id=?", id).isEmpty()) return null;
        return id;
    }

    /** id или ошибка 401. */
    public long require(String authHeader) {
        Long id = optional(authHeader);
        if (id == null) throw new ApiException(401, "Нужно войти в аккаунт");
        return id;
    }
}
