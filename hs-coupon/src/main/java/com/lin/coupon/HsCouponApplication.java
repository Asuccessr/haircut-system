package com.lin.coupon;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@MapperScan("com.lin.coupon.mapper")
@EnableFeignClients
@SpringBootApplication
public class HsCouponApplication {

	public static void main(String[] args) {
		SpringApplication.run(HsCouponApplication.class, args);
	}

}
