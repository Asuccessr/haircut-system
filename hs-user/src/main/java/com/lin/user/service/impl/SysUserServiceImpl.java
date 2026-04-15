package com.lin.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.user.constants.userConstants;
import com.lin.user.domain.dto.UserLoginDTO;
import com.lin.user.domain.dto.UserRegistDTO;
import com.lin.user.domain.po.SysRole;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.po.SysUserRole;
import com.lin.user.domain.response.LoginResponse;
import com.lin.user.enums.UserType;
import com.lin.user.exception.AuthErrorCode;
import com.lin.user.exception.RegisterErrorCode;
import com.lin.user.mapper.SysUserMapper;
import com.lin.user.service.ISysRoleService;
import com.lin.user.service.ISysUserRoleService;
import com.lin.user.service.ISysUserService;
import com.lin.user.utils.PasswordEncoderUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * <p>
 * 系统账号表 服务实现类
 * </p>
 *
 * @author 雾
 * @since 2026-04-13
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements ISysUserService {
    private final ISysRoleService sysRoleService;
    private final ISysUserRoleService sysUserRoleService;
    private final StringRedisTemplate redisTemplate;

    // 注册入口：写入用户账号并绑定默认角色
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void registerUser(UserRegistDTO user) {
        doRegister(user);
    }

    // 登录主流程：校验参数、验证账号密码、写入 Redis 会话并返回用户标识
    @Override
    public LoginResponse loginUser(UserLoginDTO user) {
        return doLogin(user);
    }

    // 统一处理多种登录标识，避免分支逻辑遗漏
    private LoginResponse doLogin(UserLoginDTO user) {
        String username = normalize(user.getUsername());
        String email = normalize(user.getEmail());
        String phone = normalize(user.getPhone());
        String password = normalize(user.getPasswordHash());

        // 登录标识必须且只能传一个，同时密码不能为空
        validateLoginRequest(username, email, phone, password);

        // 整个登录过程只查一次用户，再统一做密码和状态校验
        SysUser sysUser = findLoginUser(username, email, phone);
        if (sysUser == null || !PasswordEncoderUtil.matches(password, sysUser.getPasswordHash())) {
            throw AuthErrorCode.LOGIN_FAILED.toException();
        }
        if (Integer.valueOf(0).equals(sysUser.getStatus())) {
            throw AuthErrorCode.ACCOUNT_DISABLED.toException();
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        String key = userConstants.USER_LOGIN_TOKEN + token;

        // Redis 只保存当前鉴权需要的最小字段，避免泄露敏感信息
        redisTemplate.opsForHash().putAll(key, buildSessionMap(sysUser));
        redisTemplate.expire(key, Duration.ofSeconds(userConstants.USER_LOGIN_TOKEN_EXPIRE));

        log.info("用户登录成功，userId={}", sysUser.getId());
        return new LoginResponse(token, sysUser.getId());
    }

    // 注册流程：校验唯一性后创建用户并绑定默认角色
    private void doRegister(UserRegistDTO user) {
        String phone = normalize(user.getPhone());
        String email = normalize(user.getEmail());
        boolean hasPhone = StringUtils.hasText(phone);
        boolean hasEmail = StringUtils.hasText(email);

        if (!hasPhone && !hasEmail) {
            throw RegisterErrorCode.REGISTER_IDENTIFIER_REQUIRED.toException();
        }
        if (hasPhone && hasEmail) {
            throw RegisterErrorCode.REGISTER_IDENTIFIER_CONFLICT.toException();
        }
        if (hasPhone && lambdaQuery().eq(SysUser::getPhone, phone).count() > 0) {
            throw RegisterErrorCode.USER_PHONE_EXISTS.toException();
        }
        if (hasEmail && lambdaQuery().eq(SysUser::getEmail, email).count() > 0) {
            throw RegisterErrorCode.USER_EMAIL_EXISTS.toException();
        }

        SysUser sysUser = new SysUser();
        sysUser.setUsername(user.getUsername());
        sysUser.setPhone(phone);
        sysUser.setEmail(email);
        // 密码入库前先加密，避免明文存储
        sysUser.setPasswordHash(PasswordEncoderUtil.encode(user.getPasswordHash()));
        sysUser.setNickname(user.getNickname());
        sysUser.setAvatar(user.getAvatar());
        sysUser.setGender(user.getGender());
        sysUser.setStatus(1);
        sysUser.setCreatedAt(LocalDateTime.now());
        save(sysUser);

        SysRole role = sysRoleService.lambdaQuery()
                .eq(SysRole::getRoleCode, UserType.USER.getCode())
                .one();

        if (role == null) {
            role = new SysRole();
            role.setRoleCode(UserType.USER.getCode());
            role.setRoleName(UserType.USER.getDescription());
            role.setStatus(1);
            role.setCreatedAt(LocalDateTime.now());
            sysRoleService.save(role);
        }

        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(sysUser.getId());
        userRole.setRoleId(role.getId());
        userRole.setCreatedAt(LocalDateTime.now());
        sysUserRoleService.save(userRole);
    }

    // 登录标识必须且只能传一个，同时密码不能为空
    private void validateLoginRequest(String username, String email, String phone, String password) {
        int identifierCount = countNonBlank(username, email, phone);
        if (identifierCount == 0) {
            throw AuthErrorCode.LOGIN_IDENTIFIER_REQUIRED.toException();
        }
        if (identifierCount > 1) {
            throw AuthErrorCode.LOGIN_IDENTIFIER_CONFLICT.toException();
        }
        if (!StringUtils.hasText(password)) {
            throw AuthErrorCode.PASSWORD_REQUIRED.toException();
        }
    }

    // 按实际传入的标识查询用户，整个登录过程只查一次库
    private SysUser findLoginUser(String username, String email, String phone) {
        if (StringUtils.hasText(username)) {
            return lambdaQuery().eq(SysUser::getUsername, username).one();
        }
        if (StringUtils.hasText(email)) {
            return lambdaQuery().eq(SysUser::getEmail, email).one();
        }
        return lambdaQuery().eq(SysUser::getPhone, phone).one();
    }

    // Redis 只保存当前鉴权需要的最小字段
    private Map<String, String> buildSessionMap(SysUser sysUser) {
        Map<String, String> sessionMap = new HashMap<>();
        sessionMap.put("id", String.valueOf(sysUser.getId()));
        sessionMap.put("username", defaultString(sysUser.getUsername()));
        sessionMap.put("nickname", defaultString(sysUser.getNickname()));
        sessionMap.put("status", String.valueOf(sysUser.getStatus()));
        return sessionMap;
    }

    private int countNonBlank(String... values) {
        int count = 0;
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                count++;
            }
        }
        return count;
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
