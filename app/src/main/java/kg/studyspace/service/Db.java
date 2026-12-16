package kg.studyspace.service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Map;

/** Небольшие помощники для чтения значений из строк базы (Map из JdbcTemplate). */
public final class Db {
    private Db() { }

    public static Integer i(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.intValue();
        String s = o.toString().trim();
        return s.isEmpty() ? null : Integer.valueOf(s);
    }

    public static Long l(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.longValue();
        String s = o.toString().trim();
        return s.isEmpty() ? null : Long.valueOf(s);
    }

    public static Double d(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.doubleValue();
        String s = o.toString().trim();
        return s.isEmpty() ? null : Double.valueOf(s);
    }

    public static String s(Object o) {
        return o == null ? null : o.toString();
    }

    public static boolean isOne(Object o) {
        Integer v = i(o);
        return v != null && v == 1;
    }

    public static LocalDateTime ts(Object o) {
        if (o == null) return null;
        if (o instanceof LocalDateTime t) return t;
        if (o instanceof Timestamp t) return t.toLocalDateTime();
        return LocalDateTime.parse(o.toString().replace(' ', 'T'));
    }

    /** Значение из тела запроса (JSON) */
    public static Object body(Map<String, Object> b, String key) {
        return b == null ? null : b.get(key);
    }
}
