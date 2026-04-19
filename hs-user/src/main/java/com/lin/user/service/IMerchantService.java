package com.lin.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.user.domain.dto.MerchantRegistDTO;
import com.lin.user.domain.po.Merchant;
import com.lin.user.domain.vo.MerchantInfoVO;

/**
 * 商家扩展信息服务类
 */
public interface IMerchantService extends IService<Merchant> {

    void addMerchant(MerchantRegistDTO merchantDTO);

    MerchantInfoVO merchantInfo();
}
