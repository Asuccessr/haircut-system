package com.lin.hsreview.Controller;

import com.lin.hsreview.domain.dto.ReviewCreateDTO;
import com.lin.hsreview.domain.dto.ReviewQueryDTO;
import com.lin.hsreview.domain.vo.MerchantReviewStatVO;
import com.lin.hsreview.domain.vo.ReviewCreateVO;
import com.lin.hsreview.domain.vo.ReviewDetailVO;
import com.lin.hsreview.domain.vo.ReviewListItemVO;
import com.lin.hsreview.domain.vo.ServiceReviewStatVO;
import com.lin.hsreview.response.ApiResponse;
import com.lin.hsreview.response.PageResult;
import com.lin.hsreview.service.IReviewRecordService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Api(tags = "用户端评价接口")
public class ReviewController {

    private final IReviewRecordService reviewRecordService;

    @PostMapping("/reviews")
    @ApiOperation("创建评价")
    public ApiResponse<ReviewCreateVO> createReview(@Valid @RequestBody ReviewCreateDTO request) {
        // 创建评价只认当前登录用户和已完成订单，不接收前端传入的用户ID。
        return ApiResponse.success("评价成功", reviewRecordService.createReview(request));
    }

    @GetMapping("/reviews/my")
    @ApiOperation("我的评价列表")
    public ApiResponse<PageResult<ReviewListItemVO>> queryMyReviews(@Valid ReviewQueryDTO request) {
        return ApiResponse.success("获取成功", reviewRecordService.queryMyReviews(request));
    }

    @GetMapping("/reviews/{reviewId}")
    @ApiOperation("评价详情")
    public ApiResponse<ReviewDetailVO> getReviewDetail(@PathVariable Long reviewId) {
        return ApiResponse.success("获取成功", reviewRecordService.getReviewDetail(reviewId));
    }

    @GetMapping("/services/{serviceId}/reviews")
    @ApiOperation("服务评价列表")
    public ApiResponse<PageResult<ReviewListItemVO>> queryServiceReviews(@PathVariable Long serviceId,
                                                                         @Valid ReviewQueryDTO request) {
        // 公开列表只展示可见评价，匿名评价会隐藏真实用户信息。
        return ApiResponse.success("获取成功", reviewRecordService.queryServiceReviews(serviceId, request));
    }

    @GetMapping("/merchant/{merchantId}/reviews")
    @ApiOperation("商户公开评价列表")
    public ApiResponse<PageResult<ReviewListItemVO>> queryMerchantReviews(@PathVariable Long merchantId,
                                                                          @Valid ReviewQueryDTO request) {
        return ApiResponse.success("获取成功", reviewRecordService.queryMerchantReviews(merchantId, request));
    }

    @GetMapping("/services/{serviceId}/review-stat")
    @ApiOperation("服务评分统计")
    public ApiResponse<ServiceReviewStatVO> getServiceReviewStat(@PathVariable Long serviceId) {
        return ApiResponse.success("获取成功", reviewRecordService.getServiceReviewStat(serviceId));
    }

    @GetMapping("/merchant/{merchantId}/review-stat")
    @ApiOperation("商户评分统计")
    public ApiResponse<MerchantReviewStatVO> getMerchantReviewStat(@PathVariable Long merchantId) {
        return ApiResponse.success("获取成功", reviewRecordService.getMerchantReviewStat(merchantId));
    }
}
