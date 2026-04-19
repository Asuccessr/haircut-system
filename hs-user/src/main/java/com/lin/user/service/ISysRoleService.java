package com.lin.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.user.domain.po.SysRole;
import com.lin.user.enums.UserType;

/**
 * 角色服务类
 */
public interface ISysRoleService extends IService<SysRole> {

    Long getOrCreateRoleId(UserType userType);
}
