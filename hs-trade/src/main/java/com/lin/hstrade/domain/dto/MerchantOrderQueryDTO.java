package com.lin.hstrade.domain.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class MerchantOrderQueryDTO {

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    private String status;

    private String orderNo;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate appointmentDate;
}
