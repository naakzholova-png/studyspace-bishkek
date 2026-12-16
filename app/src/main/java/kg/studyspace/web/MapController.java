package kg.studyspace.web;

import kg.studyspace.service.GoogleAuth;
import kg.studyspace.service.TwoGis;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.*;

/** Главная страница, настройки карты и поиск адреса через 2ГИС. */
@RestController
public class MapController {
    private final TwoGis twoGis;
    private final GoogleAuth google;

    public MapController(TwoGis twoGis, GoogleAuth google) {
        this.twoGis = twoGis;
        this.google = google;
    }

    /** http://localhost:8080/ → сайт (resources/static/index.html) */
    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> index() throws Exception {
        String html = new String(new ClassPathResource("static/index.html").getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(html);
    }

    @GetMapping("/api/config")
    public Map<String, Object> config() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("twogis_key", twoGis.key());
        m.put("city_center", List.of(42.8765, 74.6046));
        m.put("google_client_id", google.clientId()); // это не секрет: Client ID и так виден в браузере
        return m;
    }

    /** Поиск адреса: «Ала-Тоо университет» → до 5 точек. */
    @GetMapping("/api/geocode")
    public List<Map<String, Object>> geocode(@RequestParam("q") String q) {
        if (!twoGis.hasKey()) throw new ApiException(503, "Ключ 2ГИС не настроен (переменная TWOGIS_KEY)");
        if (q == null || q.isBlank()) return List.of();
        try {
            // «ул. Токтогула, 100» — сначала адреса; «Ала-Тоо», «Asia Mall» — сначала организации
            String text = q.trim();
            boolean looksLikeAddress = text.matches(".*\\d.*");
            List<Map<String, Object>> first = looksLikeAddress ? twoGis.geocode(text) : twoGis.searchPlace(text);
            List<Map<String, Object>> second = looksLikeAddress ? twoGis.searchPlace(text) : twoGis.geocode(text);
            List<Map<String, Object>> out = new ArrayList<>(first);
            for (Map<String, Object> m : second) {
                boolean dup = out.stream().anyMatch(o -> Math.abs((Double) o.get("lat") - (Double) m.get("lat")) < 0.0005
                        && Math.abs((Double) o.get("lng") - (Double) m.get("lng")) < 0.0005);
                if (!dup) out.add(m);
            }
            return out.size() > 6 ? out.subList(0, 6) : out;
        } catch (Exception e) {
            throw new ApiException(502, "2ГИС не отвечает, попробуйте позже");
        }
    }
}
