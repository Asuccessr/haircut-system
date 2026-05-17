package com.lin.user.Controller;

import com.lin.user.domain.response.ApiResponse;
import com.lin.user.domain.vo.UserSimpleVO;
import com.lin.user.service.ISysUserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
@Api(tags = "用户内部接口")
public class InternalUserController {

    private final ISysUserService userService;

    @GetMapping("/{userId}/simple")
    @ApiOperation("评价模块查询用户展示快照")
    public ApiResponse<UserSimpleVO> getUserSimple(@PathVariable Long userId) {
        // 仅供服务间展示昵称头像使用，不返回账号敏感信息。
        return ApiResponse.success("获取成功", userService.getUserSimple(userId));
    }
}
