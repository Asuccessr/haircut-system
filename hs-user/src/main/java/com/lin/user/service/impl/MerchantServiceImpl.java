package com.lin.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.common.service.OssService;
import com.lin.user.domain.dto.MerchantRegistDTO;
import com.lin.user.domain.po.Merchant;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.po.SysUserRole;
import com.lin.user.domain.vo.MerchantInfoVO;
import com.lin.user.enums.UserType;
import com.lin.user.exception.AuthErrorCode;
import com.lin.user.exception.BizException;
import com.lin.user.exception.MerchantErrorCode;
import com.lin.user.mapper.MerchantMapper;
import com.lin.user.service.IMerchantService;
import com.lin.user.service.ISysRoleService;
import com.lin.user.service.ISysUserRoleService;
import com.lin.user.utils.UserHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 商家扩展信息服务实现
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MerchantServiceImpl extends ServiceImpl<MerchantMapper, Merchant> implements IMerchantService {

    private static final String REVIEW_STATUS_APPROVED = "APPROVED";

    private final ISysUserRoleService sysUserRoleService;
    private final ISysRoleService sysRoleService;
    private final OssService ossService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addMerchant(MerchantRegistDTO merchantDTO) {
        Long userId = requireCurrentUserId();
        Merchant existingMerchant = findMerchantByUserId(userId);
        if (existingMerchant != null) {
            throw MerchantErrorCode.MERCHANT_ALREADY_EXISTS.toException();
        }

        LocalDateTime now = LocalDateTime.now();
        String shopLogo = normalize(merchantDTO.getShopLogo());
        validateOssUrl(shopLogo, "店铺 Logo 地址不合法，请先上传到系统 OSS");

        Merchant merchant = new Merchant();
        merchant.setUserId(userId);
        merchant.setShopName(normalize(merchantDTO.getShopName()));
        merchant.setShopLogo(shopLogo);
        merchant.setContactName(normalize(merchantDTO.getContactName()));
        merchant.setContactPhone(normalize(merchantDTO.getContactPhone()));
        merchant.setShopAddress(normalize(merchantDTO.getShopAddress()));
        merchant.setBusinessHours(normalize(merchantDTO.getBusinessHours()));
        merchant.setDescription(normalize(merchantDTO.getDescription()));
        merchant.setReviewStatus(REVIEW_STATUS_APPROVED);
        merchant.setMerchantStatus(1);
        merchant.setCreatedAt(now);
        merchant.setUpdatedAt(now);

        try {
            boolean saved = save(merchant);
            if (!saved || merchant.getId() == null) {
                throw MerchantErrorCode.MERCHANT_CREATE_FAILED.toException();
            }
        } catch (DuplicateKeyException e) {
            throw MerchantErrorCode.MERCHANT_ALREADY_EXISTS.toException();
        }

        Long merchantRoleId = sysRoleService.getOrCreateRoleId(UserType.MERCHANT);
        if (merchantRoleId == null) {
            throw MerchantErrorCode.MERCHANT_ROLE_INIT_FAILED.toException();
        }

        SysUserRole merchantRole = new SysUserRole();
        merchantRole.setUserId(userId);
        merchantRole.setRoleId(merchantRoleId);
        merchantRole.setCreatedAt(now);

        try {
            boolean roleSaved = sysUserRoleService.save(merchantRole);
            if (!roleSaved) {
                throw MerchantErrorCode.MERCHANT_ROLE_BIND_FAILED.toException();
            }
        } catch (DuplicateKeyException e) {
            log.warn("商户角色已绑定，按已完成处理，userId={}, roleId={}", userId, merchantRoleId);
        }

        log.info("商家入驻成功，userId={}, merchantId={}, roleId={}", userId, merchant.getId(), merchantRoleId);
    }

    @Override
    public MerchantInfoVO merchantInfo() {
        Long userId = requireCurrentUserId();
        Merchant merchant = findMerchantByUserId(userId);
        if (merchant == null) {
            throw MerchantErrorCode.MERCHANT_NOT_FOUND.toException();
        }
        return MerchantInfoVO.builder()
                .id(merchant.getId())
                .userId(merchant.getUserId())
                .shopName(merchant.getShopName())
                .shopLogo(merchant.getShopLogo())
                .contactName(merchant.getContactName())
                .contactPhone(merchant.getContactPhone())
                .shopAddress(merchant.getShopAddress())
                .businessHours(merchant.getBusinessHours())
                .description(merchant.getDescription())
                .reviewStatus(merchant.getReviewStatus())
                .merchantStatus(merchant.getMerchantStatus())
                .createdAt(merchant.getCreatedAt())
                .updatedAt(merchant.getUpdatedAt())
                .build();
    }

    private Long requireCurrentUserId() {
        SysUser currentUser = UserHolder.getUser();
        if (currentUser == null || currentUser.getId() == null) {
            throw AuthErrorCode.TOKEN_INVALID.toException();
        }
        return currentUser.getId();
    }

    private Merchant findMerchantByUserId(Long userId) {
        return getBaseMapper().selectOne(new LambdaQueryWrapper<Merchant>().eq(Merchant::getUserId, userId));
    }

    private void validateOssUrl(String url, String message) {
        if (StringUtils.hasText(url) && !ossService.isTrustedAccessUrl(url)) {
            throw new BizException(HttpStatus.BAD_REQUEST, 40052, message);
        }
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
