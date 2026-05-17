package com.lin.hstrade;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@MapperScan("com.lin.hstrade.mapper")
@EnableFeignClients
@SpringBootApplication
public class HsTradeApplication {

    public static void main(String[] args) {
        SpringApplication.run(HsTradeApplication.class, args);
    }

}
