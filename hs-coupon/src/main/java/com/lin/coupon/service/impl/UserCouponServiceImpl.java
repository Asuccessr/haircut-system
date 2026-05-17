package com.lin.coupon.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.coupon.domain.dto.ClaimCouponDTO;
import com.lin.coupon.domain.dto.MyCouponQueryDTO;
import com.lin.coupon.domain.dto.internal.CouponBestCalculateRequest;
import com.lin.coupon.domain.dto.internal.CouponConsumeRequest;
import com.lin.coupon.domain.dto.internal.CouponLockRequest;
import com.lin.coupon.domain.dto.internal.CouponRollbackRequest;
import com.lin.coupon.domain.dto.internal.CouponSelectedCalculateRequest;
import com.lin.coupon.domain.po.UserCoupon;
import com.lin.coupon.domain.po.CouponTemplate;
import com.lin.coupon.domain.vo.CouponCalculationVO;
import com.lin.coupon.domain.vo.UserCouponListItemVO;
import com.lin.coupon.enums.CouponOperationType;
import com.lin.coupon.enums.CouponOperatorType;
import com.lin.coupon.enums.CouponTemplateStatus;
import com.lin.coupon.enums.CouponType;
import com.lin.coupon.enums.CouponValidType;
import com.lin.coupon.enums.UserCouponStatus;
import com.lin.coupon.exception.CouponErrorCode;
import com.lin.coupon.mapper.CouponTemplateMapper;
import com.lin.coupon.mapper.UserCouponMapper;
import com.lin.coupon.response.PageResult;
import com.lin.coupon.service.CouponAuthService;
import com.lin.coupon.service.ICouponOperationLogService;
import com.lin.coupon.service.IUserCouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * <p>
 * 用户优惠券实例表 服务实现类
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
@Service
@RequiredArgsConstructor
public class UserCouponServiceImpl extends ServiceImpl<UserCouponMapper, UserCoupon> implements IUserCouponService {

    private static final Long PLATFORM_MERCHANT_ID = 0L;
    private static final String SOURCE_USER_CLAIM = "USER_CLAIM";
    private static final BigDecimal ZERO_AMOUNT = new BigDecimal("0.00");

    private final CouponAuthService authService;
    private final CouponTemplateMapper couponTemplateMapper;
    private final ICouponOperationLogService operationLogService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void claimCoupon(ClaimCouponDTO request) {
        Long userId = authService.requireCurrentUserId();
        LocalDateTime now = LocalDateTime.now();
        expireCouponsByUser(userId, now);

        CouponTemplate template = requireTemplate(request.getTemplateId());
        if (resolveTemplateStatus(template, now) != CouponTemplateStatus.ACTIVE) {
            throw CouponErrorCode.TEMPLATE_STATUS_CONFLICT.toException("当前优惠券模板暂不可领取");
        }
        int receivedCount = Optional.ofNullable(baseMapper.countReceivedByUser(userId, template.getId())).orElse(0);
        int receiveLimit = template.getReceiveLimitPerUser() == null ? 1 : template.getReceiveLimitPerUser();
        if (receivedCount >= receiveLimit) {
            throw CouponErrorCode.RECEIVE_LIMIT_REACHED.toException();
        }
        if (couponTemplateMapper.incrementIssuedStock(template.getId()) == 0) {
            throw CouponErrorCode.OUT_OF_STOCK.toException();
        }

        UserCoupon coupon = buildUserCoupon(template, userId, now);
        if (!save(coupon)) {
            throw CouponErrorCode.SAVE_FAILED.toException();
        }
        operationLogService.saveLog(coupon, CouponOperationType.CLAIM, null, coupon.getStatus(),
                CouponOperatorType.USER, userId, null, "用户领取优惠券");
    }

