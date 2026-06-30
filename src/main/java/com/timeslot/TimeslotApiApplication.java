package com.timeslot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class TimeslotApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(TimeslotApiApplication.class, args);
    }
}
