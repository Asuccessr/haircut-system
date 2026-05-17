package com.lin.hsreview;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
@MapperScan("com.lin.hsreview.mapper")
public class HsReviewApplication {

    public static void main(String[] args) {
        SpringApplication.run(HsReviewApplication.class, args);
    }

}
