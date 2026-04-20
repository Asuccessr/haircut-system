package com.lin.hsappointment;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@MapperScan("com.lin.hsappointment.mapper")
@EnableFeignClients
@SpringBootApplication
public class HsAppointmentApplication {

	public static void main(String[] args) {
		SpringApplication.run(HsAppointmentApplication.class, args);
	}

}