    @Override
    public PageResult<UserCouponListItemVO> queryMyCoupons(MyCouponQueryDTO request) {
        Long userId = authService.requireCurrentUserId();
        LocalDateTime now = LocalDateTime.now();
        expireCouponsByUser(userId, now);

        Page<UserCoupon> page = lambdaQuery()
                .eq(UserCoupon::getUserId, userId)
                .in(Objects.equals(request.getStatus(), 0),
                        UserCoupon::getStatus,
                        List.of(UserCouponStatus.UNUSED.getCode(), UserCouponStatus.LOCKED.getCode()))
                .eq(Objects.equals(request.getStatus(), 1), UserCoupon::getStatus, UserCouponStatus.USED.getCode())
                .eq(Objects.equals(request.getStatus(), 2), UserCoupon::getStatus, UserCouponStatus.EXPIRED.getCode())
                .orderByDesc(UserCoupon::getCreatedAt)
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));

        List<UserCouponListItemVO> items = page.getRecords().stream()
                .map(this::toUserCouponListItemVO)
                .collect(Collectors.toList());
        return PageResult.of(page, items);
    }

    @Override
    public CouponCalculationVO calculateBestCoupon(CouponBestCalculateRequest request) {
        validateAmount(request.getTotalOrderAmount());
        LocalDateTime now = LocalDateTime.now();
        expireCouponsByUser(request.getUserId(), now);
        return baseMapper.selectApplicableCoupons(request.getUserId(), request.getMerchantId(), now)
                .stream()
                .map(coupon -> buildCalculation(coupon, request.getTotalOrderAmount()))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(CouponCalculationVO::getDiscountAmount, Comparator.reverseOrder())
                        .thenComparing(CouponCalculationVO::getValidEndTime, Comparator.nullsLast(LocalDateTime::compareTo))
                        .thenComparing(CouponCalculationVO::getUserCouponId))
                .findFirst()
                .orElse(null);
    }

    @Override
    public CouponCalculationVO calculateSelectedCoupon(CouponSelectedCalculateRequest request) {
        validateAmount(request.getTotalOrderAmount());
        LocalDateTime now = LocalDateTime.now();
        expireCouponIfNeeded(request.getUserCouponId(), now);

        UserCoupon coupon = requireUserCoupon(request.getUserCouponId());
        if (!Objects.equals(coupon.getUserId(), request.getUserId())) {
            throw CouponErrorCode.USER_COUPON_FORBIDDEN.toException();
        }
        if (!supportsMerchant(coupon.getMerchantId(), request.getMerchantId())) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException("优惠券不适用于当前商家");
        }
        if (!Objects.equals(coupon.getStatus(), UserCouponStatus.UNUSED.getCode())) {
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }
        if (!isWithinValidWindow(coupon, now)) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException();
        }
        CouponCalculationVO result = buildCalculation(coupon, request.getTotalOrderAmount());
        if (result == null) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException();
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean lockCoupon(CouponLockRequest request) {
        LocalDateTime now = LocalDateTime.now();
        String orderNo = trimToNull(request.getOrderNo());
        UserCoupon coupon = requireUserCoupon(request.getUserCouponId());
        expireCouponIfNeeded(coupon.getId(), now);
        coupon = requireUserCoupon(request.getUserCouponId());

        if (Objects.equals(coupon.getStatus(), UserCouponStatus.LOCKED.getCode())
                && Objects.equals(coupon.getOrderNo(), orderNo)) {
            return true;
        }
        if (!Objects.equals(coupon.getStatus(), UserCouponStatus.UNUSED.getCode())) {
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }
        if (!isWithinValidWindow(coupon, now)) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException();
        }

        int rows = baseMapper.lockCoupon(coupon.getId(), orderNo, coupon.getVersion(), now);
        if (rows == 0) {
            UserCoupon latest = requireUserCoupon(coupon.getId());
            if (Objects.equals(latest.getStatus(), UserCouponStatus.LOCKED.getCode())
                    && Objects.equals(latest.getOrderNo(), orderNo)) {
                return true;
            }
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }
        coupon.setOrderNo(orderNo);
        operationLogService.saveLog(coupon, CouponOperationType.LOCK,
                UserCouponStatus.UNUSED.getCode(), UserCouponStatus.LOCKED.getCode(),
                CouponOperatorType.TRADE, null, orderNo, "订单锁定优惠券");
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean consumeCoupon(CouponConsumeRequest request) {
        LocalDateTime now = LocalDateTime.now();
        String orderNo = trimToNull(request.getOrderNo());
        UserCoupon coupon = requireUserCoupon(request.getUserCouponId());

        if (Objects.equals(coupon.getStatus(), UserCouponStatus.USED.getCode())
                && Objects.equals(coupon.getOrderNo(), orderNo)) {
            return true;
        }
        if (!Objects.equals(coupon.getStatus(), UserCouponStatus.LOCKED.getCode())
                || !Objects.equals(coupon.getOrderNo(), orderNo)) {
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }

        int rows = baseMapper.consumeCoupon(coupon.getId(), orderNo, coupon.getVersion(), now);
        if (rows == 0) {
            UserCoupon latest = requireUserCoupon(coupon.getId());
            if (Objects.equals(latest.getStatus(), UserCouponStatus.USED.getCode())
                    && Objects.equals(latest.getOrderNo(), orderNo)) {
                return true;
            }
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }
        if (couponTemplateMapper.incrementUsedStock(coupon.getTemplateId()) == 0) {
            throw CouponErrorCode.SAVE_FAILED.toException();
        }
        coupon.setOrderNo(orderNo);
        operationLogService.saveLog(coupon, CouponOperationType.CONSUME,
                UserCouponStatus.LOCKED.getCode(), UserCouponStatus.USED.getCode(),
                CouponOperatorType.TRADE, null, orderNo, "订单核销优惠券");
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rollbackCoupon(CouponRollbackRequest request) {
        String orderNo = trimToNull(request.getOrderNo());
        UserCoupon coupon = baseMapper.selectByOrderNo(orderNo);
        if (coupon == null) {
            return true;
        }
        if (Objects.equals(coupon.getStatus(), UserCouponStatus.USED.getCode())) {
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException("已核销优惠券不能回滚");
        }
        if (!Objects.equals(coupon.getStatus(), UserCouponStatus.LOCKED.getCode())) {
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }

        int rows = baseMapper.rollbackCoupon(coupon.getId(), orderNo, coupon.getVersion(), LocalDateTime.now());
        if (rows == 0) {
            UserCoupon latest = getById(coupon.getId());
            if (latest != null && latest.getOrderNo() == null
                    && Objects.equals(latest.getStatus(), UserCouponStatus.UNUSED.getCode())) {
                return true;
            }
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }
        coupon.setOrderNo(orderNo);
        operationLogService.saveLog(coupon, CouponOperationType.ROLLBACK,
                UserCouponStatus.LOCKED.getCode(), UserCouponStatus.UNUSED.getCode(),
                CouponOperatorType.TRADE, null, orderNo,
                StringUtils.hasText(request.getReason()) ? request.getReason().trim() : "订单取消，释放优惠券");
        return true;
    }

    private UserCoupon buildUserCoupon(CouponTemplate template, Long userId, LocalDateTime now) {
        LocalDateTime validStartTime;
        LocalDateTime validEndTime;
        CouponValidType validType = parseValidType(template.getValidType());
        if (validType == CouponValidType.FIXED_RANGE) {
            validStartTime = template.getStartTime();
            validEndTime = template.getEndTime();
        } else {
            validStartTime = now;
            validEndTime = now.plusDays(template.getValidDays());
        }
        return new UserCoupon()
                .setUserId(userId)
                .setTemplateId(template.getId())
                .setMerchantId(template.getMerchantId())
                .setTitle(template.getTitle())
                .setCouponType(template.getCouponType())
                .setThresholdAmount(template.getThresholdAmount())
                .setDiscountAmount(template.getDiscountAmount())
                .setDiscountRate(template.getDiscountRate())
                .setValidStartTime(validStartTime)
                .setValidEndTime(validEndTime)
                .setStatus(UserCouponStatus.UNUSED.getCode())
                .setSource(SOURCE_USER_CLAIM)
                .setVersion(0)
                .setCreatedAt(now)
                .setUpdatedAt(now);
    }

    private CouponCalculationVO buildCalculation(UserCoupon coupon, BigDecimal totalOrderAmount) {
        BigDecimal thresholdAmount = coupon.getThresholdAmount() == null ? ZERO_AMOUNT : coupon.getThresholdAmount();
        if (totalOrderAmount.compareTo(thresholdAmount) < 0) {
            return null;
        }

        BigDecimal discountAmount;
        BigDecimal actualPayAmount;
        CouponType couponType = parseCouponType(coupon.getCouponType());
        switch (couponType) {
            case FULL_REDUCTION, CASH -> {
                BigDecimal rawDiscount = coupon.getDiscountAmount() == null ? ZERO_AMOUNT : coupon.getDiscountAmount();
                discountAmount = rawDiscount.min(totalOrderAmount).setScale(2, RoundingMode.HALF_UP);
                actualPayAmount = totalOrderAmount.subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);
            }
            case DISCOUNT -> {
                if (coupon.getDiscountRate() == null) {
                    return null;
                }
                actualPayAmount = totalOrderAmount.multiply(coupon.getDiscountRate()).setScale(2, RoundingMode.HALF_UP);
                discountAmount = totalOrderAmount.subtract(actualPayAmount).setScale(2, RoundingMode.HALF_UP);
            }
            default -> {
                return null;
            }
        }
        if (discountAmount.compareTo(ZERO_AMOUNT) <= 0) {
            return null;
        }
        return CouponCalculationVO.builder()
                .userCouponId(coupon.getId())
                .templateId(coupon.getTemplateId())
                .title(coupon.getTitle())
                .thresholdAmount(coupon.getThresholdAmount())
                .discountAmount(discountAmount)
                .actualPayAmount(actualPayAmount.max(ZERO_AMOUNT))
                .validStartTime(coupon.getValidStartTime())
                .validEndTime(coupon.getValidEndTime())
                .build();
    }

    private void expireCouponsByUser(Long userId, LocalDateTime now) {
        List<UserCoupon> expiredCoupons = baseMapper.selectNeedExpireByUser(userId, now);
        for (UserCoupon expiredCoupon : expiredCoupons) {
            expireCoupon(expiredCoupon, now);
        }
    }

    private void expireCouponIfNeeded(Long userCouponId, LocalDateTime now) {
        UserCoupon expiredCoupon = baseMapper.selectNeedExpireById(userCouponId, now);
        if (expiredCoupon != null) {
            expireCoupon(expiredCoupon, now);
        }
    }

    private void expireCoupon(UserCoupon coupon, LocalDateTime now) {
        int rows = baseMapper.expireCoupon(coupon.getId(), coupon.getVersion(), now);
        if (rows > 0) {
            operationLogService.saveLog(coupon, CouponOperationType.EXPIRE,
                    coupon.getStatus(), UserCouponStatus.EXPIRED.getCode(),
                    CouponOperatorType.SYSTEM, null, coupon.getOrderNo(), "优惠券已过期");
        }
    }

    private CouponTemplate requireTemplate(Long templateId) {
        CouponTemplate template = couponTemplateMapper.selectById(templateId);
        if (template == null || Objects.equals(template.getDeleted(), 1)) {
            throw CouponErrorCode.TEMPLATE_NOT_FOUND.toException();
        }
        return template;
    }

    private UserCoupon requireUserCoupon(Long userCouponId) {
        UserCoupon coupon = getById(userCouponId);
        if (coupon == null) {
            throw CouponErrorCode.USER_COUPON_NOT_FOUND.toException();
        }
        return coupon;
    }

    private CouponTemplateStatus resolveTemplateStatus(CouponTemplate template, LocalDateTime now) {
        if (Objects.equals(template.getStatus(), CouponTemplateStatus.PAUSED.getCode())) {
            return CouponTemplateStatus.PAUSED;
        }
        if (Objects.equals(template.getStatus(), CouponTemplateStatus.ENDED.getCode())) {
            return CouponTemplateStatus.ENDED;
        }
        if (template.getIssueEndTime() != null && now.isAfter(template.getIssueEndTime())) {
            return CouponTemplateStatus.ENDED;
        }
        if (template.getIssueStartTime() != null && now.isBefore(template.getIssueStartTime())) {
            return CouponTemplateStatus.NOT_STARTED;
        }
        return CouponTemplateStatus.ACTIVE;
    }

    private boolean supportsMerchant(Long couponMerchantId, Long merchantId) {
        return Objects.equals(couponMerchantId, PLATFORM_MERCHANT_ID) || Objects.equals(couponMerchantId, merchantId);
    }

    private boolean isWithinValidWindow(UserCoupon coupon, LocalDateTime now) {
        return (coupon.getValidStartTime() == null || !now.isBefore(coupon.getValidStartTime()))
                && (coupon.getValidEndTime() == null || !now.isAfter(coupon.getValidEndTime()));
    }

    private UserCouponListItemVO toUserCouponListItemVO(UserCoupon coupon) {
        return UserCouponListItemVO.builder()
                .userCouponId(coupon.getId())
                .templateId(coupon.getTemplateId())
                .merchantId(coupon.getMerchantId())
                .title(coupon.getTitle())
                .couponType(coupon.getCouponType())
                .thresholdAmount(coupon.getThresholdAmount())
                .discountAmount(coupon.getDiscountAmount())
                .discountRate(coupon.getDiscountRate())
                .validStartTime(coupon.getValidStartTime())
                .validEndTime(coupon.getValidEndTime())
                .status(coupon.getStatus())
                .displayStatus(resolveDisplayStatus(coupon.getStatus()))
                .orderNo(coupon.getOrderNo())
                .lockedAt(coupon.getLockedAt())
                .usedAt(coupon.getUsedAt())
                .expiredAt(coupon.getExpiredAt())
                .source(coupon.getSource())
                .createdAt(coupon.getCreatedAt())
                .build();
    }

    private Integer resolveDisplayStatus(Integer status) {
        if (Objects.equals(status, UserCouponStatus.USED.getCode())) {
            return 1;
        }
        if (Objects.equals(status, UserCouponStatus.EXPIRED.getCode())) {
            return 2;
        }
        return 0;
    }

    private CouponType parseCouponType(Integer code) {
        try {
            return CouponType.of(code);
        } catch (IllegalArgumentException exception) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException("优惠券类型不合法");
        }
    }

    private CouponValidType parseValidType(Integer code) {
        try {
            return CouponValidType.of(code);
        } catch (IllegalArgumentException exception) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException("优惠券有效期类型不合法");
        }
    }

    private void validateAmount(BigDecimal totalOrderAmount) {
        if (totalOrderAmount == null || totalOrderAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException("订单金额必须大于0");
        }
    }

    private long normalizePage(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum.longValue();
    }

    private long normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10L;
        }
        return Math.min(pageSize, 100);
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
