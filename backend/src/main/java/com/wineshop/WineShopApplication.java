package com.wineshop;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class WineShopApplication {

    public static void main(String[] args) {
        // "Today" and invoice dates follow the shop clock, even on a UTC server
        TimeZone.setDefault(TimeZone.getTimeZone(System.getenv().getOrDefault("APP_TIMEZONE", "Asia/Kolkata")));
        SpringApplication.run(WineShopApplication.class, args);
    }
}
