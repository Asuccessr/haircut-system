package com.lin.user.service.impl;

import com.lin.user.domain.po.AuthRefreshToken;
import com.lin.user.mapper.AuthRefreshTokenMapper;
import com.lin.user.service.IAuthRefreshTokenService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 刷新令牌表 服务实现类
 * </p>
 *
 * @author 霖
 * @since 2026-04-13
 */
@Service
public class AuthRefreshTokenServiceImpl extends ServiceImpl<AuthRefreshTokenMapper, AuthRefreshToken> implements IAuthRefreshTokenService {

}
