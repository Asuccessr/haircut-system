package com.lin.user.Controller;

import com.lin.user.domain.dto.UserLoginDTO;
import com.lin.user.domain.dto.UserRegistDTO;
import com.lin.user.domain.response.ApiResponse;
import com.lin.user.domain.response.LoginResponse;
import com.lin.user.service.ISysUserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员认证入口
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@Api(tags = "管理员认证")
public class AdminAuthController {

    private final ISysUserService userService;

    /**
     * 管理员注册只绑定 ADMIN 角色。
     */
    @PostMapping("/register")
    @ApiOperation("管理员注册")
    public ApiResponse<Void> register(@Valid @RequestBody UserRegistDTO request) {
        userService.registerAdmin(request);
        return ApiResponse.success("管理员注册成功", null);
    }

    /**
     * 管理员登录会额外校验当前账号是否具备 ADMIN 角色。
     */
    @PostMapping("/login")
    @ApiOperation("管理员登录")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody UserLoginDTO request) {
        return ApiResponse.success("管理员登录成功", userService.loginAdmin(request));
    }
}
