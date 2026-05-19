package com.lin.coupon.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.coupon.domain.dto.ClaimCouponDTO;
import com.lin.coupon.domain.dto.MyCouponQueryDTO;
import com.lin.coupon.domain.dto.internal.CouponBestCalculateRequest;
import com.lin.coupon.domain.dto.internal.CouponConsumeRequest;
import com.lin.coupon.domain.dto.internal.CouponLockRequest;
import com.lin.coupon.domain.dto.internal.CouponRollbackRequest;
import com.lin.coupon.domain.dto.internal.CouponSeckillClaimCommand;
import com.lin.coupon.domain.dto.internal.CouponSelectedCalculateRequest;
import com.lin.coupon.domain.po.UserCoupon;
import com.lin.coupon.domain.po.CouponTemplate;
import com.lin.coupon.domain.vo.CouponCalculationVO;
import com.lin.coupon.domain.vo.CouponClaimRequestStatusVO;
import com.lin.coupon.domain.vo.CouponClaimSubmitVO;
import com.lin.coupon.domain.vo.UserCouponListItemVO;
import com.lin.coupon.enums.CouponIssueMode;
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
import com.lin.coupon.service.CouponClaimAsyncService;
import com.lin.coupon.service.ICouponOperationLogService;
import com.lin.coupon.service.IUserCouponService;
import com.lin.coupon.service.MerchantCouponPolicyService;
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
 * 用户优惠券服务实现类
 * <p>
 * 提供优惠券的领取、查询、计算、锁定、核销和回滚等核心业务功能。
 * 支持多种优惠券类型（满减券、折扣券、现金券）和有效期策略（固定时间段、领取后生效）。
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
@Service
@RequiredArgsConstructor
public class UserCouponServiceImpl extends ServiceImpl<UserCouponMapper, UserCoupon> implements IUserCouponService {

    /** 平台商家ID，表示优惠券适用于所有商家 */
    private static final Long PLATFORM_MERCHANT_ID = 0L;
    /** 优惠券来源标识：用户主动领取 */
    private static final String SOURCE_USER_CLAIM = "USER_CLAIM";
    /** 零金额常量，用于金额比较和初始化 */
    private static final BigDecimal ZERO_AMOUNT = new BigDecimal("0.00");

    private final CouponAuthService authService;
    private final CouponTemplateMapper couponTemplateMapper;
    private final ICouponOperationLogService operationLogService;
    private final CouponClaimAsyncService couponClaimAsyncService;
    private final MerchantCouponPolicyService merchantCouponPolicyService;

