package com.lin.ai.client.dto;

import lombok.Data;

import java.util.List;

@Data
public class PageResult<T> {

    private List<T> items;
    private Long total;
    private Long page;
    private Long pageSize;
}
