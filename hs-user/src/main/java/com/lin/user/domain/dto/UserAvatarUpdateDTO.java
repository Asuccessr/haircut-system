package com.lin.user.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserAvatarUpdateDTO {

    @NotBlank(message = "头像地址不能为空")
    @Size(max = 255, message = "头像地址长度不能超过255位")
    private String avatarUrl;
}
