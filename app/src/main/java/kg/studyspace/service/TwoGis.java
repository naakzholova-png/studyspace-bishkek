package kg.studyspace.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

/** Запросы к 2ГИС: адрес → координаты, название места → координаты. */
@Component
public class TwoGis {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String BASE = "https://catalog.api.2gis.com/3.0/items";
    // прямоугольник вокруг Бишкека, чтобы не находить улицы в других городах
    private static final String BISHKEK_BOX = "&point1=74.45,42.95&point2=74.75,42.78";

    // всё, что вне Бишкека, считаем ошибкой поиска
    private static final double MIN_LAT = 42.75, MAX_LAT = 42.97, MIN_LNG = 74.42, MAX_LNG = 74.78;
    private final String key;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();

    public TwoGis(@Value("${twogis.key:}") String key) {
        this.key = key == null ? "" : key.trim();
    }

    public boolean hasKey() {
        return !key.isEmpty();
    }

    public String key() {
        return key;
    }

    /** Поиск по адресу («просп. Чуй, 92»). До 5 результатов {label, lat, lng}. */
    public List<Map<String, Object>> geocode(String address) throws Exception {
        String url = BASE + "/geocode?q=" + enc("Бишкек, " + address) + "&fields=items.point" + BISHKEK_BOX + "&key=" + enc(key);
        return parse(get(url));
    }

    /** Поиск организации по названию («Giraffe Coffee Медерова»). */
    public List<Map<String, Object>> searchPlace(String text) throws Exception {
        String url = BASE + "?q=" + enc(text) + "&location=74.6046,42.8765&radius=20000&fields=items.point,items.full_address_name"
                + "&key=" + enc(key);
        return parse(get(url));
    }

    /**
     * Адрес для поиска: убираем уточнения в скобках — «ул. Раззакова, 19 (БЦ «Россия», 17 эт.)» → «ул. Раззакова, 19».
     * Пустая строка, если в адресе нет номера дома («юг города»): тогда ищем место по названию.
     */
    public static String cleanAddress(String address) {
        if (address == null) return "";
        String a = address.replaceAll("\\(.*?\\)", "").replaceAll("\\s+", " ").trim();
        if (a.endsWith(",")) a = a.substring(0, a.length() - 1).trim();
        return a.matches(".*\\d.*") ? a : "";
    }

    private String get(String url) throws Exception {
        HttpResponse<String> resp = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return resp.body();
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    /** Ответ 2ГИС: result.items[] → {label, lat, lng}. */
    public static List<Map<String, Object>> parse(String json) throws Exception {
        List<Map<String, Object>> out = new ArrayList<>();
        JsonNode items = JSON.readTree(json).path("result").path("items");
        for (JsonNode it : items) {
            JsonNode pt = it.path("point");
            if (!pt.has("lat") || !pt.has("lon")) continue;
            double lat = pt.path("lat").asDouble(), lng = pt.path("lon").asDouble();
            if (lat < MIN_LAT || lat > MAX_LAT || lng < MIN_LNG || lng > MAX_LNG) continue;
            String name = it.path("name").asText(""), addr = it.path("address_name").asText("");
            String label = it.path("full_name").asText("");
            if (label.isEmpty()) label = !name.isEmpty() && !addr.isEmpty() && !name.equals(addr) ? name + " — " + addr : (!name.isEmpty() ? name : (addr.isEmpty() ? "Точка" : addr));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("label", label);
            m.put("lat", lat);
            m.put("lng", lng);
            out.add(m);
            if (out.size() == 5) break;
        }
        return out;
    }
}
