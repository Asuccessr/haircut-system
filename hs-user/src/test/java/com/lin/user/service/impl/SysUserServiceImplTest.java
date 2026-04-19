package com.lin.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.lin.common.service.OssService;
import com.lin.user.constants.userConstants;
import com.lin.user.domain.dto.UserLoginDTO;
import com.lin.user.domain.dto.UserRegistDTO;
import com.lin.user.domain.po.SysRole;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.po.SysUserRole;
import com.lin.user.domain.response.LoginResponse;
import com.lin.user.enums.UserType;
import com.lin.user.exception.AuthException;
import com.lin.user.mapper.SysUserMapper;
import com.lin.user.service.IAuthLoginLogService;
import com.lin.user.service.IMerchantService;
import com.lin.user.service.ISysRoleService;
import com.lin.user.service.ISysUserRoleService;
import com.lin.user.utils.PasswordEncoderUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SysUserServiceImplTest {

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private ISysRoleService sysRoleService;

    @Mock
    private ISysUserRoleService sysUserRoleService;

    @Mock
    private IMerchantService merchantService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @Mock
    private IAuthLoginLogService authLoginLogService;

    @Mock
    private OssService ossService;

    @InjectMocks
    private SysUserServiceImpl sysUserService;

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void shouldStoreMinimalSessionDataWhenLoginSucceeds() {
        ReflectionTestUtils.setField(sysUserService, "baseMapper", sysUserMapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "10.0.0.8");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        SysUser sysUser = new SysUser()
                .setId(12L)
                .setUsername("alice")
                .setNickname("Alice")
                .setStatus(1)
                .setPasswordHash(PasswordEncoderUtil.encode("123456"));

        when(sysUserMapper.selectOne(any())).thenReturn(sysUser);
        when(sysUserMapper.updateById(org.mockito.ArgumentMatchers.<SysUser>any())).thenReturn(1);
        when(authLoginLogService.save(any())).thenReturn(true);
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(redisTemplate.expire(startsWith(userConstants.USER_LOGIN_TOKEN), eq(Duration.ofSeconds(userConstants.USER_LOGIN_TOKEN_EXPIRE)))).thenReturn(true);

        LoginResponse response = sysUserService.loginUser(new UserLoginDTO().setUsername("alice").setPasswordHash("123456"));

        assertEquals(12L, response.getUserId());
        assertNotNull(response.getToken());
        verify(hashOperations).putAll(startsWith(userConstants.USER_LOGIN_TOKEN), argThat((Map<String, String> sessionMap) -> {
            assertEquals("12", sessionMap.get("id"));
            assertEquals("alice", sessionMap.get("username"));
            assertEquals("Alice", sessionMap.get("nickname"));
            assertEquals("1", sessionMap.get("status"));
            assertFalse(sessionMap.containsKey("passwordHash"));
            assertFalse(sessionMap.containsKey("email"));
            return true;
        }));
        verify(sysUserMapper).updateById(org.mockito.ArgumentMatchers.<SysUser>argThat(user -> user.getId().equals(12L)
                && user.getLastLoginAt() != null
                && "10.0.0.8".equals(user.getLastLoginIp())));
    }

    @Test
    void shouldBindDefaultUserRoleWhenRegisterSucceeds() {
        ReflectionTestUtils.setField(sysUserService, "baseMapper", sysUserMapper);
        when(sysUserMapper.selectCount(any())).thenReturn(0L);
        when(sysUserMapper.insert(org.mockito.ArgumentMatchers.<SysUser>any())).thenAnswer(invocation -> {
            SysUser entity = invocation.getArgument(0);
            entity.setId(18L);
            return 1;
        });
        when(sysRoleService.getOrCreateRoleId(UserType.USER)).thenReturn(1L);
        when(sysUserRoleService.save(any(SysUserRole.class))).thenReturn(true);

        sysUserService.registerUser(new UserRegistDTO().setPhone("13812345678").setPasswordHash("123456").setNickname("新用户"));

        verify(sysUserRoleService).save(argThat(userRole -> userRole.getUserId().equals(18L) && userRole.getRoleId().equals(1L)));
    }

    @Test
    void shouldBindAdminRoleWhenAdminRegisterSucceeds() {
        ReflectionTestUtils.setField(sysUserService, "baseMapper", sysUserMapper);
        when(sysUserMapper.selectCount(any())).thenReturn(0L);
        when(sysUserMapper.insert(org.mockito.ArgumentMatchers.<SysUser>any())).thenAnswer(invocation -> {
            SysUser entity = invocation.getArgument(0);
            entity.setId(28L);
            return 1;
        });
        when(sysRoleService.getOrCreateRoleId(UserType.ADMIN)).thenReturn(99L);
        when(sysUserRoleService.save(any(SysUserRole.class))).thenReturn(true);

        sysUserService.registerAdmin(new UserRegistDTO().setEmail("admin@test.com").setPasswordHash("123456").setNickname("管理员"));

        verify(sysUserRoleService).save(argThat(userRole -> userRole.getUserId().equals(28L) && userRole.getRoleId().equals(99L)));
    }

    @Test
    void shouldAllowAdminLoginWhenAccountHasAdminRole() {
        ReflectionTestUtils.setField(sysUserService, "baseMapper", sysUserMapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "10.0.0.9");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        SysUser sysUser = new SysUser()
                .setId(66L)
                .setUsername("admin")
                .setNickname("Admin")
                .setStatus(1)
                .setPasswordHash(PasswordEncoderUtil.encode("123456"));

        when(sysUserMapper.selectOne(any())).thenReturn(sysUser);
        when(sysUserMapper.updateById(org.mockito.ArgumentMatchers.<SysUser>any())).thenReturn(1);
        when(authLoginLogService.save(any())).thenReturn(true);
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(redisTemplate.expire(startsWith(userConstants.USER_LOGIN_TOKEN), eq(Duration.ofSeconds(userConstants.USER_LOGIN_TOKEN_EXPIRE)))).thenReturn(true);
        when(sysUserRoleService.list(org.mockito.ArgumentMatchers.<Wrapper<SysUserRole>>any()))
                .thenReturn(List.of(new SysUserRole().setUserId(66L).setRoleId(9L)));
        when(sysRoleService.listByIds(any())).thenReturn(List.of(new SysRole().setId(9L).setRoleCode(UserType.ADMIN.getCode())));

        LoginResponse response = sysUserService.loginAdmin(new UserLoginDTO().setUsername("admin").setPasswordHash("123456"));

        assertEquals(66L, response.getUserId());
        assertNotNull(response.getToken());
    }

    @Test
    void shouldRejectAdminLoginWhenAccountDoesNotHaveAdminRole() {
        ReflectionTestUtils.setField(sysUserService, "baseMapper", sysUserMapper);

        SysUser sysUser = new SysUser()
                .setId(77L)
                .setUsername("user")
                .setStatus(1)
                .setPasswordHash(PasswordEncoderUtil.encode("123456"));

        when(sysUserMapper.selectOne(any())).thenReturn(sysUser);
        when(sysUserRoleService.list(org.mockito.ArgumentMatchers.<Wrapper<SysUserRole>>any()))
                .thenReturn(List.of(new SysUserRole().setUserId(77L).setRoleId(1L)));
        when(sysRoleService.listByIds(any())).thenReturn(List.of(new SysRole().setId(1L).setRoleCode(UserType.USER.getCode())));

        AuthException exception = assertThrows(AuthException.class,
                () -> sysUserService.loginAdmin(new UserLoginDTO().setUsername("user").setPasswordHash("123456")));

        assertEquals(40302, exception.getCode());
    }
}
