package com.lin.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.user.domain.dto.MerchantRegistDTO;
import com.lin.user.domain.po.Merchant;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.po.SysUserRole;
import com.lin.user.exception.AuthErrorCode;
import com.lin.user.exception.MerchantErrorCode;
import com.lin.user.mapper.MerchantMapper;
import com.lin.user.service.IMerchantService;
import com.lin.user.service.ISysUserRoleService;
import com.lin.user.utils.BeanUtils;
import com.lin.user.utils.UserHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * <p>
 * 商家扩展信息表 服务实现类
 * </p>
 *
 * @author 雾
 * @since 2026-04-13
 */
@Service
@RequiredArgsConstructor
public class MerchantServiceImpl extends ServiceImpl<MerchantMapper, Merchant> implements IMerchantService {
    private final ISysUserRoleService sysUserRoleService;

    @Override
    public void addMerchant(MerchantRegistDTO merchantDTO) {
        Long userId = requireCurrentUserId();

        // 入驻前先检查当前账号是否已经注册过商户，避免重复提交
        Merchant existingMerchant = lambdaQuery().eq(Merchant::getUserId, userId).one();
        if (existingMerchant != null) {
            throw MerchantErrorCode.MERCHANT_ALREADY_EXISTS.toException();
        }

        // 将表单数据转换成商户实体，并绑定当前登录用户
        Merchant merchant = BeanUtils.copyBean(merchantDTO, Merchant.class);
        merchant.setUserId(userId);
        merchant.setMerchantStatus(1);
        merchant.setCreatedAt(LocalDateTime.now());
        merchant.setUpdatedAt(LocalDateTime.now());
        save(merchant);

        //将系统账户绑定的的普通用户改为商户
        sysUserRoleService.lambdaUpdate()
                .eq(SysUserRole::getUserId, userId)
                .set(SysUserRole::getRoleId, 2)
                .update();

    }

    @Override
    public Merchant merchantInfo() {
        Long userId = requireCurrentUserId();

        // 只按当前登录用户查询商户，忽略前端传入的 userId
        Merchant merchant = lambdaQuery().eq(Merchant::getUserId, userId).one();
        if (merchant == null) {
            throw MerchantErrorCode.MERCHANT_NOT_FOUND.toException();
        }
        return merchant;
    }

    //商家接口统一从登录态获取当前用户，避免越权查询
    private Long requireCurrentUserId() {
        SysUser currentUser = UserHolder.getUser();
        if (currentUser == null || currentUser.getId() == null) {
            throw AuthErrorCode.TOKEN_INVALID.toException();
        }
        return currentUser.getId();
    }
}
