package com.lin.user.Handler;

import com.lin.user.constants.userConstants;
import com.lin.user.domain.po.SysUser;
import com.lin.user.exception.AuthErrorCode;
import com.lin.user.utils.UserHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class LoginInterceptor implements HandlerInterceptor {
    private final StringRedisTemplate redisTemplate;

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 请求结束后清理线程变量，避免用户信息串用
        UserHolder.removeUser();
        /*
        //1.获取请求的token
        String token = request.getHeader("Authorization");
        //2.判断是否存在
        Map<Object, Object> userMap = redisTemplate.opsForHash().entries(userConstants.USER_LOGIN_TOKEN + token);
        if (userMap.isEmpty()) {
            //不存在，拦截
            response.setStatus(401);
            return;
        }
        //3.将userMap转换为 UserDTO
        SysUser user = BeanUtils.copyBean(userMap, SysUser.class);
        //4.保存用户信息
        UserHolder.saveUser(user);
        //刷新token过期时间
        redisTemplate.expire(userConstants.USER_LOGIN_TOKEN + token, Duration.ofDays(userConstants.USER_LOGIN_TOKEN_EXPIRE));
        //5.放行
        return;
        */
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 在进入业务前完成 token 校验与续期
        String token = resolveToken(request.getHeader(userConstants.AUTHORIZATION_HEADER));
        if (!StringUtils.hasText(token)) {
            throw AuthErrorCode.TOKEN_INVALID.toException();
        }

        String key = userConstants.USER_LOGIN_TOKEN + token;
        Map<Object, Object> userMap = redisTemplate.opsForHash().entries(key);
        if (userMap == null || userMap.isEmpty()) {
            throw AuthErrorCode.TOKEN_INVALID.toException();
        }

        UserHolder.saveUser(buildCurrentUser(userMap));
        redisTemplate.expire(key, Duration.ofSeconds(userConstants.USER_LOGIN_TOKEN_EXPIRE));
        return true;
    }

    // 兼容 Bearer token 和直接传 token 两种格式
    private String resolveToken(String authorization) {
        if (!StringUtils.hasText(authorization)) {
            return null;
        }
        if (authorization.startsWith(userConstants.BEARER_PREFIX)) {
            return authorization.substring(userConstants.BEARER_PREFIX.length()).trim();
        }
        return authorization.trim();
    }

    // 从 Redis 会话中恢复当前请求所需的用户信息
    private SysUser buildCurrentUser(Map<Object, Object> userMap) {
        SysUser user = new SysUser();
        user.setId(parseLong(userMap.get("id")));
        user.setUsername(asString(userMap.get("username")));
        user.setNickname(asString(userMap.get("nickname")));
        user.setStatus(parseInteger(userMap.get("status")));
        return user;
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private Long parseLong(Object value) {
        String stringValue = asString(value);
        return StringUtils.hasText(stringValue) ? Long.valueOf(stringValue) : null;
    }

    private Integer parseInteger(Object value) {
        String stringValue = asString(value);
        return StringUtils.hasText(stringValue) ? Integer.valueOf(stringValue) : null;
    }
}
