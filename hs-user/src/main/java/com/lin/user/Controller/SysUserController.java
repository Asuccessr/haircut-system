package com.lin.user.Controller;

import com.lin.user.domain.dto.UserLoginDTO;
import com.lin.user.domain.dto.UserRegistDTO;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.response.ApiResponse;
import com.lin.user.domain.response.LoginResponse;
import com.lin.user.service.ISysUserService;
import com.lin.user.utils.UserHolder;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 系统账号表 前端控制器
 * </p>
 *
 * @author 雾
 * @since 2026-04-13
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
@Api(tags = "用户模块")
public class SysUserController {
    private final ISysUserService userLoginService;

    // 注册入口：创建基础用户账号
    @PostMapping("/register")
    @ApiOperation("用户注册")
    public ApiResponse<Void> register(@RequestBody UserRegistDTO authLoginLog) {
        userLoginService.registerUser(authLoginLog);
        return ApiResponse.success("注册成功", null);
    }

    // 登录入口：返回 token 和 userId，供后续商家分流接口使用
    @PostMapping("/login")
    @ApiOperation("用户登录")
    public ApiResponse<LoginResponse> login(@RequestBody UserLoginDTO user) {
        LoginResponse loginResponse = userLoginService.loginUser(user);
        return ApiResponse.success("登录成功", loginResponse);
    }

    @GetMapping("/info")
    @ApiOperation("获取用户信息")
    public ApiResponse<SysUser> info() {
        Long id = UserHolder.getUser().getId();
        SysUser user = userLoginService.getById(id);
        return ApiResponse.success("获取用户信息成功", user);
    }
}
