package kg.studyspace.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import kg.studyspace.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Вход через Google. Браузер получает от Google подписанный токен (credential),
 * сервер проверяет его у самого Google (tokeninfo) и сверяет, что токен выдан именно нашему приложению.
 */
@Component
public class GoogleAuth {
    public record GoogleUser(String email, String name) { }

    private static final ObjectMapper JSON = new ObjectMapper();
    private final String clientId;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();

    public GoogleAuth(@Value("${google.client-id:}") String clientId) {
        this.clientId = clientId == null ? "" : clientId.trim();
    }

    public String clientId() {
        return clientId;
    }

    public GoogleUser verify(String credential) {
        if (clientId.isEmpty()) throw new ApiException(503, "Вход через Google не настроен (переменная GOOGLE_CLIENT_ID)");
        if (credential == null || credential.isBlank()) throw new ApiException(400, "Нет данных от Google");
        JsonNode t;
        try {
            String url = "https://oauth2.googleapis.com/tokeninfo?id_token=" + URLEncoder.encode(credential, StandardCharsets.UTF_8);
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() != 200) throw new ApiException(401, "Google не подтвердил вход, попробуйте ещё раз");
            t = JSON.readTree(r.body());
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(502, "Google не отвечает, попробуйте позже");
        }
        // токен должен быть выдан нашему приложению, не просрочен и с подтверждённой почтой
        if (!clientId.equals(t.path("aud").asText())) throw new ApiException(401, "Токен Google выдан другому приложению");
        String iss = t.path("iss").asText();
        if (!iss.equals("accounts.google.com") && !iss.equals("https://accounts.google.com")) throw new ApiException(401, "Неверный токен Google");
        if (t.path("exp").asLong(0) < System.currentTimeMillis() / 1000) throw new ApiException(401, "Вход через Google устарел, попробуйте ещё раз");
        if (!"true".equals(t.path("email_verified").asText())) throw new ApiException(401, "Почта Google не подтверждена");
        String email = t.path("email").asText("");
        if (email.isEmpty()) throw new ApiException(401, "Google не передал почту");
        String name = t.path("given_name").asText(t.path("name").asText(email.substring(0, email.indexOf('@'))));
        return new GoogleUser(email.toLowerCase(), name);
    }
}
