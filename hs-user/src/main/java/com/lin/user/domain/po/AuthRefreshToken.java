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
 * 刷新令牌表
 * </p>
 *
 * @author 霖
 * @since 2026-04-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("auth_refresh_token")
@ApiModel(value="AuthRefreshToken对象", description="刷新令牌表")
public class AuthRefreshToken implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "用户ID")
    private Long userId;

    @ApiModelProperty(value = "JWT唯一标识")
    private String jti;

    @ApiModelProperty(value = "RefreshToken哈希值")
    private String refreshTokenHash;

    @ApiModelProperty(value = "客户端类型 WEB APP MINI")
    private String clientType;

    @ApiModelProperty(value = "设备ID")
    private String deviceId;

    @ApiModelProperty(value = "设备名称")
    private String deviceName;

    @ApiModelProperty(value = "登录IP")
    private String ip;

    @ApiModelProperty(value = "浏览器标识")
    private String userAgent;

    @ApiModelProperty(value = "过期时间")
    private LocalDateTime expiresAt;

    @ApiModelProperty(value = "撤销时间")
    private LocalDateTime revokedAt;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty(value = "更新时间")
    private LocalDateTime updatedAt;


}