    /**
     * 用户领取优惠券
     * <p>
     * 业务流程：
     * 1. 验证当前用户身份
     * 2. 自动过期该用户的已过期优惠券
     * 3. 校验优惠券模板状态（是否可领取）
     * 4. 检查用户领取数量限制
     * 5. 扣减模板发放库存（乐观锁）
     * 6. 创建用户优惠券实例
     * 7. 记录操作日志
     * </p>
     *
     * @param request 领取优惠券请求参数，包含模板ID
     * @throws com.lin.coupon.exception 当模板不可用、超出领取限制或库存不足时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CouponClaimSubmitVO claimCoupon(ClaimCouponDTO request) {
        // 获取当前登录用户ID，未登录则抛出异常
        Long userId = authService.requireCurrentUserId();
        LocalDateTime now = LocalDateTime.now();
        // 自动过期该用户所有已过期的优惠券
        expireCouponsByUser(userId, now);

        // 校验优惠券模板是否存在且未删除
        CouponTemplate template = requireTemplate(request.getTemplateId());
        CouponIssueMode issueMode = parseIssueMode(template.getIssueMode());
        // 秒杀券只在接入层做预扣和排队，真正写库交给异步消费者。
        if (issueMode == CouponIssueMode.SECKILL) {
            if (resolveTemplateStatus(template, now) != CouponTemplateStatus.ACTIVE) {
                throw CouponErrorCode.TEMPLATE_STATUS_CONFLICT.toException("当前优惠券模板暂不可领取");
            }
            return couponClaimAsyncService.acceptClaim(userId, template);
        }
        UserCoupon coupon = claimCouponSynchronously(template, userId, now);
        return CouponClaimSubmitVO.builder()
                .accepted(true)
                .requestStatus("SUCCESS")
                .message("优惠券领取成功")
                .userCouponId(coupon.getId())
                .build();
    }

    @Override
    public CouponClaimRequestStatusVO getClaimRequestStatus(String requestId) {
        return couponClaimAsyncService.getRequestStatus(requestId);
    }

    /**
     * 供 RabbitMQ 消费端调用的秒杀落库逻辑。
     * 这里仍然会重新校验模板和限领，确保数据库侧结果正确。
     */
    @Transactional(rollbackFor = Exception.class)
    public UserCoupon processSeckillClaim(CouponSeckillClaimCommand command) {
        LocalDateTime now = LocalDateTime.now();
        expireCouponsByUser(command.getUserId(), now);
        CouponTemplate template = requireTemplate(command.getTemplateId());
        if (resolveTemplateStatus(template, now) != CouponTemplateStatus.ACTIVE) {
            throw CouponErrorCode.TEMPLATE_STATUS_CONFLICT.toException("当前优惠券模板暂不可领取");
        }
        validateReceiveLimit(command.getUserId(), template);
        if (couponTemplateMapper.incrementIssuedStock(template.getId()) == 0) {
            throw CouponErrorCode.OUT_OF_STOCK.toException();
        }
        return persistClaimedCoupon(template, command.getUserId(), now);
    }

    /**
     * 普通券仍然走同步创建用户券的路径。
     */
    private UserCoupon claimCouponSynchronously(CouponTemplate template, Long userId, LocalDateTime now) {
        // 解析模板当前状态，判断是否处于可领取状态
        if (resolveTemplateStatus(template, now) != CouponTemplateStatus.ACTIVE) {
            throw CouponErrorCode.TEMPLATE_STATUS_CONFLICT.toException("当前优惠券模板暂不可领取");
        }
        validateReceiveLimit(userId, template);
        // 原子性增加模板已发放库存，防止超发
        if (couponTemplateMapper.incrementIssuedStock(template.getId()) == 0) {
            throw CouponErrorCode.OUT_OF_STOCK.toException();
        }
        return persistClaimedCoupon(template, userId, now);
    }

