package com.lin.hscatalog.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 服务下架入参
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceUnpublishDTO {

    @NotNull(message = "服务ID不能为空")
    private Long serviceId;
}