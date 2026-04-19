package com.lin.user.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lin.common.context.OssAccessContext;
import com.lin.user.domain.po.Merchant;
import com.lin.user.domain.po.SysRole;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.po.SysUserRole;
import com.lin.user.enums.UserType;
import com.lin.user.service.IMerchantService;
import com.lin.user.service.ISysRoleService;
import com.lin.user.service.ISysUserRoleService;
import com.lin.user.utils.UserHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class UserOssAccessContext implements OssAccessContext {

    private final IMerchantService merchantService;
    private final ISysUserRoleService userRoleService;
    private final ISysRoleService roleService;

    @Override
    public Long currentUserId() {
        SysUser currentUser = UserHolder.getUser();
        return currentUser == null ? null : currentUser.getId();
    }

    @Override
    public Long currentMerchantId() {
        Long userId = currentUserId();
        if (userId == null) {
            return null;
        }
        Merchant merchant = merchantService.lambdaQuery()
                .eq(Merchant::getUserId, userId)
                .one();
        return merchant == null ? null : merchant.getId();
    }

    @Override
    public boolean currentUserIsAdmin() {
        Long userId = currentUserId();
        if (userId == null) {
            return false;
        }

        List<SysUserRole> userRoles = userRoleService.list(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (CollectionUtils.isEmpty(userRoles)) {
            return false;
        }

        List<Long> roleIds = userRoles.stream().map(SysUserRole::getRoleId).collect(Collectors.toList());
        return roleService.listByIds(roleIds).stream()
                .anyMatch(role -> role != null
                        && StringUtils.hasText(role.getRoleCode())
                        && UserType.ADMIN.getCode().equals(role.getRoleCode()));
    }
}
