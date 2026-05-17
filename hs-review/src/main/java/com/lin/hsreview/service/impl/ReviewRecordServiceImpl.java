package com.lin.hsreview.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hsreview.client.CatalogClient;
import com.lin.hsreview.client.InternalUserClient;
import com.lin.hsreview.client.TradeClient;
import com.lin.hsreview.client.dto.CatalogServiceDTO;
import com.lin.hsreview.client.dto.TradeOrderDTO;
import com.lin.hsreview.client.dto.UserCurrentInfoDTO;
import com.lin.hsreview.client.dto.UserSimpleDTO;
import com.lin.hsreview.domain.dto.AdminReviewQueryDTO;
import com.lin.hsreview.domain.dto.MerchantReviewQueryDTO;
import com.lin.hsreview.domain.dto.ReviewCreateDTO;
import com.lin.hsreview.domain.dto.ReviewQueryDTO;
import com.lin.hsreview.domain.dto.ReviewReplyDTO;
import com.lin.hsreview.domain.po.ReviewMedia;
import com.lin.hsreview.domain.po.ReviewRecord;
import com.lin.hsreview.domain.po.ReviewReply;
import com.lin.hsreview.domain.po.ReviewStatMerchant;
import com.lin.hsreview.domain.po.ReviewStatService;
import com.lin.hsreview.domain.vo.MerchantReviewListItemVO;
import com.lin.hsreview.domain.vo.MerchantReviewStatVO;
import com.lin.hsreview.domain.vo.ReviewCreateVO;
import com.lin.hsreview.domain.vo.ReviewDetailVO;
import com.lin.hsreview.domain.vo.ReviewListItemVO;
import com.lin.hsreview.domain.vo.ReviewReplyVO;
import com.lin.hsreview.domain.vo.ServiceReviewStatVO;
import com.lin.hsreview.enums.ReviewSort;
import com.lin.hsreview.enums.ReviewStatus;
import com.lin.hsreview.exception.ReviewBizException;
import com.lin.hsreview.exception.ReviewErrorCode;
import com.lin.hsreview.mapper.ReviewRecordMapper;
import com.lin.hsreview.response.ApiResponse;
import com.lin.hsreview.response.PageResult;
import com.lin.hsreview.service.IReviewMediaService;
import com.lin.hsreview.service.IReviewRecordService;
import com.lin.hsreview.service.IReviewReplyService;
import com.lin.hsreview.service.IReviewStatMerchantService;
import com.lin.hsreview.service.IReviewStatServiceService;
import com.lin.hsreview.service.ReviewAuthService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewRecordServiceImpl extends ServiceImpl<ReviewRecordMapper, ReviewRecord> implements IReviewRecordService {

    private static final String ORDER_COMPLETED = "COMPLETED";
    private static final int HAS_MEDIA = 1;
    private static final int NO_MEDIA = 0;
    private static final int ANONYMOUS = 1;
    private static final int MEDIA_LIMIT = 9;

    private final ReviewAuthService authService;
    private final TradeClient tradeClient;
    private final CatalogClient catalogClient;
    private final InternalUserClient internalUserClient;
    private final IReviewMediaService reviewMediaService;
    private final IReviewReplyService reviewReplyService;
    private final IReviewStatServiceService reviewStatServiceService;
    private final IReviewStatMerchantService reviewStatMerchantService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewCreateVO createReview(ReviewCreateDTO request) {
        Long userId = authService.requireCurrentUserId();
        TradeOrderDTO order = requireTradeOrder(request.getOrderId());
        if (!Objects.equals(order.getUserId(), userId)) {
            throw ReviewErrorCode.FORBIDDEN.toException();
        }
        if (!ORDER_COMPLETED.equals(order.getStatus())) {
            throw ReviewErrorCode.ORDER_NOT_REVIEWABLE.toException();
        }
        if (lambdaQuery().eq(ReviewRecord::getOrderId, request.getOrderId()).count() > 0) {
            throw ReviewErrorCode.REVIEW_ALREADY_EXISTS.toException();
        }

        List<String> mediaUrls = normalizeMediaUrls(request.getMediaUrls());
        LocalDateTime now = LocalDateTime.now();
        ReviewRecord review = new ReviewRecord()
                .setOrderId(order.getOrderId())
                .setUserId(userId)
                .setMerchantId(order.getMerchantId())
                .setServiceId(order.getServiceId())
                .setOverallScore(request.getOverallScore())
                .setServiceScore(request.getServiceScore())
                .setAttitudeScore(request.getAttitudeScore())
                .setEnvironmentScore(request.getEnvironmentScore())
                .setOnTimeScore(request.getOnTimeScore())
                .setContent(trimToNull(request.getContent()))
                .setHasMedia(mediaUrls.isEmpty() ? NO_MEDIA : HAS_MEDIA)
                .setAnonymousFlag(Integer.valueOf(ANONYMOUS).equals(request.getAnonymousFlag()) ? ANONYMOUS : 0)
                .setStatus(ReviewStatus.VISIBLE.getCode())
                .setCreatedAt(now)
                .setUpdatedAt(now);
        // 创建评价必须先写主表，拿到 reviewId 后才能保存图片明细。
        if (!save(review) || review.getId() == null) {
            throw ReviewErrorCode.SAVE_FAILED.toException();
        }
        saveReviewMedia(review.getId(), mediaUrls, now);
        // 评价发布后实时重算统计，第一版优先保证数据正确。
        refreshServiceStat(review.getServiceId());
        refreshMerchantStat(review.getMerchantId());
        return ReviewCreateVO.builder().reviewId(review.getId()).build();
    }

    @Override
    public PageResult<ReviewListItemVO> queryMyReviews(ReviewQueryDTO request) {
        Long userId = authService.requireCurrentUserId();
        Page<ReviewRecord> page = baseReviewQuery(request)
                .eq(ReviewRecord::getUserId, userId)
                .orderByDesc(ReviewRecord::getCreatedAt)
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));
        return PageResult.of(page, toListItems(page.getRecords(), true));
    }

    @Override
    public ReviewDetailVO getReviewDetail(Long reviewId) {
        ReviewRecord review = requireReview(reviewId);
        UserCurrentInfoDTO currentUser = authService.getCurrentUserOrNull();
        boolean displayRealUser = canSeeRealUser(currentUser, review);
        return toDetailVO(review, displayRealUser);
    }

    @Override
    public PageResult<ReviewListItemVO> queryServiceReviews(Long serviceId, ReviewQueryDTO request) {
        Page<ReviewRecord> page = baseReviewQuery(request)
                .eq(ReviewRecord::getServiceId, serviceId)
                .eq(ReviewRecord::getStatus, ReviewStatus.VISIBLE.getCode())
                .func(query -> applySort(query, ReviewSort.of(request.getSort())))
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));
        return PageResult.of(page, toListItems(page.getRecords(), false));
    }

    @Override
    public PageResult<ReviewListItemVO> queryMerchantReviews(Long merchantId, ReviewQueryDTO request) {
        Page<ReviewRecord> page = baseReviewQuery(request)
                .eq(ReviewRecord::getMerchantId, merchantId)
                .eq(ReviewRecord::getStatus, ReviewStatus.VISIBLE.getCode())
                .orderByDesc(ReviewRecord::getCreatedAt)
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));
        return PageResult.of(page, toListItems(page.getRecords(), false));
    }

    @Override
    public ServiceReviewStatVO getServiceReviewStat(Long serviceId) {
        ReviewStatService stat = reviewStatServiceService.lambdaQuery()
                .eq(ReviewStatService::getServiceId, serviceId)
                .one();
        return toServiceStatVO(stat, serviceId);
    }

    @Override
    public MerchantReviewStatVO getMerchantReviewStat(Long merchantId) {
        ReviewStatMerchant stat = reviewStatMerchantService.lambdaQuery()
                .eq(ReviewStatMerchant::getMerchantId, merchantId)
                .one();
        return toMerchantStatVO(stat, merchantId);
    }

    @Override
    public PageResult<MerchantReviewListItemVO> queryMerchantReviewPage(MerchantReviewQueryDTO request) {
        Long merchantId = authService.requireCurrentMerchantId();
        Set<Long> replyReviewIds = listReplyReviewIds(merchantId);
        if (Boolean.TRUE.equals(request.getHasReply()) && replyReviewIds.isEmpty()) {
            return PageResult.empty(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize()));
        }
        Page<ReviewRecord> page = lambdaQuery()
                .eq(ReviewRecord::getMerchantId, merchantId)
                .eq(request.getServiceId() != null, ReviewRecord::getServiceId, request.getServiceId())
                .eq(request.getScore() != null, ReviewRecord::getOverallScore, request.getScore())
                .in(Boolean.TRUE.equals(request.getHasReply()), ReviewRecord::getId, replyReviewIds)
                .notIn(Boolean.FALSE.equals(request.getHasReply()) && !replyReviewIds.isEmpty(), ReviewRecord::getId, replyReviewIds)
                .orderByDesc(ReviewRecord::getCreatedAt)
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));
        List<ReviewListItemVO> items = toListItems(page.getRecords(), true);
        List<MerchantReviewListItemVO> merchantItems = items.stream()
                .map(this::toMerchantListItem)
                .collect(Collectors.toList());
        return PageResult.of(page, merchantItems);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replyReview(Long reviewId, ReviewReplyDTO request) {
        Long merchantId = authService.requireCurrentMerchantId();
        ReviewRecord review = requireReview(reviewId);
        if (!Objects.equals(review.getMerchantId(), merchantId)) {
            throw ReviewErrorCode.FORBIDDEN.toException();
        }
        if (!ReviewStatus.VISIBLE.getCode().equals(review.getStatus())) {
            throw ReviewErrorCode.REVIEW_HIDDEN.toException();
        }
        if (reviewReplyService.lambdaQuery().eq(ReviewReply::getReviewId, reviewId).count() > 0) {
            throw ReviewErrorCode.REVIEW_REPLY_EXISTS.toException();
        }

        LocalDateTime now = LocalDateTime.now();
        ReviewReply reply = new ReviewReply()
                .setReviewId(reviewId)
                .setMerchantId(merchantId)
                .setContent(trimToNull(request.getContent()))
                .setCreatedAt(now)
                .setUpdatedAt(now);
        // 商家只能新增一条回复，不覆盖用户原评价。
        if (!reviewReplyService.save(reply)) {
            throw ReviewErrorCode.SAVE_FAILED.toException();
        }
    }

    @Override
    public PageResult<ReviewListItemVO> queryAdminReviews(AdminReviewQueryDTO request) {
        authService.requireCurrentAdmin();
        Set<Long> replyReviewIds = listReplyReviewIds(null);
        if (Boolean.TRUE.equals(request.getHasReply()) && replyReviewIds.isEmpty()) {
            return PageResult.empty(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize()));
        }
        String status = normalizeReviewStatus(request.getStatus());
        Page<ReviewRecord> page = lambdaQuery()
                .like(StringUtils.hasText(request.getKeyword()), ReviewRecord::getContent, request.getKeyword())
                .eq(request.getServiceId() != null, ReviewRecord::getServiceId, request.getServiceId())
                .eq(request.getMerchantId() != null, ReviewRecord::getMerchantId, request.getMerchantId())
                .eq(request.getUserId() != null, ReviewRecord::getUserId, request.getUserId())
                .eq(request.getScore() != null, ReviewRecord::getOverallScore, request.getScore())
                .eq(StringUtils.hasText(status), ReviewRecord::getStatus, status)
                .eq(request.getHasMedia() != null, ReviewRecord::getHasMedia, request.getHasMedia())
                .in(Boolean.TRUE.equals(request.getHasReply()), ReviewRecord::getId, replyReviewIds)
                .notIn(Boolean.FALSE.equals(request.getHasReply()) && !replyReviewIds.isEmpty(), ReviewRecord::getId, replyReviewIds)
                .orderByDesc(ReviewRecord::getCreatedAt)
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));
        return PageResult.of(page, toListItems(page.getRecords(), true));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void hideReview(Long reviewId) {
        authService.requireCurrentAdmin();
        updateReviewStatus(reviewId, ReviewStatus.HIDDEN);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void showReview(Long reviewId) {
        authService.requireCurrentAdmin();
        updateReviewStatus(reviewId, ReviewStatus.VISIBLE);
    }

    private com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper<ReviewRecord> baseReviewQuery(ReviewQueryDTO request) {
        return lambdaQuery()
                .eq(request.getScore() != null, ReviewRecord::getOverallScore, request.getScore())
                .eq(request.getHasMedia() != null, ReviewRecord::getHasMedia, request.getHasMedia());
    }

    private void applySort(com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper<ReviewRecord> query, ReviewSort sort) {
        if (sort == ReviewSort.HIGHEST) {
            query.orderByDesc(ReviewRecord::getOverallScore).orderByDesc(ReviewRecord::getCreatedAt);
            return;
        }
        if (sort == ReviewSort.LOWEST) {
            query.orderByAsc(ReviewRecord::getOverallScore).orderByDesc(ReviewRecord::getCreatedAt);
            return;
        }
        query.orderByDesc(ReviewRecord::getCreatedAt);
    }

    private void updateReviewStatus(Long reviewId, ReviewStatus targetStatus) {
        ReviewRecord review = requireReview(reviewId);
        if (targetStatus.getCode().equals(review.getStatus())) {
            return;
        }
        review.setStatus(targetStatus.getCode())
                .setUpdatedAt(LocalDateTime.now());
        // 管理端只做隐藏/恢复，不做物理删除。
        if (!updateById(review)) {
            throw ReviewErrorCode.SAVE_FAILED.toException();
        }
        refreshServiceStat(review.getServiceId());
        refreshMerchantStat(review.getMerchantId());
    }

    private String normalizeReviewStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return null;
        }
        try {
            return ReviewStatus.of(status).getCode();
        } catch (IllegalArgumentException exception) {
            throw ReviewErrorCode.STATUS_INVALID.toException();
        }
    }

    private void saveReviewMedia(Long reviewId, List<String> mediaUrls, LocalDateTime now) {
        if (mediaUrls.isEmpty()) {
            return;
        }
        List<ReviewMedia> mediaList = new ArrayList<>(mediaUrls.size());
        for (int i = 0; i < mediaUrls.size(); i++) {
            mediaList.add(new ReviewMedia()
                    .setReviewId(reviewId)
                    .setMediaUrl(mediaUrls.get(i))
                    .setSort(i)
                    .setCreatedAt(now));
        }
        // 图片明细批量保存，查询列表时再按评价ID批量补齐。
        if (!reviewMediaService.saveBatch(mediaList)) {
            throw ReviewErrorCode.SAVE_FAILED.toException();
        }
    }

    private List<String> normalizeMediaUrls(List<String> mediaUrls) {
        if (CollectionUtils.isEmpty(mediaUrls)) {
            return Collections.emptyList();
        }
        List<String> normalized = mediaUrls.stream()
                .map(this::trimToNull)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (normalized.size() > MEDIA_LIMIT) {
            throw ReviewErrorCode.MEDIA_TOO_MANY.toException();
        }
        return normalized;
    }

    private TradeOrderDTO requireTradeOrder(Long orderId) {
        try {
            ApiResponse<TradeOrderDTO> response = tradeClient.getOrderDetail(orderId);
            if (response == null || response.getData() == null) {
                throw ReviewErrorCode.ORDER_NOT_FOUND.toException();
            }
            return response.getData();
        } catch (FeignException.NotFound exception) {
            throw ReviewErrorCode.ORDER_NOT_FOUND.toException();
        } catch (ReviewBizException exception) {
            throw exception;
        } catch (Exception exception) {
            throw ReviewErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
    }

    private ReviewRecord requireReview(Long reviewId) {
        ReviewRecord review = getById(reviewId);
        if (review == null) {
            throw ReviewErrorCode.REVIEW_NOT_FOUND.toException();
        }
        return review;
    }

    private List<ReviewListItemVO> toListItems(List<ReviewRecord> reviews, boolean displayRealUser) {
        if (CollectionUtils.isEmpty(reviews)) {
            return Collections.emptyList();
        }
        List<Long> reviewIds = reviews.stream().map(ReviewRecord::getId).toList();
        Map<Long, List<String>> mediaMap = listMediaMap(reviewIds);
        Map<Long, ReviewReplyVO> replyMap = listReplyMap(reviewIds);
        Map<Long, UserSimpleDTO> userMap = listUserMap(reviews);
        Map<Long, CatalogServiceDTO> serviceMap = listServiceMap(reviews);
        return reviews.stream()
                .map(review -> toListItemVO(review, mediaMap, replyMap, userMap, serviceMap, displayRealUser))
                .collect(Collectors.toList());
    }

    private ReviewDetailVO toDetailVO(ReviewRecord review, boolean displayRealUser) {
        List<ReviewListItemVO> items = toListItems(List.of(review), displayRealUser);
        ReviewListItemVO item = items.get(0);
        return ReviewDetailVO.builder()
                .reviewId(item.getReviewId())
                .orderId(item.getOrderId())
                .userId(item.getUserId())
                .merchantId(item.getMerchantId())
                .serviceId(item.getServiceId())
                .serviceName(item.getServiceName())
                .coverUrl(item.getCoverUrl())
                .overallScore(item.getOverallScore())
                .serviceScore(item.getServiceScore())
                .attitudeScore(item.getAttitudeScore())
                .environmentScore(item.getEnvironmentScore())
                .onTimeScore(item.getOnTimeScore())
                .content(item.getContent())
                .hasMedia(item.getHasMedia())
                .anonymousFlag(item.getAnonymousFlag())
                .status(item.getStatus())
                .nickname(item.getNickname())
                .avatar(item.getAvatar())
                .mediaUrls(item.getMediaUrls())
                .reply(item.getReply())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .build();
    }

    private ReviewListItemVO toListItemVO(ReviewRecord review,
                                          Map<Long, List<String>> mediaMap,
                                          Map<Long, ReviewReplyVO> replyMap,
                                          Map<Long, UserSimpleDTO> userMap,
                                          Map<Long, CatalogServiceDTO> serviceMap,
                                          boolean displayRealUser) {
        UserSimpleDTO user = userMap.get(review.getUserId());
        CatalogServiceDTO service = serviceMap.get(review.getServiceId());
        boolean anonymous = Integer.valueOf(ANONYMOUS).equals(review.getAnonymousFlag()) && !displayRealUser;
        return ReviewListItemVO.builder()
                .reviewId(review.getId())
                .orderId(review.getOrderId())
                .userId(review.getUserId())
                .merchantId(review.getMerchantId())
                .serviceId(review.getServiceId())
                .serviceName(service == null ? null : service.getServiceName())
                .coverUrl(service == null ? null : service.getCoverUrl())
                .overallScore(review.getOverallScore())
                .serviceScore(review.getServiceScore())
                .attitudeScore(review.getAttitudeScore())
                .environmentScore(review.getEnvironmentScore())
                .onTimeScore(review.getOnTimeScore())
                .content(review.getContent())
                .hasMedia(review.getHasMedia())
                .anonymousFlag(review.getAnonymousFlag())
                .status(review.getStatus())
                .nickname(anonymous ? "匿名用户" : resolveNickname(user, review.getUserId()))
                .avatar(anonymous ? null : user == null ? null : user.getAvatar())
                .mediaUrls(mediaMap.getOrDefault(review.getId(), Collections.emptyList()))
                .reply(replyMap.get(review.getId()))
                .createdAt(review.getCreatedAt())
                .updatedAt(review.getUpdatedAt())
                .build();
    }

    private MerchantReviewListItemVO toMerchantListItem(ReviewListItemVO item) {
        return MerchantReviewListItemVO.builder()
                .reviewId(item.getReviewId())
                .orderId(item.getOrderId())
                .userId(item.getUserId())
                .merchantId(item.getMerchantId())
                .serviceId(item.getServiceId())
                .serviceName(item.getServiceName())
                .coverUrl(item.getCoverUrl())
                .overallScore(item.getOverallScore())
                .serviceScore(item.getServiceScore())
                .attitudeScore(item.getAttitudeScore())
                .environmentScore(item.getEnvironmentScore())
                .onTimeScore(item.getOnTimeScore())
                .content(item.getContent())
                .hasMedia(item.getHasMedia())
                .anonymousFlag(item.getAnonymousFlag())
                .status(item.getStatus())
                .nickname(item.getNickname())
                .avatar(item.getAvatar())
                .mediaUrls(item.getMediaUrls())
                .reply(item.getReply())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .build();
    }

    private Map<Long, List<String>> listMediaMap(List<Long> reviewIds) {
        List<ReviewMedia> mediaList = reviewMediaService.lambdaQuery()
                .in(ReviewMedia::getReviewId, reviewIds)
                .orderByAsc(ReviewMedia::getSort)
                .list();
        return mediaList.stream()
                .collect(Collectors.groupingBy(ReviewMedia::getReviewId,
                        Collectors.mapping(ReviewMedia::getMediaUrl, Collectors.toList())));
    }

    private Map<Long, ReviewReplyVO> listReplyMap(List<Long> reviewIds) {
        List<ReviewReply> replies = reviewReplyService.lambdaQuery()
                .in(ReviewReply::getReviewId, reviewIds)
                .list();
        return replies.stream()
                .collect(Collectors.toMap(ReviewReply::getReviewId, this::toReplyVO, (left, right) -> left));
    }

    private Map<Long, UserSimpleDTO> listUserMap(List<ReviewRecord> reviews) {
        Map<Long, UserSimpleDTO> userMap = new HashMap<>();
        Set<Long> userIds = reviews.stream().map(ReviewRecord::getUserId).collect(Collectors.toSet());
        for (Long userId : userIds) {
            try {
                ApiResponse<UserSimpleDTO> response = internalUserClient.getUserSimple(userId);
                if (response != null && response.getData() != null) {
                    userMap.put(userId, response.getData());
                }
            } catch (Exception ignored) {
                userMap.put(userId, null);
            }
        }
        return userMap;
    }

    private Map<Long, CatalogServiceDTO> listServiceMap(List<ReviewRecord> reviews) {
        Map<Long, CatalogServiceDTO> serviceMap = new HashMap<>();
        Set<Long> serviceIds = reviews.stream().map(ReviewRecord::getServiceId).collect(Collectors.toSet());
        for (Long serviceId : serviceIds) {
            try {
                ApiResponse<CatalogServiceDTO> response = catalogClient.getServiceDetail(serviceId);
                if (response != null && response.getData() != null) {
                    serviceMap.put(serviceId, response.getData());
                }
            } catch (Exception ignored) {
                serviceMap.put(serviceId, null);
            }
        }
        return serviceMap;
    }

    private Set<Long> listReplyReviewIds(Long merchantId) {
        List<ReviewReply> replies = reviewReplyService.lambdaQuery()
                .eq(merchantId != null, ReviewReply::getMerchantId, merchantId)
                .list();
        if (CollectionUtils.isEmpty(replies)) {
            return new HashSet<>();
        }
        return replies.stream().map(ReviewReply::getReviewId).collect(Collectors.toSet());
    }

    private void refreshServiceStat(Long serviceId) {
        List<ReviewRecord> reviews = lambdaQuery()
                .eq(ReviewRecord::getServiceId, serviceId)
                .eq(ReviewRecord::getStatus, ReviewStatus.VISIBLE.getCode())
                .list();
        ReviewStatService stat = reviewStatServiceService.lambdaQuery()
                .eq(ReviewStatService::getServiceId, serviceId)
                .one();
        ReviewStatService newStat = buildServiceStat(serviceId, reviews, stat == null ? null : stat.getId());
        if (stat == null) {
            reviewStatServiceService.save(newStat);
        } else {
            reviewStatServiceService.updateById(newStat);
        }
    }

    private void refreshMerchantStat(Long merchantId) {
        List<ReviewRecord> reviews = lambdaQuery()
                .eq(ReviewRecord::getMerchantId, merchantId)
                .eq(ReviewRecord::getStatus, ReviewStatus.VISIBLE.getCode())
                .list();
        ReviewStatMerchant stat = reviewStatMerchantService.lambdaQuery()
                .eq(ReviewStatMerchant::getMerchantId, merchantId)
                .one();
        ReviewStatMerchant newStat = buildMerchantStat(merchantId, reviews, stat == null ? null : stat.getId());
        if (stat == null) {
            reviewStatMerchantService.save(newStat);
        } else {
            reviewStatMerchantService.updateById(newStat);
        }
    }

    private ReviewStatService buildServiceStat(Long serviceId, List<ReviewRecord> reviews, Long statId) {
        ScoreSummary summary = summarize(reviews);
        return new ReviewStatService()
                .setId(statId)
                .setServiceId(serviceId)
                .setReviewCount(summary.reviewCount())
                .setAvgScore(summary.avgScore())
                .setScore1Count(summary.scoreCount(1))
                .setScore2Count(summary.scoreCount(2))
                .setScore3Count(summary.scoreCount(3))
                .setScore4Count(summary.scoreCount(4))
                .setScore5Count(summary.scoreCount(5))
                .setMediaReviewCount(summary.mediaReviewCount())
                .setUpdatedAt(LocalDateTime.now());
    }

    private ReviewStatMerchant buildMerchantStat(Long merchantId, List<ReviewRecord> reviews, Long statId) {
        ScoreSummary summary = summarize(reviews);
        return new ReviewStatMerchant()
                .setId(statId)
                .setMerchantId(merchantId)
                .setReviewCount(summary.reviewCount())
                .setAvgScore(summary.avgScore())
                .setScore1Count(summary.scoreCount(1))
                .setScore2Count(summary.scoreCount(2))
                .setScore3Count(summary.scoreCount(3))
                .setScore4Count(summary.scoreCount(4))
                .setScore5Count(summary.scoreCount(5))
                .setMediaReviewCount(summary.mediaReviewCount())
                .setUpdatedAt(LocalDateTime.now());
    }

    private ScoreSummary summarize(List<ReviewRecord> reviews) {
        int[] counts = new int[6];
        int mediaReviewCount = 0;
        int totalScore = 0;
        for (ReviewRecord review : reviews) {
            int score = review.getOverallScore() == null ? 0 : review.getOverallScore();
            if (score >= 1 && score <= 5) {
                counts[score]++;
                totalScore += score;
            }
            if (Integer.valueOf(HAS_MEDIA).equals(review.getHasMedia())) {
                mediaReviewCount++;
            }
        }
        int reviewCount = reviews.size();
        BigDecimal avgScore = reviewCount == 0
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(totalScore).divide(BigDecimal.valueOf(reviewCount), 2, RoundingMode.HALF_UP);
        return new ScoreSummary(reviewCount, avgScore, counts, mediaReviewCount);
    }

    private ReviewReplyVO toReplyVO(ReviewReply reply) {
        return ReviewReplyVO.builder()
                .replyId(reply.getId())
                .merchantId(reply.getMerchantId())
                .content(reply.getContent())
                .createdAt(reply.getCreatedAt())
                .updatedAt(reply.getUpdatedAt())
                .build();
    }

    private ServiceReviewStatVO toServiceStatVO(ReviewStatService stat, Long serviceId) {
        if (stat == null) {
            return ServiceReviewStatVO.builder()
                    .serviceId(serviceId)
                    .reviewCount(0)
                    .avgScore(BigDecimal.ZERO.setScale(2))
                    .score1Count(0)
                    .score2Count(0)
                    .score3Count(0)
                    .score4Count(0)
                    .score5Count(0)
                    .mediaReviewCount(0)
                    .build();
        }
        return ServiceReviewStatVO.builder()
                .serviceId(stat.getServiceId())
                .reviewCount(stat.getReviewCount())
                .avgScore(stat.getAvgScore())
                .score1Count(stat.getScore1Count())
                .score2Count(stat.getScore2Count())
                .score3Count(stat.getScore3Count())
                .score4Count(stat.getScore4Count())
                .score5Count(stat.getScore5Count())
                .mediaReviewCount(stat.getMediaReviewCount())
                .updatedAt(stat.getUpdatedAt())
                .build();
    }

    private MerchantReviewStatVO toMerchantStatVO(ReviewStatMerchant stat, Long merchantId) {
        if (stat == null) {
            return MerchantReviewStatVO.builder()
                    .merchantId(merchantId)
                    .reviewCount(0)
                    .avgScore(BigDecimal.ZERO.setScale(2))
                    .score1Count(0)
                    .score2Count(0)
                    .score3Count(0)
                    .score4Count(0)
                    .score5Count(0)
                    .mediaReviewCount(0)
                    .build();
        }
        return MerchantReviewStatVO.builder()
                .merchantId(stat.getMerchantId())
                .reviewCount(stat.getReviewCount())
                .avgScore(stat.getAvgScore())
                .score1Count(stat.getScore1Count())
                .score2Count(stat.getScore2Count())
                .score3Count(stat.getScore3Count())
                .score4Count(stat.getScore4Count())
                .score5Count(stat.getScore5Count())
                .mediaReviewCount(stat.getMediaReviewCount())
                .updatedAt(stat.getUpdatedAt())
                .build();
    }

    private boolean canSeeRealUser(UserCurrentInfoDTO currentUser, ReviewRecord review) {
        if (currentUser == null) {
            return false;
        }
        if (Objects.equals(currentUser.getId(), review.getUserId())) {
            return true;
        }
        if (Objects.equals(currentUser.getMerchantId(), review.getMerchantId())) {
            return true;
        }
        return currentUser.getRoleCodes() != null && currentUser.getRoleCodes().contains("ADMIN");
    }

    private String resolveNickname(UserSimpleDTO user, Long userId) {
        if (user != null && StringUtils.hasText(user.getNickname())) {
            return user.getNickname();
        }
        return "用户" + userId;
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

    private record ScoreSummary(int reviewCount, BigDecimal avgScore, int[] counts, int mediaReviewCount) {
        int scoreCount(int score) {
            return counts[score];
        }
    }
}
