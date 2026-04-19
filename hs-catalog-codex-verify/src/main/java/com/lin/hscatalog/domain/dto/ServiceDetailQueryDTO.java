package com.lin.hscatalog.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 服务详情查询入参
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceDetailQueryDTO {

    @NotNull(message = "服务ID不能为空")
    private Long serviceId;
}