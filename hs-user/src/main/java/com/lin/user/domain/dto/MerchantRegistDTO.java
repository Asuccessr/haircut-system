package com.lin.user.domain.dto;

import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class MerchantRegistDTO {

    @ApiModelProperty(value = "店铺名称")
    @NotBlank(message = "店铺名称不能为空")
    @Size(max = 64, message = "店铺名称长度不能超过64位")
    private String shopName;

    @ApiModelProperty(value = "店铺Logo")
    @Size(max = 255, message = "店铺Logo长度不能超过255位")
    private String shopLogo;

    @ApiModelProperty(value = "联系人")
    @NotBlank(message = "联系人不能为空")
    @Size(max = 32, message = "联系人长度不能超过32位")
    private String contactName;

    @ApiModelProperty(value = "联系电话")
    @NotBlank(message = "联系电话不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "联系电话格式不正确")
    private String contactPhone;

    @ApiModelProperty(value = "店铺地址")
    @NotBlank(message = "店铺地址不能为空")
    @Size(max = 255, message = "店铺地址长度不能超过255位")
    private String shopAddress;

    @ApiModelProperty(value = "营业时间")
    @NotBlank(message = "营业时间不能为空")
    @Size(max = 64, message = "营业时间长度不能超过64位")
    private String businessHours;

    @ApiModelProperty(value = "店铺简介")
    @Size(max = 500, message = "店铺简介长度不能超过500位")
    private String description;
}
