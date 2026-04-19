
package com.lin.hscatalog.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 服务审核入参
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceAuditDTO {

    @NotNull(message = "服务ID不能为空")
    private Long serviceId;

    /**
     * 审核状态：APPROVED / REJECTED
     */
    @NotBlank(message = "审核状态不能为空")
    @Pattern(regexp = "APPROVED|REJECTED", message = "审核状态只能是 APPROVED 或 REJECTED")
    private String auditStatus;

    @Size(max = 255, message = "审核备注长度不能超过255")
    private String remark;
}