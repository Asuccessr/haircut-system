package com.lin.hscatalog;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication(scanBasePackages = {"com.lin.hscatalog", "com.lin.common"})
@MapperScan("com.lin.hscatalog.mapper")
@EnableFeignClients
public class HsCatalogApplication {

    public static void main(String[] args) {
        SpringApplication.run(HsCatalogApplication.class, args);
    }
}
