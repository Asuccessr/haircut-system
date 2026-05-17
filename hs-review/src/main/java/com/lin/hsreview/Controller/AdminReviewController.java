package com.lin.hsreview.Controller;

import com.lin.hsreview.domain.dto.AdminReviewQueryDTO;
import com.lin.hsreview.domain.vo.ReviewListItemVO;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/reviews")
@RequiredArgsConstructor
@Api(tags = "管理端评价接口")
public class AdminReviewController {

    private final IReviewRecordService reviewRecordService;

    @GetMapping
    @ApiOperation("管理端评价列表")
    public ApiResponse<PageResult<ReviewListItemVO>> queryAdminReviews(@Valid AdminReviewQueryDTO request) {
        // 管理端可查看真实用户信息，并支持按状态筛选隐藏评价。
        return ApiResponse.success("获取成功", reviewRecordService.queryAdminReviews(request));
    }

    @PostMapping("/{reviewId}/hide")
    @ApiOperation("隐藏评价")
    public ApiResponse<Void> hideReview(@PathVariable Long reviewId) {
        // 隐藏只更新状态，不物理删除，方便后续恢复和追溯。
        reviewRecordService.hideReview(reviewId);
        return ApiResponse.success("隐藏成功", null);
    }

    @PostMapping("/{reviewId}/show")
    @ApiOperation("恢复评价")
    public ApiResponse<Void> showReview(@PathVariable Long reviewId) {
        reviewRecordService.showReview(reviewId);
        return ApiResponse.success("恢复成功", null);
    }
}
