package com.lin.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.common.service.OssService;
import com.lin.user.constants.userConstants;
import com.lin.user.domain.dto.UserLoginDTO;
import com.lin.user.domain.dto.UserRegistDTO;
import com.lin.user.domain.po.AuthLoginLog;
import com.lin.user.domain.po.Merchant;
import com.lin.user.domain.po.SysRole;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.po.SysUserRole;
import com.lin.user.domain.response.LoginResponse;
import com.lin.user.domain.vo.CurrentUserVO;
import com.lin.user.domain.vo.UserSimpleVO;
import com.lin.user.enums.UserType;
import com.lin.user.exception.AuthErrorCode;
import com.lin.user.exception.AuthException;
import com.lin.user.exception.BizException;
import com.lin.user.exception.RegisterErrorCode;
import com.lin.user.mapper.SysUserMapper;
import com.lin.user.service.IAuthLoginLogService;
import com.lin.user.service.IMerchantService;
import com.lin.user.service.ISysRoleService;
import com.lin.user.service.ISysUserRoleService;
import com.lin.user.service.ISysUserService;
import com.lin.user.utils.PasswordEncoderUtil;
import com.lin.user.utils.UserHolder;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 系统账号服务实现
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements ISysUserService {

    private static final String LOGIN_TYPE_PASSWORD = "PASSWORD";
    private static final Integer USER_STATUS_NORMAL = 1;
    private static final Integer USER_STATUS_DISABLED = 0;

    private final ISysRoleService sysRoleService;
    private final ISysUserRoleService sysUserRoleService;
    private final IMerchantService merchantService;
    private final StringRedisTemplate redisTemplate;
    private final IAuthLoginLogService authLoginLogService;
    private final OssService ossService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void registerUser(UserRegistDTO user) {
        doRegister(user, UserType.USER);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void registerAdmin(UserRegistDTO user) {
        // 管理员注册只绑定 ADMIN 角色。
        doRegister(user, UserType.ADMIN);
    }

    @Override
    public LoginResponse loginUser(UserLoginDTO user) {
        return doLogin(user, null);
    }

    @Override
    public LoginResponse loginAdmin(UserLoginDTO user) {
        // 管理员登录会在密码校验后继续校验 ADMIN 角色。
        return doLogin(user, UserType.ADMIN);
    }

    @Override
    public CurrentUserVO getCurrentUserInfo() {
        SysUser currentUser = UserHolder.getUser();
        if (currentUser == null || currentUser.getId() == null) {
            throw AuthErrorCode.TOKEN_INVALID.toException();
        }

        SysUser user = getById(currentUser.getId());
        if (user == null) {
            throw AuthErrorCode.TOKEN_INVALID.toException();
        }

        Merchant merchant = merchantService.lambdaQuery().eq(Merchant::getUserId, user.getId()).one();
        return CurrentUserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .phone(user.getPhone())
                .email(user.getEmail())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .gender(user.getGender())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .lastLoginIp(user.getLastLoginIp())
                .roleCodes(listRoleCodes(user.getId()))
                .merchant(merchant != null)
                .merchantId(merchant == null ? null : merchant.getId())
                .merchantReviewStatus(merchant == null ? null : merchant.getReviewStatus())
                .build();
    }

    @Override
    public Long getMerchantId() {
        Long userId = UserHolder.getUser().getId();
        Merchant merchant = merchantService.lambdaQuery().eq(Merchant::getUserId, userId).one();
        return merchant == null ? null : merchant.getId();
    }

    @Override
    public void updateAvatar(String avatarUrl) {
        Long userId = requireCurrentUserId();
        String normalizedAvatarUrl = normalize(avatarUrl);
        if (!ossService.isTrustedAccessUrl(normalizedAvatarUrl)) {
            throw new BizException(HttpStatus.BAD_REQUEST, 40051, "头像地址不合法，请先上传到系统 OSS");
        }

        SysUser updateUser = new SysUser();
        updateUser.setId(userId);
        updateUser.setAvatar(normalizedAvatarUrl);
        updateUser.setUpdatedAt(LocalDateTime.now());
        // 这里只更新头像字段，避免覆盖用户其它资料。
        if (!updateById(updateUser)) {
            throw new BizException(HttpStatus.INTERNAL_SERVER_ERROR, 50051, "头像更新失败，请稍后重试");
        }
    }

    @Override
    public UserSimpleVO getUserSimple(Long userId) {
        SysUser user = getById(userId);
        if (user == null) {
            throw AuthErrorCode.TOKEN_INVALID.toException();
        }
        // 内部展示快照只返回昵称和头像，不暴露手机号、邮箱等敏感字段。
        return UserSimpleVO.builder()
                .userId(user.getId())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .build();
    }

    private LoginResponse doLogin(UserLoginDTO user, UserType requiredRole) {
        String username = normalize(user.getUsername());
        String email = normalize(user.getEmail());
        String phone = normalize(user.getPhone());
        String password = normalize(user.getPasswordHash());

        validateLoginRequest(username, email, phone, password);
        String loginAccount = resolveLoginAccount(username, email, phone);

        SysUser sysUser = findLoginUser(username, email, phone);
        if (sysUser == null || !PasswordEncoderUtil.matches(password, sysUser.getPasswordHash())) {
            throw AuthErrorCode.LOGIN_FAILED.toException();
        }
        if (Integer.valueOf(USER_STATUS_DISABLED).equals(sysUser.getStatus())) {
            throw AuthErrorCode.ACCOUNT_DISABLED.toException();
        }
        if (requiredRole != null && !hasRole(sysUser.getId(), requiredRole)) {
            throw new AuthException(HttpStatus.FORBIDDEN, 40302, "当前账号不是管理员");
        }

        updateLoginAudit(sysUser);
        recordPasswordLogin(sysUser, loginAccount);

        String token = UUID.randomUUID().toString().replace("-", "");
        String key = userConstants.USER_LOGIN_TOKEN + token;
        redisTemplate.opsForHash().putAll(key, buildSessionMap(sysUser));
        redisTemplate.expire(key, Duration.ofSeconds(userConstants.USER_LOGIN_TOKEN_EXPIRE));

        log.info("用户登录成功，userId={}, requiredRole={}", sysUser.getId(), requiredRole == null ? "USER_LOGIN" : requiredRole.getCode());
        return new LoginResponse(token, sysUser.getId());
    }

    private void doRegister(UserRegistDTO user, UserType roleType) {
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
        if (hasPhone && countUsersByPhone(phone) > 0) {
            throw RegisterErrorCode.USER_PHONE_EXISTS.toException();
        }
        if (hasEmail && countUsersByEmail(email) > 0) {
            throw RegisterErrorCode.USER_EMAIL_EXISTS.toException();
        }

        LocalDateTime now = LocalDateTime.now();
        SysUser sysUser = new SysUser();
        sysUser.setUsername(normalize(user.getUsername()));
        sysUser.setPhone(phone);
        sysUser.setEmail(email);
        sysUser.setPasswordHash(PasswordEncoderUtil.encode(user.getPasswordHash()));
        sysUser.setNickname(normalize(user.getNickname()));
        sysUser.setAvatar(normalize(user.getAvatar()));
        sysUser.setGender(user.getGender());
        sysUser.setStatus(USER_STATUS_NORMAL);
        sysUser.setCreatedAt(now);
        sysUser.setUpdatedAt(now);

        boolean userSaved = save(sysUser);
        if (!userSaved || sysUser.getId() == null) {
            throw RegisterErrorCode.USER_CREATE_FAILED.toException();
        }

        Long roleId = sysRoleService.getOrCreateRoleId(roleType);
        if (roleId == null) {
            throw RegisterErrorCode.DEFAULT_ROLE_INIT_FAILED.toException();
        }

        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(sysUser.getId());
        userRole.setRoleId(roleId);
        userRole.setCreatedAt(now);

        boolean userRoleSaved = sysUserRoleService.save(userRole);
        if (!userRoleSaved) {
            throw RegisterErrorCode.USER_ROLE_BIND_FAILED.toException();
        }

        log.info("用户注册成功，userId={}, roleCode={}, roleId={}", sysUser.getId(), roleType.getCode(), roleId);
    }

    private void recordPasswordLogin(SysUser sysUser, String loginAccount) {
        AuthLoginLog authLoginLog = new AuthLoginLog();
        authLoginLog.setUserId(sysUser.getId());
        authLoginLog.setLoginAccount(StringUtils.hasText(loginAccount) ? loginAccount : sysUser.getUsername());
        authLoginLog.setLoginType(LOGIN_TYPE_PASSWORD);
        authLoginLog.setSuccessFlag(1);
        authLoginLog.setCreatedAt(LocalDateTime.now());
        boolean saved = authLoginLogService.save(authLoginLog);
        if (!saved) {
            log.warn("登录日志写入失败，userId={}", sysUser.getId());
        }
    }

    private void updateLoginAudit(SysUser sysUser) {
        LocalDateTime now = LocalDateTime.now();
        String loginIp = resolveClientIp();

        SysUser loginAuditUser = new SysUser();
        loginAuditUser.setId(sysUser.getId());
        loginAuditUser.setLastLoginAt(now);
        loginAuditUser.setLastLoginIp(loginIp);
        loginAuditUser.setUpdatedAt(now);

        boolean updated = updateById(loginAuditUser);
        if (!updated) {
            log.warn("登录审计字段更新失败，userId={}", sysUser.getId());
        }

        sysUser.setLastLoginAt(now);
        sysUser.setLastLoginIp(loginIp);
        sysUser.setUpdatedAt(now);
    }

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

    private SysUser findLoginUser(String username, String email, String phone) {
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            queryWrapper.eq(SysUser::getUsername, username);
            return getBaseMapper().selectOne(queryWrapper);
        }
        if (StringUtils.hasText(email)) {
            queryWrapper.eq(SysUser::getEmail, email);
            return getBaseMapper().selectOne(queryWrapper);
        }
        queryWrapper.eq(SysUser::getPhone, phone);
        return getBaseMapper().selectOne(queryWrapper);
    }

    private Long requireCurrentUserId() {
        SysUser currentUser = UserHolder.getUser();
        if (currentUser == null || currentUser.getId() == null) {
            throw AuthErrorCode.TOKEN_INVALID.toException();
        }
        return currentUser.getId();
    }

    private long countUsersByPhone(String phone) {
        return getBaseMapper().selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getPhone, phone));
    }

    private long countUsersByEmail(String email) {
        return getBaseMapper().selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, email));
    }

    private String resolveLoginAccount(String username, String email, String phone) {
        if (StringUtils.hasText(username)) {
            return username;
        }
        if (StringUtils.hasText(email)) {
            return email;
        }
        return phone;
    }

    private List<String> listRoleCodes(Long userId) {
        List<SysUserRole> userRoles = sysUserRoleService.list(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId)
        );
        if (userRoles == null || userRoles.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> roleIds = new ArrayList<>(userRoles.size());
        for (SysUserRole userRole : userRoles) {
            roleIds.add(userRole.getRoleId());
        }

        List<SysRole> roles = sysRoleService.listByIds(roleIds);
        if (roles == null || roles.isEmpty()) {
            return Collections.emptyList();
        }

        Set<String> roleCodes = new LinkedHashSet<>();
        for (SysRole role : roles) {
            if (role != null && StringUtils.hasText(role.getRoleCode())) {
                roleCodes.add(role.getRoleCode());
            }
        }
        return new ArrayList<>(roleCodes);
    }

    private boolean hasRole(Long userId, UserType roleType) {
        // 管理员登录只认数据库中的角色编码，不依赖前端声明身份。
        return listRoleCodes(userId).contains(roleType.getCode());
    }

    private Map<String, String> buildSessionMap(SysUser sysUser) {
        Map<String, String> sessionMap = new HashMap<>();
        sessionMap.put("id", String.valueOf(sysUser.getId()));
        sessionMap.put("username", defaultString(sysUser.getUsername()));
        sessionMap.put("nickname", defaultString(sysUser.getNickname()));
        sessionMap.put("status", String.valueOf(sysUser.getStatus()));
        return sessionMap;
    }

    private String resolveClientIp() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        return extractClientIp(request);
    }

    private String extractClientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String[] headerNames = {"X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP"};
        for (String headerName : headerNames) {
            String headerValue = request.getHeader(headerName);
            if (StringUtils.hasText(headerValue) && !"unknown".equalsIgnoreCase(headerValue)) {
                if (headerValue.contains(",")) {
                    return headerValue.split(",")[0].trim();
                }
                return headerValue.trim();
            }
        }
        return request.getRemoteAddr();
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
