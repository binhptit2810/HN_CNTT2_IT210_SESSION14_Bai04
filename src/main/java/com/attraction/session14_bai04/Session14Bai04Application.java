package com.attraction.session14_bai04;

import com.attraction.session14_bai04.config.CartProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(CartProperties.class)
public class Session14Bai04Application {

    public static void main(String[] args) {
        SpringApplication.run(Session14Bai04Application.class, args);
    }

}
