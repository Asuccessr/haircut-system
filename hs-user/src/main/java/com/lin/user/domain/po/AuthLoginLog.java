package com.lin.user.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;
import java.io.Serializable;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 登录日志表
 * </p>
 *
 * @author 霖
 * @since 2026-04-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("auth_login_log")
@ApiModel(value="AuthLoginLog对象", description="登录日志表")
public class AuthLoginLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "日志ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "用户ID，失败时可为空")
    private Long userId;

    @ApiModelProperty(value = "登录账号（用户名/手机号/邮箱）")
    private String loginAccount;

    @ApiModelProperty(value = "登录方式 PASSWORD SMS EMAIL")
    private String loginType;

    @ApiModelProperty(value = "客户端类型 WEB APP MINI")
    private String clientType;

    @ApiModelProperty(value = "是否成功 1成功 0失败")
    private Integer successFlag;

    @ApiModelProperty(value = "失败原因")
    private String failReason;

    @ApiModelProperty(value = "请求IP")
    private String ip;

    @ApiModelProperty(value = "浏览器标识")
    private String userAgent;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createdAt;


}
