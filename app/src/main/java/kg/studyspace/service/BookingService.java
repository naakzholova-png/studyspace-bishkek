package kg.studyspace.service;

import kg.studyspace.logic.Hours;
import kg.studyspace.web.ApiException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Бронь мест в коворкингах и ДЕМО-оплата (деньги не списываются). */
@Service
public class BookingService {
    private static final double PREPAY_SHARE = 0.3; // предоплата 30%
    private final JdbcTemplate jdbc;
    private final PlaceService places;

    public BookingService(JdbcTemplate jdbc, PlaceService places) {
        this.jdbc = jdbc;
        this.places = places;
    }

    public Map<String, Object> create(long userId, int placeId, String date, String timeFrom, int hours, int people) {
        Map<String, Object> p = places.row(placeId);
        if (!Db.isOne(p.get("bookable"))) throw new ApiException(400, "В этом месте нельзя забронировать онлайн");
        if (hours < 1 || hours > 12 || people < 1 || people > 30) throw new ApiException(400, "Проверьте количество часов и людей");
        LocalDateTime start;
        try {
            start = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(timeFrom));
        } catch (DateTimeParseException e) {
            throw new ApiException(400, "Неверная дата или время");
        }
        if (start.isBefore(LocalDateTime.now().minusMinutes(5))) throw new ApiException(400, "Нельзя бронировать в прошлом");

        List<int[]>[] h = Hours.parse(Db.s(p.get("hours_text")));
        if (h != null) {
            for (int k = 0; k < hours; k++) {
                if (!Boolean.TRUE.equals(Hours.isOpen(h, start.plusHours(k).plusMinutes(1)))) {
                    throw new ApiException(400, "Место закрыто в выбранное время");
                }
            }
        }
        Integer capacity = Db.i(p.get("capacity"));
        if (capacity != null) {
            List<Map<String, Object>> others = jdbc.queryForList("SELECT time_from, hours, people FROM bookings WHERE place_id=? "
                    + "AND booking_date=? AND status IN ('awaiting_payment','paid')", placeId, date);
            for (int k = 0; k < hours; k++) {
                LocalDateTime slot = start.plusHours(k);
                int busy = 0;
                for (Map<String, Object> o : others) {
                    LocalDateTime os = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(Db.s(o.get("time_from"))));
                    if (!slot.isBefore(os) && slot.isBefore(os.plusHours(Db.i(o.get("hours"))))) busy += Db.i(o.get("people"));
                }
                if (busy + people > capacity) {
                    throw new ApiException(409, String.format("На %02d:00 свободно только %d мест", slot.getHour(), Math.max(0, capacity - busy)));
                }
            }
        }
        int pricePerHour = Optional.ofNullable(Db.i(p.get("price_per_hour"))).orElse(0);
        int total = pricePerHour * hours * people;
        int prepay = (int) Math.round(total * PREPAY_SHARE);
        jdbc.update("INSERT INTO bookings (user_id,place_id,booking_date,time_from,hours,people,total_price,prepay,status) "
                + "VALUES (?,?,?,?,?,?,?,?,'awaiting_payment')", userId, placeId, date, timeFrom, hours, people, total, prepay);
        Long id = jdbc.queryForObject("SELECT MAX(id) FROM bookings WHERE user_id=?", Long.class, userId);
        return get(id);
    }

    public Map<String, Object> get(long bookingId) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT b.*, p.name pname, p.address FROM bookings b "
                + "JOIN places p ON p.id=b.place_id WHERE b.id=?", bookingId);
        if (r.isEmpty()) throw new ApiException(404, "Бронь не найдена");
        Map<String, Object> b = r.get(0);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", Db.l(b.get("id")));
        m.put("place_id", Db.i(b.get("place_id")));
        m.put("place", b.get("pname"));
        m.put("address", b.get("address"));
        m.put("date", b.get("booking_date"));
        m.put("time_from", b.get("time_from"));
        m.put("hours", Db.i(b.get("hours")));
        m.put("people", Db.i(b.get("people")));
        m.put("total_price", Db.i(b.get("total_price")));
        m.put("prepay", Db.i(b.get("prepay")));
        m.put("status", b.get("status"));
        m.put("user_id", Db.l(b.get("user_id")));
        return m;
    }

    private Map<String, Object> own(long userId, long bookingId) {
        Map<String, Object> b = get(bookingId);
        if (((Long) b.get("user_id")) != userId) throw new ApiException(403, "Это не ваша бронь");
        return b;
    }

    /** ИМИТАЦИЯ оплаты для демо. Настоящую оплату подключают через платёжный сервис. */
    public Map<String, Object> pay(long userId, long bookingId) {
        Map<String, Object> b = own(userId, bookingId);
        if (!"awaiting_payment".equals(b.get("status"))) throw new ApiException(400, "Бронь уже оплачена или отменена");
        jdbc.update("UPDATE bookings SET status='paid' WHERE id=?", bookingId);
        return get(bookingId);
    }

    public Map<String, Object> cancel(long userId, long bookingId) {
        own(userId, bookingId);
        jdbc.update("UPDATE bookings SET status='cancelled' WHERE id=?", bookingId);
        return get(bookingId);
    }

    public List<Map<String, Object>> mine(long userId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT id FROM bookings WHERE user_id=? ORDER BY booking_date DESC, time_from DESC", userId)) {
            out.add(get(Db.l(r.get("id"))));
        }
        return out;
    }
}
