package com.lin.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.user.domain.dto.MerchantRegistDTO;
import com.lin.user.domain.po.Merchant;
import com.lin.user.domain.vo.InternalMerchantPlatformCouponPreferenceVO;
import com.lin.user.domain.vo.MerchantInfoVO;
import com.lin.user.domain.vo.MerchantPlatformCouponPreferenceVO;
import com.lin.user.domain.vo.MerchantSimpleVO;

import java.util.List;

/**
 * 商家扩展信息服务类
 */
public interface IMerchantService extends IService<Merchant> {

    void addMerchant(MerchantRegistDTO merchantDTO);

    MerchantInfoVO merchantInfo();

    MerchantPlatformCouponPreferenceVO getCurrentPlatformCouponPreference();

    MerchantPlatformCouponPreferenceVO updateCurrentPlatformCouponPreference(Boolean allowPlatformCoupons);

    InternalMerchantPlatformCouponPreferenceVO getMerchantPlatformCouponPreference(Long merchantId);

    List<MerchantSimpleVO> listMerchantSimple(List<Long> merchantIds);
}
