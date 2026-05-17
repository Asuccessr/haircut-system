package com.lin.coupon.mapper;

import com.lin.coupon.domain.po.CouponTemplate;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 优惠券模板表 Mapper 接口
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
public interface CouponTemplateMapper extends BaseMapper<CouponTemplate> {

    int incrementIssuedStock(@Param("templateId") Long templateId);

    int incrementUsedStock(@Param("templateId") Long templateId);
}
