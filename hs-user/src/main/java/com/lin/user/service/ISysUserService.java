package com.lin.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.user.domain.dto.UserLoginDTO;
import com.lin.user.domain.dto.UserRegistDTO;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.response.LoginResponse;

/**
 * <p>
 * 系统账号表 服务类
 * </p>
 *
 * @author 雾
 * @since 2026-04-13
 */
public interface ISysUserService extends IService<SysUser> {

    void registerUser(UserRegistDTO authLoginLog);

    LoginResponse loginUser(UserLoginDTO user);
}
