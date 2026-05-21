package com.lin.ai.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServiceSearchToolInput {

    private Integer pageNum = 1;
    private Integer pageSize = 5;
    private String keyword;
    private Long categoryId;
    private Long merchantId;
    private Integer supportHomeService;
    private String sort;
}
