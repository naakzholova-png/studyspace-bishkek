package kg.studyspace.web;

import kg.studyspace.logic.Security;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Достаёт id пользователя из заголовка «Authorization: Bearer токен». */
@Component
public class CurrentUser {
    private final String secret;

    public CurrentUser(@Value("${studyspace.secret}") String secret) {
        this.secret = secret;
    }

    public String token(long userId) {
        return Security.makeToken(userId, secret);
    }

    /** id или null, если человек не вошёл. */
    public Long optional(String authHeader) {
        if (authHeader == null || !authHeader.toLowerCase().startsWith("bearer ")) return null;
        return Security.readToken(authHeader.substring(7).trim(), secret);
    }

    /** id или ошибка 401. */
    public long require(String authHeader) {
        Long id = optional(authHeader);
        if (id == null) throw new ApiException(401, "Нужно войти в аккаунт");
        return id;
    }
}
