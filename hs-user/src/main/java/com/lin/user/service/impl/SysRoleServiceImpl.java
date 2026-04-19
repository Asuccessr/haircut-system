package com.lin.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.user.domain.po.SysRole;
import com.lin.user.enums.UserType;
import com.lin.user.exception.BizException;
import com.lin.user.mapper.SysRoleMapper;
import com.lin.user.service.ISysRoleService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 角色服务实现
 */
@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements ISysRoleService {

    @Override
    public Long getOrCreateRoleId(UserType userType) {
        SysRole role = lambdaQuery().eq(SysRole::getRoleCode, userType.getCode()).one();
        if (role != null) {
            return role.getId();
        }

        try {
            SysRole newRole = new SysRole();
            newRole.setRoleCode(userType.getCode());
            newRole.setRoleName(userType.getDescription());
            newRole.setStatus(1);
            newRole.setSort(resolveSort(userType));
            newRole.setCreatedAt(LocalDateTime.now());
            newRole.setUpdatedAt(LocalDateTime.now());
            boolean saved = save(newRole);
            if (!saved || newRole.getId() == null) {
                throw roleInitException(userType);
            }
            return newRole.getId();
        } catch (DuplicateKeyException e) {
            SysRole existingRole = lambdaQuery().eq(SysRole::getRoleCode, userType.getCode()).one();
            if (existingRole == null) {
                throw roleInitException(userType);
            }
            return existingRole.getId();
        }
    }

    private int resolveSort(UserType userType) {
        return switch (userType) {
            case USER -> 1;
            case MERCHANT -> 2;
            case ADMIN -> 99;
        };
    }

    private BizException roleInitException(UserType userType) {
        return new BizException(HttpStatus.INTERNAL_SERVER_ERROR, 50021, userType.getDescription() + "角色初始化失败");
    }
}
