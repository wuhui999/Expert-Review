package com.expert;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.expert.mapper")
public class ExpertReviewApplication {

    public static void main(String[] args) {
        SpringApplication.run(ExpertReviewApplication.class, args);
    }
}
