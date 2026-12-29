package com.onotes;

import com.onotes.config.DatabaseUrlNormalizer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class OnotesApplication {

    public static void main(String[] args) {
        DatabaseUrlNormalizer.applyIfPresent();
        SpringApplication.run(OnotesApplication.class, args);
    }
}
