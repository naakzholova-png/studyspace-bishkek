package kg.studyspace.logic;

import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** Хэш паролей (PBKDF2) и токены входа (подпись HMAC) — только стандартная Java, без библиотек. */
public final class Security {
    private static final SecureRandom RND = new SecureRandom();
    private static final long TTL_SECONDS = 60L * 60 * 24 * 14; // 14 дней

    private Security() { }

    public static String hashPassword(String password) {
        byte[] salt = new byte[16];
        RND.nextBytes(salt);
        String s = HexFormat.of().formatHex(salt);
        return s + "$" + pbkdf2(password, s);
    }

    public static boolean checkPassword(String password, String stored) {
        int i = stored == null ? -1 : stored.indexOf('$');
        if (i < 0) return false;
        String expected = stored.substring(i + 1);
        String actual = pbkdf2(password, stored.substring(0, i));
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }

    private static String pbkdf2(String password, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt.getBytes(StandardCharsets.UTF_8), 120_000, 256);
            byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return HexFormat.of().formatHex(h);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String b64(byte[] b) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static String sign(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return b64(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Токен вида «userId.истекает.подпись». */
    public static String makeToken(long userId, String secret) {
        long exp = System.currentTimeMillis() / 1000 + TTL_SECONDS;
        String payload = b64((userId + ":" + exp).getBytes(StandardCharsets.UTF_8));
        return payload + "." + sign(payload, secret);
    }

    /** userId или null, если токен неверный или устарел. */
    public static Long readToken(String token, String secret) {
        if (token == null) return null;
        int dot = token.indexOf('.');
        if (dot < 0) return null;
        String payload = token.substring(0, dot), sig = token.substring(dot + 1);
        if (!MessageDigest.isEqual(sign(payload, secret).getBytes(StandardCharsets.UTF_8), sig.getBytes(StandardCharsets.UTF_8))) return null;
        try {
            String[] p = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8).split(":");
            if (Long.parseLong(p[1]) < System.currentTimeMillis() / 1000) return null;
            return Long.parseLong(p[0]);
        } catch (Exception e) {
            return null;
        }
    }
}
