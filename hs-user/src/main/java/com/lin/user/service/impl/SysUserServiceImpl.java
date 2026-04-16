package com.lin.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.user.constants.userConstants;
import com.lin.user.domain.dto.UserLoginDTO;
import com.lin.user.domain.dto.UserRegistDTO;
import com.lin.user.domain.po.AuthLoginLog;
import com.lin.user.domain.po.SysRole;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.po.SysUserRole;
import com.lin.user.domain.response.LoginResponse;
import com.lin.user.enums.UserType;
import com.lin.user.exception.AuthErrorCode;
import com.lin.user.exception.RegisterErrorCode;
import com.lin.user.mapper.SysUserMapper;
import com.lin.user.service.IAuthLoginLogService;
import com.lin.user.service.ISysRoleService;
import com.lin.user.service.ISysUserRoleService;
import com.lin.user.service.ISysUserService;
import com.lin.user.utils.PasswordEncoderUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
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
    private static final String LOGIN_TYPE_PASSWORD = "PASSWORD";

    private final ISysRoleService sysRoleService;
    private final ISysUserRoleService sysUserRoleService;
    private final StringRedisTemplate redisTemplate;
    private final IAuthLoginLogService authLoginLogService;

    // 注册入口：创建用户后绑定默认 USER 角色
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void registerUser(UserRegistDTO user) {
        doRegister(user);
    }

    // 登录入口：验证身份、写入登录日志并生成 token
    @Override
    public LoginResponse loginUser(UserLoginDTO user) {
        return doLogin(user);
    }

    // 统一处理用户名、手机号、邮箱三种登录方式
    private LoginResponse doLogin(UserLoginDTO user) {
        String username = normalize(user.getUsername());
        String email = normalize(user.getEmail());
        String phone = normalize(user.getPhone());
        String password = normalize(user.getPasswordHash());
        //判断那种登录方式
        String loginAccount = resolveLoginAccount(username, email, phone);

        validateLoginRequest(username, email, phone, password);

        SysUser sysUser = findLoginUser(username, email, phone);
        if (sysUser == null || !PasswordEncoderUtil.matches(password, sysUser.getPasswordHash())) {
            throw AuthErrorCode.LOGIN_FAILED.toException();
        }
        if (Integer.valueOf(0).equals(sysUser.getStatus())) {
            throw AuthErrorCode.ACCOUNT_DISABLED.toException();
        }

        // 登录日志只记录登录方式，不再把用户名误当作角色名查询
        recordPasswordLogin(sysUser, loginAccount);

        String token = UUID.randomUUID().toString().replace("-", "");
        String key = userConstants.USER_LOGIN_TOKEN + token;

        // Redis 只保存当前鉴权需要的最小字段，避免敏感信息进入缓存
        redisTemplate.opsForHash().putAll(key, buildSessionMap(sysUser));
        redisTemplate.expire(key, Duration.ofSeconds(userConstants.USER_LOGIN_TOKEN_EXPIRE));

        log.info("用户登录成功，userId={}", sysUser.getId());
        return new LoginResponse(token, sysUser.getId());
    }

    // 注册流程：先创建用户，再绑定默认 USER 角色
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
        sysUser.setPasswordHash(PasswordEncoderUtil.encode(user.getPasswordHash()));
        sysUser.setNickname(user.getNickname());
        sysUser.setAvatar(user.getAvatar());
        sysUser.setGender(user.getGender());
        sysUser.setStatus(1);
        sysUser.setCreatedAt(LocalDateTime.now());

        boolean userSaved = save(sysUser);
        if (!userSaved || sysUser.getId() == null) {
            throw RegisterErrorCode.USER_CREATE_FAILED.toException();
        }

        // sys_role 只保存角色定义，普通用户共享默认 USER 角色
        Long roleId = getOrCreateDefaultUserRoleId();
        if (roleId == null) {
            throw RegisterErrorCode.DEFAULT_ROLE_INIT_FAILED.toException();
        }

        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(sysUser.getId());
        userRole.setRoleId(roleId);
        userRole.setCreatedAt(LocalDateTime.now());

        try {
            boolean userRoleSaved = sysUserRoleService.save(userRole);
            if (!userRoleSaved) {
                throw RegisterErrorCode.USER_ROLE_BIND_FAILED.toException();
            }
        } catch (DuplicateKeyException e) {
            log.warn("用户角色绑定冲突，userId={}, roleId={}", sysUser.getId(), roleId, e);
            throw RegisterErrorCode.USER_ROLE_BIND_FAILED.toException();
        }

        log.info("用户注册成功，userId={}, roleId={}", sysUser.getId(), roleId);
    }

    // 获取或初始化默认 USER 角色，不为每个用户重复创建角色主数据
    private Long getOrCreateDefaultUserRoleId() {
        String defaultRoleCode = UserType.USER.getCode();

        SysRole role = sysRoleService.lambdaQuery()
                .eq(SysRole::getRoleCode, defaultRoleCode)
                .one();

        if (role != null) {
            return role.getId();
        }

        try {
            role = new SysRole();
            role.setRoleCode(defaultRoleCode);
            role.setRoleName(UserType.USER.getDescription());
            role.setStatus(1);
            role.setSort(1);
            role.setCreatedAt(LocalDateTime.now());

            boolean roleSaved = sysRoleService.save(role);
            if (!roleSaved || role.getId() == null) {
                throw RegisterErrorCode.DEFAULT_ROLE_INIT_FAILED.toException();
            }
            return role.getId();
        } catch (DuplicateKeyException e) {
            log.warn("默认 USER 角色已存在，改为重新查询");
            role = sysRoleService.lambdaQuery()
                    .eq(SysRole::getRoleCode, defaultRoleCode)
                    .one();
            if (role == null) {
                throw RegisterErrorCode.DEFAULT_ROLE_INIT_FAILED.toException();
            }
            return role.getId();
        }
    }

    // 登录日志和角色主表解耦，只记录登录账号和登录方式
    private void recordPasswordLogin(SysUser sysUser, String loginAccount) {
        AuthLoginLog authLoginLog = new AuthLoginLog();
        authLoginLog.setUserId(sysUser.getId());
        authLoginLog.setLoginAccount(StringUtils.hasText(loginAccount) ? loginAccount : sysUser.getUsername());
        authLoginLog.setLoginType(LOGIN_TYPE_PASSWORD);
        authLoginLog.setSuccessFlag(1);
        authLoginLog.setCreatedAt(LocalDateTime.now());
        authLoginLogService.save(authLoginLog);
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

    // 兼容用户名、手机号、邮箱三种登录方式的账号记录
    private String resolveLoginAccount(String username, String email, String phone) {
        if (StringUtils.hasText(username)) {
            return username;
        }
        if (StringUtils.hasText(email)) {
            return email;
        }
        return phone;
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