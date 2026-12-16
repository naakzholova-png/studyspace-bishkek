package kg.studyspace.logic;

/** Расстояния по карте и декодирование plus-кодов (для парков из таблицы). */
public final class Geo {
    private static final String ALPHABET = "23456789CFGHJMPQRVWX";
    public static final double[] BISHKEK = {42.8746, 74.5698};

    private Geo() { }

    /** Расстояние в км по формуле гаверсинуса. */
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1), dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        return 6371 * 2 * Math.asin(Math.sqrt(a));
    }

    public static String format(double km) {
        if (km < 1) return Math.round(km * 100) * 10 + " м";
        return String.format(java.util.Locale.ROOT, "%.1f км", km).replace('.', ',');
    }

    private static String encodePrefix(double lat, double lng, int length) {
        lat += 90;
        lng += 180;
        StringBuilder code = new StringBuilder();
        double res = 20.0;
        while (code.length() < length) {
            int dLat = (int) Math.floor(lat / res), dLng = (int) Math.floor(lng / res);
            code.append(ALPHABET.charAt(dLat)).append(ALPHABET.charAt(dLng));
            lat -= dLat * res;
            lng -= dLng * res;
            res /= 20;
        }
        return code.substring(0, length);
    }

    private static double[] decodeFull(String code) {
        code = code.replace("+", "").toUpperCase();
        double lat = -90, lng = -180, pv = 20, last = 20;
        String pairs = code.substring(0, Math.min(10, code.length()));
        for (int i = 0; i + 1 < pairs.length(); i += 2) {
            lat += ALPHABET.indexOf(pairs.charAt(i)) * pv;
            lng += ALPHABET.indexOf(pairs.charAt(i + 1)) * pv;
            last = pv;
            pv /= 20;
        }
        double latSize = last, lngSize = last;
        for (int i = 10; i < code.length(); i++) {
            latSize /= 5;
            lngSize /= 4;
            int idx = ALPHABET.indexOf(code.charAt(i));
            lat += (idx / 4) * latSize;
            lng += (idx % 4) * lngSize;
        }
        return new double[]{lat + latSize / 2, lng + lngSize / 2};
    }

    /** Короткий plus-код вида «RHJP+RQM» → {lat, lng} относительно Бишкека. */
    public static double[] decodeShortPlusCode(String code) {
        code = code.trim().toUpperCase();
        int padding = 8 - code.indexOf('+');
        if (padding <= 0) return decodeFull(code);
        double resolution = Math.pow(20, 2 - padding / 2.0), half = resolution / 2;
        double[] p = decodeFull(encodePrefix(BISHKEK[0], BISHKEK[1], padding) + code);
        if (BISHKEK[0] + half < p[0]) p[0] -= resolution; else if (BISHKEK[0] - half > p[0]) p[0] += resolution;
        if (BISHKEK[1] + half < p[1]) p[1] -= resolution; else if (BISHKEK[1] - half > p[1]) p[1] += resolution;
        p[0] = Math.round(p[0] * 1e6) / 1e6;
        p[1] = Math.round(p[1] * 1e6) / 1e6;
        return p;
    }
}
