package ru.netology.parser;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DataParserApplication {
    public static void main(String[] args) {
        SpringApplication.run(DataParserApplication.class, args);
    }
}

