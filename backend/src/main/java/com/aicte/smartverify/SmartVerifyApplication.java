package com.aicte.smartverify;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })
public class SmartVerifyApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartVerifyApplication.class, args);
        System.out.println("SwagBoom");
    }
}