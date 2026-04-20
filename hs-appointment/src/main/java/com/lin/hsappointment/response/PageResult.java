package com.lin.hsappointment.response;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    private List<T> items;
    private Long total;
    private Long page;
    private Long pageSize;

    public static <T> PageResult<T> of(IPage<?> page, List<T> items) {
        return PageResult.<T>builder()
                .items(items)
                .total(page.getTotal())
                .page(page.getCurrent())
                .pageSize(page.getSize())
                .build();
    }

    public static <T> PageResult<T> empty(long page, long pageSize) {
        return PageResult.<T>builder()
                .items(Collections.emptyList())
                .total(0L)
                .page(page)
                .pageSize(pageSize)
                .build();
    }
}
