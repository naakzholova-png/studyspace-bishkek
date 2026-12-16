package kg.studyspace.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** Превращает ошибки в JSON вида {"detail": "текст"} — так их понимает фронтенд. */
@RestControllerAdvice
public class ErrorHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> api(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("detail", e.getMessage()));
    }

    @ExceptionHandler({NumberFormatException.class, ClassCastException.class, NullPointerException.class})
    public ResponseEntity<Map<String, Object>> badInput(RuntimeException e) {
        return ResponseEntity.status(400).body(Map.of("detail", "Проверьте заполнение полей"));
    }
}
