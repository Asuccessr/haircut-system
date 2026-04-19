package com.lin.user;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.lin.user", "com.lin.common"})
@MapperScan("com.lin.user.mapper")
public class HsUserApplication {

    public static void main(String[] args) {
        SpringApplication.run(HsUserApplication.class, args);
    }

}
