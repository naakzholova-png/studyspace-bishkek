package kg.studyspace.web;

import kg.studyspace.service.Db;
import kg.studyspace.service.GoogleAuth;
import kg.studyspace.service.UserService;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/** /api/auth/register, /api/auth/login, /api/me */
@RestController
@RequestMapping("/api")
public class AuthController {
    private final UserService users;
    private final CurrentUser current;
    private final GoogleAuth google;

    public AuthController(UserService users, CurrentUser current, GoogleAuth google) {
        this.users = users;
        this.current = current;
        this.google = google;
    }

    private Map<String, Object> session(long id) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("token", current.token(id));
        m.put("user", users.get(id));
        return m;
    }

    @PostMapping("/auth/register")
    public Map<String, Object> register(@RequestBody Map<String, Object> b) {
        return session(users.register(Db.s(b.get("name")), Db.s(b.get("email")), Db.s(b.get("password"))));
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, Object> b) {
        return session(users.login(Db.s(b.get("email")), Db.s(b.get("password"))));
    }

    /** Вход / регистрация через Google: {credential} от кнопки Google → {token, user} */
    @PostMapping("/auth/google")
    public Map<String, Object> google(@RequestBody Map<String, Object> b) {
        GoogleAuth.GoogleUser g = google.verify(Db.s(b.get("credential")));
        return session(users.loginOrCreateGoogle(g.email(), g.name()));
    }

    @GetMapping("/me")
    public Map<String, Object> me(@RequestHeader(value = "Authorization", required = false) String auth) {
        return users.get(current.require(auth));
    }

    @PutMapping("/me")
    public Map<String, Object> updateMe(@RequestHeader(value = "Authorization", required = false) String auth,
                                        @RequestBody Map<String, Object> b) {
        return users.update(current.require(auth), b);
    }
}
