package com.lin.hscatalog.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商家创建服务入参
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceCreateDTO {

    @NotNull(message = "分类ID不能为空")
    private Long categoryId;

    @NotBlank(message = "服务名称不能为空")
    @Size(max = 100, message = "服务名称长度不能超过100")
    private String serviceName;

    @Size(max = 255, message = "封面图地址长度不能超过255")
    private String coverUrl;

    @Size(max = 2000, message = "服务描述长度不能超过2000")
    private String description;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.00", inclusive = false, message = "价格必须大于0")
    private BigDecimal price;

    @NotNull(message = "服务时长不能为空")
    @Min(value = 1, message = "服务时长必须大于0")
    private Integer duration;

    /**
     * 是否支持上门，0否1是
     */
    @NotNull(message = "是否支持上门不能为空")
    private Integer supportHomeService;

    /**
     * 服务图片列表
     */
    private List<String> mediaUrls;

    /**
     * 服务标签列表
     */
    private List<String> tags;
}
