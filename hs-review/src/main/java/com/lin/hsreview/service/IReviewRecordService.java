package com.lin.hsreview.service;

import com.lin.hsreview.domain.po.ReviewRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hsreview.domain.dto.AdminReviewQueryDTO;
import com.lin.hsreview.domain.dto.MerchantReviewQueryDTO;
import com.lin.hsreview.domain.dto.ReviewCreateDTO;
import com.lin.hsreview.domain.dto.ReviewQueryDTO;
import com.lin.hsreview.domain.dto.ReviewReplyDTO;
import com.lin.hsreview.domain.vo.MerchantReviewListItemVO;
import com.lin.hsreview.domain.vo.MerchantReviewStatVO;
import com.lin.hsreview.domain.vo.ReviewCreateVO;
import com.lin.hsreview.domain.vo.ReviewDetailVO;
import com.lin.hsreview.domain.vo.ReviewListItemVO;
import com.lin.hsreview.domain.vo.ServiceReviewStatVO;
import com.lin.hsreview.response.PageResult;

/**
 * <p>
 * 评价主表 服务类
 * </p>
 *
 * @author 霖
 * @since 2026-04-21
 */
public interface IReviewRecordService extends IService<ReviewRecord> {

    ReviewCreateVO createReview(ReviewCreateDTO request);

    PageResult<ReviewListItemVO> queryMyReviews(ReviewQueryDTO request);

    ReviewDetailVO getReviewDetail(Long reviewId);

    PageResult<ReviewListItemVO> queryServiceReviews(Long serviceId, ReviewQueryDTO request);

    PageResult<ReviewListItemVO> queryMerchantReviews(Long merchantId, ReviewQueryDTO request);

    ServiceReviewStatVO getServiceReviewStat(Long serviceId);

    MerchantReviewStatVO getMerchantReviewStat(Long merchantId);

    PageResult<MerchantReviewListItemVO> queryMerchantReviewPage(MerchantReviewQueryDTO request);

    void replyReview(Long reviewId, ReviewReplyDTO request);

    PageResult<ReviewListItemVO> queryAdminReviews(AdminReviewQueryDTO request);

    void hideReview(Long reviewId);

    void showReview(Long reviewId);
}
