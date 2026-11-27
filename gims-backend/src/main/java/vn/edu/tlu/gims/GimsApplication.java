package vn.edu.tlu.gims;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GimsApplication {
    public static void main(String[] args) {
        SpringApplication.run(GimsApplication.class, args);
    }
}
