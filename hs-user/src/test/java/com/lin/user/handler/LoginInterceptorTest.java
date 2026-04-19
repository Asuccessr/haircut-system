package com.lin.user.handler;

import com.lin.user.Handler.LoginInterceptor;
import com.lin.user.constants.userConstants;
import com.lin.user.domain.po.SysUser;
import com.lin.user.exception.AuthException;
import com.lin.user.utils.UserHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginInterceptorTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @AfterEach
    void tearDown() {
        UserHolder.removeUser();
    }

    @Test
    void shouldLoadUserFromRedisAndRefreshTtl() {
        LoginInterceptor interceptor = new LoginInterceptor(redisTemplate);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(userConstants.AUTHORIZATION_HEADER, "Bearer token-abc");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Map<Object, Object> sessionMap = new HashMap<>();
        sessionMap.put("id", "101");
        sessionMap.put("username", "alice");
        sessionMap.put("nickname", "Alice");
        sessionMap.put("status", "1");

        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.entries(userConstants.USER_LOGIN_TOKEN + "token-abc")).thenReturn(sessionMap);
        when(redisTemplate.expire(eq(userConstants.USER_LOGIN_TOKEN + "token-abc"), any(Duration.class))).thenReturn(true);

        boolean result = interceptor.preHandle(request, response, new Object());

        assertTrue(result);
        SysUser currentUser = UserHolder.getUser();
        assertEquals(101L, currentUser.getId());
        assertEquals("alice", currentUser.getUsername());
        verify(redisTemplate).expire(eq(userConstants.USER_LOGIN_TOKEN + "token-abc"), eq(Duration.ofSeconds(userConstants.USER_LOGIN_TOKEN_EXPIRE)));
    }

    @Test
    void shouldRejectWhenTokenMissingOrExpired() {
        LoginInterceptor interceptor = new LoginInterceptor(redisTemplate);
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(AuthException.class, () -> interceptor.preHandle(request, response, new Object()));

        request.addHeader(userConstants.AUTHORIZATION_HEADER, "Bearer token-expired");
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.entries(anyString())).thenReturn(Map.of());

        assertThrows(AuthException.class, () -> interceptor.preHandle(request, response, new Object()));
    }
}
