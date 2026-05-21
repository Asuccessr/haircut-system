package com.lin.ai;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@MapperScan("com.lin.ai.mapper")
@EnableFeignClients
@SpringBootApplication
public class HsAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(HsAiApplication.class, args);
    }

}
