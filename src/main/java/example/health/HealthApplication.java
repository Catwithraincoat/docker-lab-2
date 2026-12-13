package example.health;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class HealthApplication {
    public static void main(String[] args) {
        SpringApplication.run(HealthApplication.class, args);
    }
}

@RestController
class HealthController {
    private final String application;
    private final JdbcClient jdbc;

    HealthController(Environment env, JdbcClient jdbc) {
        application = env.getProperty("spring.application.name", "spring-health");
        this.jdbc = jdbc;
    }

    @GetMapping("/health")
    ResponseEntity<Health> health() {
        try {
            jdbc.sql("SELECT 1").query(Integer.class).single();
            return ResponseEntity.ok(new Health("UP", application));
        } catch (DataAccessException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new Health("DOWN", application));
        }
    }

    @GetMapping({"/", "/counter"})
    Counter counter() {
        return new Counter(jdbc.sql("SELECT value FROM counter WHERE id = 1")
                .query(Long.class).single());
    }

    @PostMapping("/counter")
    Counter increment() {
        return new Counter(jdbc.sql("UPDATE counter SET value = value + 1 WHERE id = 1 RETURNING value")
                .query(Long.class).single());
    }

    record Health(String status, String application) {}
    record Counter(long count) {}
}
