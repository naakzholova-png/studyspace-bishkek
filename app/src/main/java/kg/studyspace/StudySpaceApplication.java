package kg.studyspace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Точка входа. В IntelliJ: зелёная стрелка ▶ рядом с main → Run. Сайт: http://localhost:8080 */
@SpringBootApplication
public class StudySpaceApplication {
    public static void main(String[] args) {
        // сервер Render живёт по UTC — считаем время по Бишкеку («Открыто сейчас», прогноз)
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Bishkek"));
        SpringApplication.run(StudySpaceApplication.class, args);
    }
}
