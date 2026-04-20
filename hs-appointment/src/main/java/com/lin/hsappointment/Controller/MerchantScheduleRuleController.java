package com.lin.hsappointment.Controller;

import com.lin.hsappointment.domain.dto.ScheduleRuleCreateDTO;
import com.lin.hsappointment.domain.dto.ScheduleRuleUpdateDTO;
import com.lin.hsappointment.domain.vo.ScheduleRuleVO;
import com.lin.hsappointment.response.ApiResponse;
import com.lin.hsappointment.service.IMerchantScheduleRuleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/merchant/schedules/rules")
@RequiredArgsConstructor
@Api(tags = "商户排班规则")
public class MerchantScheduleRuleController {

    private final IMerchantScheduleRuleService scheduleRuleService;

    @PostMapping
    @ApiOperation("新增排班规则")
    public ApiResponse<ScheduleRuleVO> createRule(@Valid @RequestBody ScheduleRuleCreateDTO request) {
        // 排班规则只绑定当前登录商户，不接收前端传入的 merchantId。
        return ApiResponse.success("新增成功", scheduleRuleService.createRule(request));
    }

    @PutMapping("/{ruleId}")
    @ApiOperation("修改排班规则")
    public ApiResponse<ScheduleRuleVO> updateRule(@PathVariable Long ruleId,
                                                  @Valid @RequestBody ScheduleRuleUpdateDTO request) {
        return ApiResponse.success("修改成功", scheduleRuleService.updateRule(ruleId, request));
    }

    @DeleteMapping("/{ruleId}")
    @ApiOperation("删除排班规则")
    public ApiResponse<Void> deleteRule(@PathVariable Long ruleId) {
        scheduleRuleService.deleteRule(ruleId);
        return ApiResponse.success("删除成功", null);
    }

    @GetMapping
    @ApiOperation("查询排班规则")
    public ApiResponse<List<ScheduleRuleVO>> listRules() {
        return ApiResponse.success("获取成功", scheduleRuleService.listCurrentMerchantRules());
    }
}
