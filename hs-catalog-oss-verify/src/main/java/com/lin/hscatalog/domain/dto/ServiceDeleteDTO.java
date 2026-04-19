package com.lin.hscatalog.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商家删除服务入参
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceDeleteDTO {

    @NotNull(message = "服务ID不能为空")
    private Long serviceId;
}
