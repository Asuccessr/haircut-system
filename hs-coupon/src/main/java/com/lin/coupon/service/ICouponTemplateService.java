package com.lin.coupon.service;

import com.lin.coupon.domain.dto.CouponTemplateCreateDTO;
import com.lin.coupon.domain.dto.CouponTemplateQueryDTO;
import com.lin.coupon.domain.vo.AvailableCouponTemplateVO;
import com.lin.coupon.domain.vo.CouponTemplateListItemVO;
import com.lin.coupon.domain.po.CouponTemplate;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.coupon.response.PageResult;

import java.util.List;

/**
 * <p>
 * 优惠券模板表 服务类
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
public interface ICouponTemplateService extends IService<CouponTemplate> {

    Long createTemplateByAdmin(CouponTemplateCreateDTO request);

    Long createTemplateByMerchant(CouponTemplateCreateDTO request);

    PageResult<CouponTemplateListItemVO> queryAdminTemplates(CouponTemplateQueryDTO request);

    PageResult<CouponTemplateListItemVO> queryMerchantTemplates(CouponTemplateQueryDTO request);

    void publishTemplateByAdmin(Long templateId);

    void pauseTemplateByAdmin(Long templateId);

    void publishTemplateByMerchant(Long templateId);

    void pauseTemplateByMerchant(Long templateId);

    List<AvailableCouponTemplateVO> queryAvailableTemplates(Long merchantId);
}
