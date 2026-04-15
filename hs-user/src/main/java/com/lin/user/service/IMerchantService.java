package com.lin.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.user.domain.dto.MerchantRegistDTO;
import com.lin.user.domain.po.Merchant;

/**
 * <p>
 * 商家扩展信息表 服务类
 * </p>
 *
 * @author 雾
 * @since 2026-04-13
 */
public interface IMerchantService extends IService<Merchant> {

    void addMerchant(MerchantRegistDTO merchantDTO);

    Merchant merchantInfo();
}
