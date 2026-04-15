package com.lin.user.Controller;

import com.lin.user.domain.dto.MerchantRegistDTO;
import com.lin.user.domain.po.Merchant;
import com.lin.user.domain.response.ApiResponse;
import com.lin.user.service.IMerchantService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 商家扩展信息表 前端控制器
 * </p>
 *
 * @author 雾
 * @since 2026-04-13
 */
@RestController
@RequestMapping("/merchant")
@RequiredArgsConstructor
@Api(tags = "商家接口")
public class MerchantController {
    private final IMerchantService merchantService;

    // 入驻接口：始终绑定当前登录用户，不允许前端指定 userId
    @PostMapping("/add")
    @ApiOperation("商家注册")
    public ApiResponse<Void> addMerchant(@ModelAttribute MerchantRegistDTO merchantDTO) {
        merchantService.addMerchant(merchantDTO);
        return ApiResponse.success("商家入驻成功", null);
    }

    // 分流接口：查询当前登录用户名下是否已经有商户
    @GetMapping("/info")
    @ApiOperation("商家信息查询")
    public ApiResponse<Merchant> merchantInfo(@RequestParam(required = false) Long userId) {
        Merchant merchant = merchantService.merchantInfo();
        return ApiResponse.success("查询商家信息成功", merchant);
    }
}
