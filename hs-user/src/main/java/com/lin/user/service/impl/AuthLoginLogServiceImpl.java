package com.lin.user.service.impl;

import com.lin.user.domain.po.AuthLoginLog;
import com.lin.user.mapper.AuthLoginLogMapper;
import com.lin.user.service.IAuthLoginLogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 登录日志表 服务实现类
 * </p>
 *
 * @author 霖
 * @since 2026-04-13
 */
@Service
public class AuthLoginLogServiceImpl extends ServiceImpl<AuthLoginLogMapper, AuthLoginLog> implements IAuthLoginLogService {


}
