package com.lin.hsreview.Controller;

import com.lin.hsreview.domain.dto.MerchantReviewQueryDTO;
import com.lin.hsreview.domain.dto.ReviewReplyDTO;
import com.lin.hsreview.domain.vo.MerchantReviewListItemVO;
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
@RequestMapping("/merchant/reviews")
@RequiredArgsConstructor
@Api(tags = "商户端评价接口")
public class MerchantReviewController {

    private final IReviewRecordService reviewRecordService;

    @GetMapping
    @ApiOperation("商户评价列表")
    public ApiResponse<PageResult<MerchantReviewListItemVO>> queryMerchantReviews(@Valid MerchantReviewQueryDTO request) {
        // 商户ID从登录态获取，只允许查看自己名下服务的评价。
        return ApiResponse.success("获取成功", reviewRecordService.queryMerchantReviewPage(request));
    }

    @PostMapping("/{reviewId}/reply")
    @ApiOperation("商户回复评价")
    public ApiResponse<Void> replyReview(@PathVariable Long reviewId, @Valid @RequestBody ReviewReplyDTO request) {
        // 一条评价只允许回复一次，避免商户反复覆盖历史回复。
        reviewRecordService.replyReview(reviewId, request);
        return ApiResponse.success("回复成功", null);
    }
}
