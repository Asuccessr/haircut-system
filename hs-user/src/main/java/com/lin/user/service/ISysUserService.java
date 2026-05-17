package com.lin.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.user.domain.dto.UserLoginDTO;
import com.lin.user.domain.dto.UserRegistDTO;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.response.LoginResponse;
import com.lin.user.domain.vo.CurrentUserVO;
import com.lin.user.domain.vo.UserSimpleVO;

/**
 * 系统账号服务类
 */
public interface ISysUserService extends IService<SysUser> {

    void registerUser(UserRegistDTO authLoginLog);

    void registerAdmin(UserRegistDTO authLoginLog);

    LoginResponse loginUser(UserLoginDTO user);

    LoginResponse loginAdmin(UserLoginDTO user);

    CurrentUserVO getCurrentUserInfo();

    Long getMerchantId();

    void updateAvatar(String avatarUrl);

    UserSimpleVO getUserSimple(Long userId);
}
