package com.lin.user.Controller;

import com.lin.user.domain.dto.UserAvatarUpdateDTO;
import com.lin.user.domain.dto.UserLoginDTO;
import com.lin.user.domain.dto.UserRegistDTO;
import com.lin.user.domain.response.ApiResponse;
import com.lin.user.domain.response.LoginResponse;
import com.lin.user.domain.vo.CurrentUserVO;
import com.lin.user.service.ISysUserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户模块控制器
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
@Api(tags = "用户模块")
public class SysUserController {

    private final ISysUserService userService;

    /**
     * 注册入口：创建基础用户账号。
     */
    @PostMapping("/register")
    @ApiOperation("用户注册")
    public ApiResponse<Void> register(@Valid @RequestBody UserRegistDTO request) {
        userService.registerUser(request);
        return ApiResponse.success("注册成功", null);
    }

    /**
     * 登录成功后返回 token 和 userId，供前端保存登录态。
     */
    @PostMapping("/login")
    @ApiOperation("用户登录")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody UserLoginDTO request) {
        LoginResponse loginResponse = userService.loginUser(request);
        return ApiResponse.success("登录成功", loginResponse);
    }

    /**
     * 返回当前用户的安全信息视图，不直接暴露持久化实体。
     */
    @GetMapping("/info")
    @ApiOperation("获取用户信息")
    public ApiResponse<CurrentUserVO> info() {
        return ApiResponse.success("获取用户信息成功", userService.getCurrentUserInfo());
    }

    @PutMapping("/avatar")
    @ApiOperation("更新用户头像")
    public ApiResponse<Void> updateAvatar(@Valid @RequestBody UserAvatarUpdateDTO request) {
        // 头像先通过 OSS 上传，再把可信访问地址保存到用户资料。
        userService.updateAvatar(request.getAvatarUrl());
        return ApiResponse.success("头像更新成功", null);
    }

    @GetMapping("/MerchantId")
    @ApiOperation("获取商户id")
    public Long getMerchant() {
        return userService.getMerchantId();
    }
}
