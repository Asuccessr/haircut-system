package com.lin.user.domain.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@ApiModel(value = "UserRegistDTO", description = "用户注册请求")
public class UserRegistDTO {

    @ApiModelProperty(value = "用户名")
    @Size(max = 32, message = "用户名长度不能超过32位")
    private String username;

    @ApiModelProperty(value = "手机号")
    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @ApiModelProperty(value = "邮箱")
    @Email(message = "邮箱格式不正确")
    @Size(max = 64, message = "邮箱长度不能超过64位")
    private String email;

    @ApiModelProperty(value = "密码")
    @NotBlank(message = "密码不能为空")
    private String passwordHash;

    @ApiModelProperty(value = "昵称")
    @Size(max = 32, message = "昵称长度不能超过32位")
    private String nickname;

    @ApiModelProperty(value = "头像")
    @Size(max = 255, message = "头像地址长度不能超过255位")
    private String avatar;

    @ApiModelProperty(value = "性别 0未知 1男 2女")
    private Integer gender;
}