    /**
     * 查询我的优惠券列表（分页）
     * <p>
     * 支持按状态筛选：
     * - status=0: 可用（未使用+已锁定）
     * - status=1: 已使用
     * - status=2: 已过期
     * </p>
     *
     * @param request 查询参数，包含页码、每页大小、状态筛选
     * @return 分页结果，包含优惠券列表及分页信息
     */
    @Override
    public PageResult<UserCouponListItemVO> queryMyCoupons(MyCouponQueryDTO request) {
        Long userId = authService.requireCurrentUserId();
        LocalDateTime now = LocalDateTime.now();
        // 查询前先自动过期该用户的已过期优惠券
        expireCouponsByUser(userId, now);
        Long merchantId = request == null ? null : request.getMerchantId();
        boolean allowPlatformCoupons = merchantCouponPolicyService.allowPlatformCoupons(merchantId);

        // 构建分页查询条件
        Page<UserCoupon> page = lambdaQuery()
                .eq(UserCoupon::getUserId, userId)
                .and(merchantId != null, wrapper -> {
                    wrapper.eq(UserCoupon::getMerchantId, merchantId);
                    if (allowPlatformCoupons) {
                        wrapper.or().eq(UserCoupon::getMerchantId, PLATFORM_MERCHANT_ID);
                    }
                })
                // 状态筛选：0表示可用（未使用+已锁定）
                .in(Objects.equals(request.getStatus(), 0),
                        UserCoupon::getStatus,
                        List.of(UserCouponStatus.UNUSED.getCode(), UserCouponStatus.LOCKED.getCode()))
                // 状态筛选：1表示已使用
                .eq(Objects.equals(request.getStatus(), 1), UserCoupon::getStatus, UserCouponStatus.USED.getCode())
                // 状态筛选：2表示已过期
                .eq(Objects.equals(request.getStatus(), 2), UserCoupon::getStatus, UserCouponStatus.EXPIRED.getCode())
                .orderByDesc(UserCoupon::getCreatedAt)
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));

        // 转换为VO对象
        List<UserCouponListItemVO> items = page.getRecords().stream()
                .map(this::toUserCouponListItemVO)
                .collect(Collectors.toList());
        return PageResult.of(page, items);
    }

    /**
     * 计算最优优惠券（自动选择减免金额最大的可用优惠券）
     * <p>
     * 筛选规则：
     * 1. 优惠券必须属于当前用户
     * 2. 优惠券状态为未使用
     * 3. 优惠券在有效期内
     * 4. 优惠券适用于当前商家（平台券或指定商家券）
     * 5. 订单金额满足优惠券使用门槛
     * </p>
     *
     * @param request 计算请求参数，包含用户ID、商家ID、订单总金额
     * @return 最优优惠券的计算结果，包含减免金额、实付金额等；若无可用优惠券则返回null
     */
    @Override
    public CouponCalculationVO calculateBestCoupon(CouponBestCalculateRequest request) {
        validateAmount(request.getTotalOrderAmount());
        LocalDateTime now = LocalDateTime.now();
        boolean allowPlatformCoupons = merchantCouponPolicyService.allowPlatformCoupons(request.getMerchantId());
        // 先自动过期该用户的已过期优惠券
        expireCouponsByUser(request.getUserId(), now);
        // 查询所有可用优惠券，选择减免金额最大的
        return baseMapper.selectApplicableCoupons(request.getUserId(), request.getMerchantId(), now)
                .stream()
                .filter(coupon -> supportsMerchant(coupon.getMerchantId(), request.getMerchantId(), allowPlatformCoupons))
                .map(coupon -> buildCalculation(coupon, request.getTotalOrderAmount(), loadIssueMode(coupon.getTemplateId())))
                .filter(Objects::nonNull)
                // 排序规则：减免金额降序 > 有效期晚的优先 > 用户优惠券ID升序
                .sorted(Comparator.comparing(CouponCalculationVO::getDiscountAmount, Comparator.reverseOrder())
                        .thenComparing(CouponCalculationVO::getValidEndTime, Comparator.nullsLast(LocalDateTime::compareTo))
                        .thenComparing(CouponCalculationVO::getUserCouponId))
                .findFirst()
                .orElse(null);
    }

    /**
     * 计算指定优惠券的优惠金额
     * <p>
     * 与calculateBestCoupon不同，此方法针对特定优惠券进行计算，
     * 若该优惠券不满足使用条件则抛出异常。
     * </p>
     *
     * @param request 计算请求参数，包含用户ID、用户优惠券ID、商家ID、订单总金额
     * @return 指定优惠券的计算结果
     */
    @Override
    public CouponCalculationVO calculateSelectedCoupon(CouponSelectedCalculateRequest request) {
        validateAmount(request.getTotalOrderAmount());
        LocalDateTime now = LocalDateTime.now();
        // 检查并自动过期该优惠券（如果已过期）
        expireCouponIfNeeded(request.getUserCouponId(), now);

        // 校验优惠券是否存在
        UserCoupon coupon = requireUserCoupon(request.getUserCouponId());
        // 校验优惠券归属权
        if (!Objects.equals(coupon.getUserId(), request.getUserId())) {
            throw CouponErrorCode.USER_COUPON_FORBIDDEN.toException();
        }
        // 校验优惠券是否适用于当前商家
        boolean allowPlatformCoupons = merchantCouponPolicyService.allowPlatformCoupons(request.getMerchantId());
        if (!supportsMerchant(coupon.getMerchantId(), request.getMerchantId(), allowPlatformCoupons)) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException("优惠券不适用于当前商家");
        }
        // 校验优惠券状态必须为未使用
        if (!Objects.equals(coupon.getStatus(), UserCouponStatus.UNUSED.getCode())) {
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }
        // 校验优惠券是否在有效期内
        if (!isWithinValidWindow(coupon, now)) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException();
        }
        // 计算优惠金额
        CouponCalculationVO result = buildCalculation(coupon, request.getTotalOrderAmount(), loadIssueMode(coupon.getTemplateId()));
        if (result == null) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException();
        }
        return result;
    }

    /**
     * 锁定优惠券（下单时使用）
     * <p>
     * 将优惠券状态从未使用变更为已锁定，防止被其他订单使用。
     * 支持幂等操作：同一订单重复锁定不会报错。
     * </p>
     *
     * @param request 锁定请求参数，包含用户优惠券ID、订单号
     * @return 锁定成功返回true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean lockCoupon(CouponLockRequest request) {
        LocalDateTime now = LocalDateTime.now();
        String orderNo = trimToNull(request.getOrderNo());
        UserCoupon coupon = requireUserCoupon(request.getUserCouponId());
        // 检查并自动过期该优惠券（如果已过期）
        expireCouponIfNeeded(coupon.getId(), now);
        // 重新查询，确保获取最新状态
        coupon = requireUserCoupon(request.getUserCouponId());

        // 幂等性检查：如果已被当前订单锁定，直接返回成功
        if (Objects.equals(coupon.getStatus(), UserCouponStatus.LOCKED.getCode())
                && Objects.equals(coupon.getOrderNo(), orderNo)) {
            return true;
        }
        // 校验状态必须为未使用
        if (!Objects.equals(coupon.getStatus(), UserCouponStatus.UNUSED.getCode())) {
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }
        // 校验优惠券是否在有效期内
        if (!isWithinValidWindow(coupon, now)) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException();
        }

        // 使用乐观锁更新状态为已锁定
        int rows = baseMapper.lockCoupon(coupon.getId(), orderNo, coupon.getVersion(), now);
        if (rows == 0) {
            // 更新失败，再次检查是否为并发导致的状态变化
            UserCoupon latest = requireUserCoupon(coupon.getId());
            if (Objects.equals(latest.getStatus(), UserCouponStatus.LOCKED.getCode())
                    && Objects.equals(latest.getOrderNo(), orderNo)) {
                return true;
            }
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }
        coupon.setOrderNo(orderNo);
        // 记录锁定操作日志
        operationLogService.saveLog(coupon, CouponOperationType.LOCK,
                UserCouponStatus.UNUSED.getCode(), UserCouponStatus.LOCKED.getCode(),
                CouponOperatorType.TRADE, null, orderNo, "订单锁定优惠券");
        return true;
    }

    /**
     * 核销优惠券（订单支付成功后调用）
     * <p>
     * 将优惠券状态从已锁定变更为已使用，同时增加模板的已使用库存。
     * 支持幂等操作：同一订单重复核销不会报错。
     * </p>
     *
     * @param request 核销请求参数，包含用户优惠券ID、订单号
     * @return 核销成功返回true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean consumeCoupon(CouponConsumeRequest request) {
        LocalDateTime now = LocalDateTime.now();
        String orderNo = trimToNull(request.getOrderNo());
        UserCoupon coupon = requireUserCoupon(request.getUserCouponId());

        // 幂等性检查：如果已被当前订单核销，直接返回成功
        if (Objects.equals(coupon.getStatus(), UserCouponStatus.USED.getCode())
                && Objects.equals(coupon.getOrderNo(), orderNo)) {
            return true;
        }
        // 校验状态必须为已锁定，且订单号匹配
        if (!Objects.equals(coupon.getStatus(), UserCouponStatus.LOCKED.getCode())
                || !Objects.equals(coupon.getOrderNo(), orderNo)) {
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }

        // 使用乐观锁更新状态为已使用
        int rows = baseMapper.consumeCoupon(coupon.getId(), orderNo, coupon.getVersion(), now);
        if (rows == 0) {
            // 更新失败，再次检查是否为并发导致的状态变化
            UserCoupon latest = requireUserCoupon(coupon.getId());
            if (Objects.equals(latest.getStatus(), UserCouponStatus.USED.getCode())
                    && Objects.equals(latest.getOrderNo(), orderNo)) {
                return true;
            }
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }
        // 增加模板已使用库存
        if (couponTemplateMapper.incrementUsedStock(coupon.getTemplateId()) == 0) {
            throw CouponErrorCode.SAVE_FAILED.toException();
        }
        coupon.setOrderNo(orderNo);
        // 记录核销操作日志
        operationLogService.saveLog(coupon, CouponOperationType.CONSUME,
                UserCouponStatus.LOCKED.getCode(), UserCouponStatus.USED.getCode(),
                CouponOperatorType.TRADE, null, orderNo, "订单核销优惠券");
        return true;
    }

    /**
     * 回滚优惠券（订单取消时调用）
     * <p>
     * 将优惠券状态从已锁定恢复为未使用，释放优惠券供其他订单使用。
     * 注意：已核销的优惠券不能回滚。
     * 支持幂等操作：对未锁定的优惠券调用不会报错。
     * </p>
     *
     * @param request 回滚请求参数，包含订单号、回滚原因
     * @return 回滚成功返回true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rollbackCoupon(CouponRollbackRequest request) {
        // 根据订单号查询锁定的优惠券
        String orderNo = trimToNull(request.getOrderNo());
        UserCoupon coupon = baseMapper.selectByOrderNo(orderNo);
        // 若未找到优惠券，视为已成功回滚（幂等）
        if (coupon == null) {
            return true;
        }
        // 已核销的优惠券不能回滚
        if (Objects.equals(coupon.getStatus(), UserCouponStatus.USED.getCode())) {
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException("已核销优惠券不能回滚");
        }
        // 校验状态必须为已锁定
        if (!Objects.equals(coupon.getStatus(), UserCouponStatus.LOCKED.getCode())) {
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }

        // 使用乐观锁更新状态为未使用，清空订单号
        int rows = baseMapper.rollbackCoupon(coupon.getId(), orderNo, coupon.getVersion(), LocalDateTime.now());
        if (rows == 0) {
            // 更新失败，再次检查是否已被其他线程回滚
            UserCoupon latest = getById(coupon.getId());
            if (latest != null && latest.getOrderNo() == null
                    && Objects.equals(latest.getStatus(), UserCouponStatus.UNUSED.getCode())) {
                return true;
            }
            throw CouponErrorCode.USER_COUPON_STATUS_CONFLICT.toException();
        }
        coupon.setOrderNo(orderNo);
        // 记录回滚操作日志
        operationLogService.saveLog(coupon, CouponOperationType.ROLLBACK,
                UserCouponStatus.LOCKED.getCode(), UserCouponStatus.UNUSED.getCode(),
                CouponOperatorType.TRADE, null, orderNo,
                StringUtils.hasText(request.getReason()) ? request.getReason().trim() : "订单取消，释放优惠券");
        return true;
    }

    /**
     * 构建用户优惠券实例
     * <p>
     * 根据优惠券模板和用户信息创建新的用户优惠券记录。
     * 支持两种有效期策略：
     * 1. FIXED_RANGE: 固定时间段（使用模板的startTime和endTime）
     * 2. RECEIVE_DAYS: 领取后生效（从当前时间开始，持续validDays天）
     * </p>
     *
     * @param template 优惠券模板
     * @param userId 用户ID
     * @param now 当前时间
     * @return 构建好的用户优惠券实例
     */
    private UserCoupon buildUserCoupon(CouponTemplate template, Long userId, LocalDateTime now) {
        LocalDateTime validStartTime;
        LocalDateTime validEndTime;
        // 解析有效期类型
        CouponValidType validType = parseValidType(template.getValidType());
        if (validType == CouponValidType.FIXED_RANGE) {
            // 固定时间段：直接使用模板配置的起止时间
            validStartTime = template.getStartTime();
            validEndTime = template.getEndTime();
        } else {
            // 领取后生效：从当前时间开始计算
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

    /**
     * 计算优惠券优惠金额
     * <p>
     * 根据优惠券类型计算具体的减免金额和实付金额：
     * 1. 满减券/现金券：直接减免固定金额
     * 2. 折扣券：按比例打折
     * </p>
     *
     * @param coupon 用户优惠券
     * @param totalOrderAmount 订单总金额
     * @return 计算结果，若不满足使用条件则返回null
     */
    private CouponCalculationVO buildCalculation(UserCoupon coupon, BigDecimal totalOrderAmount, String issueMode) {
        // 获取使用门槛，默认为0
        BigDecimal thresholdAmount = coupon.getThresholdAmount() == null ? ZERO_AMOUNT : coupon.getThresholdAmount();
        // 订单金额必须达到使用门槛
        if (totalOrderAmount.compareTo(thresholdAmount) < 0) {
            return null;
        }

        BigDecimal discountAmount;
        BigDecimal actualPayAmount;
        // 解析优惠券类型
        CouponType couponType = parseCouponType(coupon.getCouponType());
        switch (couponType) {
            // 满减券或现金券：直接减免固定金额
            case FULL_REDUCTION, CASH -> {
                BigDecimal rawDiscount = coupon.getDiscountAmount() == null ? ZERO_AMOUNT : coupon.getDiscountAmount();
                // 减免金额不能超过订单总金额
                discountAmount = rawDiscount.min(totalOrderAmount).setScale(2, RoundingMode.HALF_UP);
                actualPayAmount = totalOrderAmount.subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);
            }
            // 折扣券：按比例打折
            case DISCOUNT -> {
                if (coupon.getDiscountRate() == null) {
                    return null;
                }
                // 实付金额 = 订单金额 × 折扣率
                actualPayAmount = totalOrderAmount.multiply(coupon.getDiscountRate()).setScale(2, RoundingMode.HALF_UP);
                // 减免金额 = 订单金额 - 实付金额
                discountAmount = totalOrderAmount.subtract(actualPayAmount).setScale(2, RoundingMode.HALF_UP);
            }
            default -> {
                return null;
            }
        }
        // 减免金额必须大于0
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
                .issueMode(issueMode)
                .validStartTime(coupon.getValidStartTime())
                .validEndTime(coupon.getValidEndTime())
                .build();
    }

    /**
     * 把通用的用户限领校验抽出来，给同步/异步两条路径复用。
     */
    private void validateReceiveLimit(Long userId, CouponTemplate template) {
        int receivedCount = Optional.ofNullable(baseMapper.countReceivedByUser(userId, template.getId())).orElse(0);
        int receiveLimit = template.getReceiveLimitPerUser() == null ? 1 : template.getReceiveLimitPerUser();
        if (receivedCount >= receiveLimit) {
            throw CouponErrorCode.RECEIVE_LIMIT_REACHED.toException();
        }
    }

    /**
     * 封装用户券落库和日志记录，确保同步/异步路径数据结构完全一致。
     */
    private UserCoupon persistClaimedCoupon(CouponTemplate template, Long userId, LocalDateTime now) {
        UserCoupon coupon = buildUserCoupon(template, userId, now);
        if (!save(coupon)) {
            throw CouponErrorCode.SAVE_FAILED.toException();
        }
        operationLogService.saveLog(coupon, CouponOperationType.CLAIM, null, coupon.getStatus(),
                CouponOperatorType.USER, userId, null, "用户领取优惠券");
        return coupon;
    }

    /**
     * 批量过期指定用户的已过期优惠券
     *
     * @param userId 用户ID
     * @param now 当前时间
     */
    private void expireCouponsByUser(Long userId, LocalDateTime now) {
        List<UserCoupon> expiredCoupons = baseMapper.selectNeedExpireByUser(userId, now);
        for (UserCoupon expiredCoupon : expiredCoupons) {
            expireCoupon(expiredCoupon, now);
        }
    }

    /**
     * 检查并过期单个优惠券（如果已过期）
     *
     * @param userCouponId 用户优惠券ID
     * @param now 当前时间
     */
    private void expireCouponIfNeeded(Long userCouponId, LocalDateTime now) {
        UserCoupon expiredCoupon = baseMapper.selectNeedExpireById(userCouponId, now);
        if (expiredCoupon != null) {
            expireCoupon(expiredCoupon, now);
        }
    }

    /**
     * 执行优惠券过期操作
     * <p>
     * 使用乐观锁更新优惠券状态为已过期，并记录操作日志。
     * 若更新失败（并发场景），则跳过不处理。
     * </p>
     *
     * @param coupon 待过期的优惠券
     * @param now 当前时间
     */
    private void expireCoupon(UserCoupon coupon, LocalDateTime now) {
        int rows = baseMapper.expireCoupon(coupon.getId(), coupon.getVersion(), now);
        if (rows > 0) {
            operationLogService.saveLog(coupon, CouponOperationType.EXPIRE,
                    coupon.getStatus(), UserCouponStatus.EXPIRED.getCode(),
                    CouponOperatorType.SYSTEM, null, coupon.getOrderNo(), "优惠券已过期");
        }
    }

    /**
     * 校验优惠券模板是否存在且未删除
     *
     * @param templateId 模板ID
     * @return 优惠券模板对象
     */
    private CouponTemplate requireTemplate(Long templateId) {
        CouponTemplate template = couponTemplateMapper.selectById(templateId);
        if (template == null || Objects.equals(template.getDeleted(), 1)) {
            throw CouponErrorCode.TEMPLATE_NOT_FOUND.toException();
        }
        return template;
    }

    /**
     * 校验用户优惠券是否存在
     *
     * @param userCouponId 用户优惠券ID
     * @return 用户优惠券对象
     */
    private UserCoupon requireUserCoupon(Long userCouponId) {
        UserCoupon coupon = getById(userCouponId);
        if (coupon == null) {
            throw CouponErrorCode.USER_COUPON_NOT_FOUND.toException();
        }
        return coupon;
    }

    /**
     * 解析优惠券模板的当前状态
     * <p>
     * 状态优先级：暂停 > 已结束 > 未开始 > 进行中
     * </p>
     *
     * @param template 优惠券模板
     * @param now 当前时间
     * @return 模板当前状态枚举
     */
    private CouponTemplateStatus resolveTemplateStatus(CouponTemplate template, LocalDateTime now) {
        // 手动暂停的模板
        if (Objects.equals(template.getStatus(), CouponTemplateStatus.PAUSED.getCode())) {
            return CouponTemplateStatus.PAUSED;
        }
        // 手动结束的模板
        if (Objects.equals(template.getStatus(), CouponTemplateStatus.ENDED.getCode())) {
            return CouponTemplateStatus.ENDED;
        }
        // 超过发放结束时间
        if (template.getIssueEndTime() != null && now.isAfter(template.getIssueEndTime())) {
            return CouponTemplateStatus.ENDED;
        }
        // 未到发放开始时间
        if (template.getIssueStartTime() != null && now.isBefore(template.getIssueStartTime())) {
            return CouponTemplateStatus.NOT_STARTED;
        }
        // 正常进行中
        return CouponTemplateStatus.ACTIVE;
    }

    /**
     * 判断优惠券是否适用于指定商家
     * <p>
     * 平台券（merchantId=0）适用于所有商家，否则仅适用于指定商家。
     * </p>
     *
     * @param couponMerchantId 优惠券绑定的商家ID
     * @param merchantId 当前商家ID
     * @return 是否适用
     */
    private boolean supportsMerchant(Long couponMerchantId, Long merchantId, boolean allowPlatformCoupons) {
        if (Objects.equals(couponMerchantId, PLATFORM_MERCHANT_ID)) {
            return allowPlatformCoupons;
        }
        return Objects.equals(couponMerchantId, merchantId);
    }

    /**
     * 判断优惠券是否在有效期内
     *
     * @param coupon 用户优惠券
     * @param now 当前时间
     * @return 是否在有效期内
     */
    private boolean isWithinValidWindow(UserCoupon coupon, LocalDateTime now) {
        return (coupon.getValidStartTime() == null || !now.isBefore(coupon.getValidStartTime()))
                && (coupon.getValidEndTime() == null || !now.isAfter(coupon.getValidEndTime()));
    }

    /**
     * 将用户优惠券实体转换为列表项VO
     *
     * @param coupon 用户优惠券实体
     * @return 列表项VO
     */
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
                // 转换显示状态：0-可用，1-已使用，2-已过期
                .displayStatus(resolveDisplayStatus(coupon.getStatus()))
                .orderNo(coupon.getOrderNo())
                .lockedAt(coupon.getLockedAt())
                .usedAt(coupon.getUsedAt())
                .expiredAt(coupon.getExpiredAt())
                .source(coupon.getSource())
                .createdAt(coupon.getCreatedAt())
                .build();
    }

    /**
     * 解析显示状态
     * <p>
     * 数据库状态：0-未使用，1-已使用，2-已过期，3-已锁定
     * 前端显示状态：0-可用，1-已使用，2-已过期
     * </p>
     *
     * @param status 数据库存储的状态码
     * @return 前端显示的状态码
     */
    private Integer resolveDisplayStatus(Integer status) {
        if (Objects.equals(status, UserCouponStatus.USED.getCode())) {
            return 1;
        }
        if (Objects.equals(status, UserCouponStatus.EXPIRED.getCode())) {
            return 2;
        }
        // 未使用和已锁定都显示为"可用"
        return 0;
    }

    /**
     * 解析优惠券类型枚举
     *
     * @param code 类型代码
     * @return 优惠券类型枚举
     */
    private CouponType parseCouponType(Integer code) {
        try {
            return CouponType.of(code);
        } catch (IllegalArgumentException exception) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException("优惠券类型不合法");
        }
    }

    /**
     * 解析有效期类型枚举
     *
     * @param code 类型代码
     * @return 有效期类型枚举
     */
    private CouponValidType parseValidType(Integer code) {
        try {
            return CouponValidType.of(code);
        } catch (IllegalArgumentException exception) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException("优惠券有效期类型不合法");
        }
    }

    private CouponIssueMode parseIssueMode(String code) {
        try {
            return CouponIssueMode.of(code);
        } catch (IllegalArgumentException exception) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException("优惠券发放模式不合法");
        }
    }

    private String loadIssueMode(Long templateId) {
        return parseIssueMode(requireTemplate(templateId).getIssueMode()).name();
    }

    /**
     * 校验订单金额
     *
     * @param totalOrderAmount 订单总金额
     */
    private void validateAmount(BigDecimal totalOrderAmount) {
        if (totalOrderAmount == null || totalOrderAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw CouponErrorCode.COUPON_NOT_APPLICABLE.toException("订单金额必须大于0");
        }
    }

    /**
     * 规范化页码（最小值为1）
     *
     * @param pageNum 原始页码
     * @return 规范化后的页码
     */
    private long normalizePage(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum.longValue();
    }

    /**
     * 规范化每页大小（范围1-100，默认10）
     *
     * @param pageSize 原始每页大小
     * @return 规范化后的每页大小
     */
    private long normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10L;
        }
        return Math.min(pageSize, 100);
    }

    /**
     * 去除字符串首尾空格，空字符串转为null
     *
     * @param value 原始字符串
     * @return 处理后的字符串
     */
    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
