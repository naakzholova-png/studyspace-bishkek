package kg.studyspace.service;

import kg.studyspace.logic.Geo;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * При каждом запуске загружает места из resources/data/places.csv в таблицу places
 * (новые добавляет, существующие обновляет). Править места — в этом CSV.
 */
@Component
public class PlaceLoader implements CommandLineRunner {
    private final JdbcTemplate jdbc;
    private final TwoGis twoGis;

    public PlaceLoader(JdbcTemplate jdbc, TwoGis twoGis) {
        this.jdbc = jdbc;
        this.twoGis = twoGis;
    }

    @Override
    public void run(String... args) throws Exception {
        List<Map<String, String>> rows = readCsv();
        List<Map<String, String>> needCoords = new ArrayList<>();
        int fromCsv = 0, fromPlus = 0;
        for (Map<String, String> r : rows) {
            Double lat = Db.d(r.get("lat")), lng = Db.d(r.get("lng"));
            String plus = r.getOrDefault("plus_code", "");
            if (lat != null && lng != null) fromCsv++;
            else if (!plus.isBlank()) {
                double[] p = Geo.decodeShortPlusCode(plus);
                lat = p[0];
                lng = p[1];
                fromPlus++;
            } else needCoords.add(r);
            jdbc.update("MERGE INTO places (id,name,type,address,hours_text,price_text,is_free,price_per_hour,wifi,sockets,"
                            + "quiet,food,bookable,capacity,lat,lng,photo_url,notes) KEY(id) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    Db.i(r.get("id")), r.get("name"), r.get("type"), r.get("address"), blank(r.get("hours_text")),
                    blank(r.get("price_text")), Db.i(r.get("is_free")), Db.i(r.get("price_per_hour")), Db.i(r.get("wifi")),
                    Db.i(r.get("sockets")), Db.i(r.get("quiet")), Db.i(r.get("food")),
                    Optional.ofNullable(Db.i(r.get("bookable"))).orElse(0), Db.i(r.get("capacity")), lat, lng,
                    blank(r.get("photo_url")), blank(r.get("notes")));
        }
        System.out.println("StudySpace: загружено мест — " + rows.size() + ". Откройте http://localhost:8080");
        fillCoordinates(needCoords, fromCsv, fromPlus);
    }

    /**
     * Места без lat/lng в CSV: ищем координаты по адресу через 2ГИС (один раз — потом берём из таблицы geo_cache).
     * Итог записывается в файл places-coords.csv в папке проекта — его можно перенести в places.csv.
     */
    private void fillCoordinates(List<Map<String, String>> need, int fromCsv, int fromPlus) {
        int cached = 0, found = 0, failures = 0;
        List<String> missing = new ArrayList<>();
        StringBuilder report = new StringBuilder("id,name,address,lat,lng,label_2gis\n");
        if (!need.isEmpty() && !twoGis.hasKey()) {
            System.out.println("StudySpace: у " + need.size() + " мест нет координат. Добавьте TWOGIS_KEY в настройки запуска —"
                    + " тогда координаты найдутся по адресу автоматически.");
        }
        for (Map<String, String> r : need) {
            // есть номер дома → ищем по адресу; нет («юг города», «уточнить») → ищем организацию по названию
            String address = TwoGis.cleanAddress(r.get("address"));
            boolean byName = address.isEmpty();
            String query = byName ? r.get("name") : address;
            Double lat = null, lng = null;
            String label = "";
            List<Map<String, Object>> c = jdbc.queryForList("SELECT lat, lng, label FROM geo_cache WHERE query=?", query);
            if (!c.isEmpty()) {
                lat = Db.d(c.get(0).get("lat"));
                lng = Db.d(c.get(0).get("lng"));
                label = Db.s(c.get(0).get("label"));
                cached++;
            } else if (twoGis.hasKey() && failures < 3) {
                try {
                    List<Map<String, Object>> res = byName ? twoGis.searchPlace(query) : twoGis.geocode(query);
                    if (res.isEmpty() && !byName) res = twoGis.searchPlace(r.get("name") + " " + address);
                    if (!res.isEmpty()) {
                        lat = (Double) res.get(0).get("lat");
                        lng = (Double) res.get(0).get("lng");
                        label = Db.s(res.get(0).get("label"));
                        jdbc.update("MERGE INTO geo_cache (query,lat,lng,label) KEY(query) VALUES (?,?,?,?)", query, lat, lng, label);
                        found++;
                    }
                    failures = 0;
                    Thread.sleep(150); // не засыпаем 2ГИС запросами
                } catch (Exception e) {
                    failures++;
                    System.out.println("StudySpace: 2ГИС не ответил для «" + query + "»: " + e.getMessage());
                }
            }
            if (lat == null) { missing.add(r.get("name") + " (" + query + ")"); continue; }
            jdbc.update("UPDATE places SET lat=?, lng=? WHERE id=?", lat, lng, Db.i(r.get("id")));
            report.append(r.get("id")).append(',').append(csv(r.get("name"))).append(',').append(csv(r.get("address")))
                    .append(',').append(lat).append(',').append(lng).append(',').append(csv(label)).append('\n');
        }
        System.out.println("StudySpace: координаты — из CSV: " + fromCsv + ", по plus-коду: " + fromPlus
                + ", найдено через 2ГИС: " + found + ", из сохранённых: " + cached + ", не найдено: " + missing.size());
        if (!missing.isEmpty()) System.out.println("StudySpace: без координат: " + String.join("; ", missing));
        if (found + cached > 0) {
            try {
                Files.writeString(Path.of("places-coords.csv"), report.toString(), StandardCharsets.UTF_8);
                System.out.println("StudySpace: найденные координаты сохранены в файл places-coords.csv (папка проекта)");
            } catch (Exception e) {
                System.out.println("StudySpace: не удалось записать places-coords.csv: " + e.getMessage());
            }
        }
    }

    private static String csv(String s) {
        if (s == null) return "";
        return s.contains(",") || s.contains("\"") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private List<Map<String, String>> readCsv() throws Exception {
        List<Map<String, String>> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                new ClassPathResource("data/places.csv").getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = br.readLine();
            if (headerLine == null) return out;
            if (headerLine.startsWith("﻿")) headerLine = headerLine.substring(1); // BOM из Excel
            List<String> header = parseLine(headerLine);
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                List<String> cells = parseLine(line);
                Map<String, String> row = new HashMap<>();
                for (int i = 0; i < header.size(); i++) row.put(header.get(i).trim(), i < cells.size() ? cells.get(i) : "");
                if (Db.i(row.get("id")) != null) out.add(row);
            }
        }
        return out;
    }

    /** Разбор строки CSV с учётом кавычек: "ул. Горького, 1/2" — одно поле. */
    static List<String> parseLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                else if (c == '"') quoted = false;
                else cur.append(c);
            } else if (c == '"') quoted = true;
            else if (c == ',') { cells.add(cur.toString()); cur.setLength(0); }
            else cur.append(c);
        }
        cells.add(cur.toString());
        return cells;
    }
}
