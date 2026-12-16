package kg.studyspace.web;

import kg.studyspace.service.BookingService;
import kg.studyspace.service.Db;
import kg.studyspace.service.SocialService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Друзья и бронирования. */
@RestController
@RequestMapping("/api")
public class SocialController {
    private static final String AUTH = "Authorization";
    private final SocialService social;
    private final BookingService bookings;
    private final CurrentUser current;

    public SocialController(SocialService social, BookingService bookings, CurrentUser current) {
        this.social = social;
        this.bookings = bookings;
        this.current = current;
    }

    // ---------- друзья ----------
    @GetMapping("/friends")
    public Map<String, Object> friends(@RequestHeader(value = AUTH, required = false) String auth) {
        return social.overview(current.require(auth));
    }

    @PostMapping("/friends/request")
    public Map<String, Object> request(@RequestHeader(value = AUTH, required = false) String auth, @RequestBody Map<String, Object> b) {
        long uid = current.require(auth);
        social.friendRequest(uid, Db.s(b.get("email")));
        return social.overview(uid);
    }

    @PostMapping("/friends/{requesterId}/accept")
    public Map<String, Object> accept(@RequestHeader(value = AUTH, required = false) String auth, @PathVariable("requesterId") long requesterId) {
        long uid = current.require(auth);
        social.accept(uid, requesterId);
        return social.overview(uid);
    }

    @GetMapping("/friends/checkins")
    public List<Map<String, Object>> friendsCheckins(@RequestHeader(value = AUTH, required = false) String auth) {
        return social.friendsCheckins(current.require(auth));
    }

    // ---------- бронь ----------
    @PostMapping("/bookings")
    public Map<String, Object> book(@RequestHeader(value = AUTH, required = false) String auth, @RequestBody Map<String, Object> b) {
        long uid = current.require(auth);
        Integer placeId = Db.i(b.get("place_id")), hours = Db.i(b.get("hours")), people = Db.i(b.get("people"));
        if (placeId == null || hours == null || people == null) throw new ApiException(400, "Заполните все поля брони");
        return bookings.create(uid, placeId, Db.s(b.get("date")), Db.s(b.get("time_from")), hours, people);
    }

    @GetMapping("/bookings")
    public List<Map<String, Object>> mine(@RequestHeader(value = AUTH, required = false) String auth) {
        return bookings.mine(current.require(auth));
    }

    @PostMapping("/bookings/{id}/pay")
    public Map<String, Object> pay(@RequestHeader(value = AUTH, required = false) String auth, @PathVariable("id") long id) {
        return bookings.pay(current.require(auth), id);
    }

    @PostMapping("/bookings/{id}/cancel")
    public Map<String, Object> cancel(@RequestHeader(value = AUTH, required = false) String auth, @PathVariable("id") long id) {
        return bookings.cancel(current.require(auth), id);
    }
}
