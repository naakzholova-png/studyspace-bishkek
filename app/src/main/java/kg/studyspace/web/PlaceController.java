package kg.studyspace.web;

import kg.studyspace.service.Db;
import kg.studyspace.service.PlaceService;
import kg.studyspace.service.SocialService;
import kg.studyspace.service.UserService;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Места, отзывы, «Я здесь», избранное. */
@RestController
@RequestMapping("/api")
public class PlaceController {
    private static final String AUTH = "Authorization";
    private final PlaceService places;
    private final SocialService social;
    private final UserService users;
    private final CurrentUser current;

    public PlaceController(PlaceService places, SocialService social, UserService users, CurrentUser current) {
        this.places = places;
        this.social = social;
        this.users = users;
        this.current = current;
    }

    @GetMapping("/places")
    public List<Map<String, Object>> list(@RequestHeader(value = AUTH, required = false) String auth,
                                          @RequestParam(name = "q", required = false) String q,
                                          @RequestParam(name = "type", required = false) String type,
                                          @RequestParam(name = "free", defaultValue = "false") boolean free,
                                          @RequestParam(name = "wifi", defaultValue = "false") boolean wifi,
                                          @RequestParam(name = "sockets", defaultValue = "false") boolean sockets,
                                          @RequestParam(name = "quiet", defaultValue = "false") boolean quiet,
                                          @RequestParam(name = "open_now", defaultValue = "false") boolean openNow,
                                          @RequestParam(name = "bookable", defaultValue = "false") boolean bookable,
                                          @RequestParam(name = "favorites", defaultValue = "false") boolean favorites,
                                          @RequestParam(name = "near", required = false) String near,
                                          @RequestParam(name = "lat", required = false) Double lat,
                                          @RequestParam(name = "lng", required = false) Double lng) {
        Long userId = current.optional(auth);
        double[] origin = null;
        if ("home".equals(near) || "study".equals(near)) {
            if (userId == null) throw new ApiException(401, "Войдите, чтобы искать рядом с домом или учёбой");
            origin = users.point(userId, near);
        } else if (lat != null && lng != null) {
            origin = new double[]{lat, lng};
        }
        if (favorites && userId == null) throw new ApiException(401, "Войдите, чтобы видеть избранное");
        return places.list(new PlaceService.Filters(q, type, free, wifi, sockets, quiet, openNow, bookable, favorites), origin, userId);
    }

    @GetMapping("/places/{id}")
    public Map<String, Object> detail(@RequestHeader(value = AUTH, required = false) String auth, @PathVariable("id") int id,
                                      @RequestParam(name = "lat", required = false) Double lat, @RequestParam(name = "lng", required = false) Double lng) {
        double[] origin = lat != null && lng != null ? new double[]{lat, lng} : null;
        return places.detail(id, origin, current.optional(auth));
    }

    @GetMapping("/places/{id}/forecast")
    public Map<String, Object> forecast(@PathVariable("id") int id, @RequestParam(name = "weekday", required = false) Integer weekday) {
        if (weekday != null && (weekday < 0 || weekday > 6)) throw new ApiException(400, "День недели 0–6");
        return places.forecast(places.row(id), weekday);
    }

    @GetMapping("/places/{id}/reviews")
    public List<Map<String, Object>> reviews(@PathVariable("id") int id) {
        places.row(id);
        return social.reviews(id);
    }

    @PostMapping("/places/{id}/reviews")
    public List<Map<String, Object>> addReview(@RequestHeader(value = AUTH, required = false) String auth,
                                               @PathVariable("id") int id, @RequestBody Map<String, Object> b) {
        long uid = current.require(auth);
        List<String> tags = new ArrayList<>();
        if (b.get("tags") instanceof List<?> l) for (Object o : l) if (o != null) tags.add(o.toString());
        Integer rating = Db.i(b.get("rating"));
        if (rating == null) throw new ApiException(400, "Поставьте оценку");
        social.addReview(uid, id, rating, Db.s(b.get("text")), tags, Db.s(b.get("photo")));
        return social.reviews(id);
    }

    @DeleteMapping("/reviews/{rid}")
    public Map<String, Object> deleteReview(@RequestHeader(value = AUTH, required = false) String auth, @PathVariable("rid") long rid) {
        social.deleteReview(current.require(auth), rid);
        return Map.of("ok", true);
    }

    @GetMapping("/reviews/{rid}/photo")
    public org.springframework.http.ResponseEntity<byte[]> reviewPhoto(@PathVariable("rid") long rid) {
        Object[] ph = social.reviewPhoto(rid);
        if (ph == null) throw new ApiException(404, "Фото не найдено");
        return org.springframework.http.ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.parseMediaType((String) ph[0]))
                .cacheControl(org.springframework.http.CacheControl.maxAge(java.time.Duration.ofDays(7)))
                .body((byte[]) ph[1]);
    }

    @PostMapping("/checkins")
    public Map<String, Object> checkin(@RequestHeader(value = AUTH, required = false) String auth, @RequestBody Map<String, Object> b) {
        long uid = current.require(auth);
        Integer placeId = Db.i(b.get("place_id"));
        if (placeId == null) throw new ApiException(400, "Не указано место");
        social.checkin(uid, placeId, Db.s(b.get("level")), Db.s(b.get("noise")));
        return Map.of("ok", true);
    }

    @PostMapping("/favorites/{id}")
    public Map<String, Object> fav(@RequestHeader(value = AUTH, required = false) String auth, @PathVariable("id") int id) {
        social.addFavorite(current.require(auth), id);
        return Map.of("ok", true);
    }

    @DeleteMapping("/favorites/{id}")
    public Map<String, Object> unfav(@RequestHeader(value = AUTH, required = false) String auth, @PathVariable("id") int id) {
        social.removeFavorite(current.require(auth), id);
        return Map.of("ok", true);
    }
}
