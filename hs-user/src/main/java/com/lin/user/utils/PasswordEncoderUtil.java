package com.lin.user.utils;

import org.mindrot.jbcrypt.BCrypt;

/**
 * 密码加密工具类（BCrypt 算法，安全推荐）
 * 功能：加密密码、密码校验
 */
public class PasswordEncoderUtil {

    /**
     * 加密密码（注册时使用）
     * @param rawPassword 明文密码
     * @return 加密后的密码（带盐）
     */
    public static String encode(String rawPassword) {
        // BCrypt 自动生成盐，自动加密，返回最终密码
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt());
    }

    /**
     * 校验密码（登录时使用）
     * @param rawPassword 用户输入的明文密码
     * @param encodedPassword 数据库中存储的加密密码
     * @return true=密码正确，false=密码错误
     */
    public static boolean matches(String rawPassword, String encodedPassword) {
        try {
            return BCrypt.checkpw(rawPassword, encodedPassword);
        } catch (Exception e) {
            return false;
        }
    }


}