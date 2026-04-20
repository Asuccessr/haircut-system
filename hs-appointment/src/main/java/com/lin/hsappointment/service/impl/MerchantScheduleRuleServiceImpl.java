package com.lin.hsappointment.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hsappointment.domain.dto.ScheduleRuleCreateDTO;
import com.lin.hsappointment.domain.dto.ScheduleRuleUpdateDTO;
import com.lin.hsappointment.domain.po.MerchantScheduleRule;
import com.lin.hsappointment.domain.vo.ScheduleRuleVO;
import com.lin.hsappointment.enums.ScheduleStatus;
import com.lin.hsappointment.exception.AppointmentErrorCode;
import com.lin.hsappointment.mapper.MerchantScheduleRuleMapper;
import com.lin.hsappointment.service.AppointmentAuthService;
import com.lin.hsappointment.service.IMerchantScheduleRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MerchantScheduleRuleServiceImpl extends ServiceImpl<MerchantScheduleRuleMapper, MerchantScheduleRule> implements IMerchantScheduleRuleService {

    private final AppointmentAuthService authService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleRuleVO createRule(ScheduleRuleCreateDTO request) {
        Long merchantId = authService.requireCurrentMerchantId();
        validateTimeRange(request.getStartTime(), request.getEndTime());
        validateStatus(request.getStatus());

        LocalDateTime now = LocalDateTime.now();
        MerchantScheduleRule rule = new MerchantScheduleRule()
                .setMerchantId(merchantId)
                .setWeekday(request.getWeekday())
                .setStartTime(request.getStartTime())
                .setEndTime(request.getEndTime())
                .setUnitMinutes(request.getUnitMinutes())
                .setStatus(request.getStatus())
                .setCreatedAt(now)
                .setUpdatedAt(now);
        if (!save(rule)) {
            throw AppointmentErrorCode.SAVE_FAILED.toException();
        }
        return toVO(rule);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleRuleVO updateRule(Long ruleId, ScheduleRuleUpdateDTO request) {
        Long merchantId = authService.requireCurrentMerchantId();
        validateTimeRange(request.getStartTime(), request.getEndTime());
        validateStatus(request.getStatus());

        MerchantScheduleRule rule = lambdaQuery()
                .eq(MerchantScheduleRule::getId, ruleId)
                .eq(MerchantScheduleRule::getMerchantId, merchantId)
                .one();
        if (rule == null) {
            throw AppointmentErrorCode.SCHEDULE_NOT_FOUND.toException();
        }

        // 排班只能由当前商户修改自己的规则。
        rule.setWeekday(request.getWeekday())
                .setStartTime(request.getStartTime())
                .setEndTime(request.getEndTime())
                .setUnitMinutes(request.getUnitMinutes())
                .setStatus(request.getStatus())
                .setUpdatedAt(LocalDateTime.now());
        if (!updateById(rule)) {
            throw AppointmentErrorCode.SAVE_FAILED.toException();
        }
        return toVO(rule);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRule(Long ruleId) {
        Long merchantId = authService.requireCurrentMerchantId();
        MerchantScheduleRule rule = lambdaQuery()
                .eq(MerchantScheduleRule::getId, ruleId)
                .eq(MerchantScheduleRule::getMerchantId, merchantId)
                .one();
        if (rule == null) {
            throw AppointmentErrorCode.SCHEDULE_NOT_FOUND.toException();
        }
        if (!removeById(ruleId)) {
            throw AppointmentErrorCode.SAVE_FAILED.toException();
        }
    }

    @Override
    public List<ScheduleRuleVO> listCurrentMerchantRules() {
        Long merchantId = authService.requireCurrentMerchantId();
        return lambdaQuery()
                .eq(MerchantScheduleRule::getMerchantId, merchantId)
                .orderByAsc(MerchantScheduleRule::getWeekday)
                .orderByAsc(MerchantScheduleRule::getStartTime)
                .list()
                .stream()
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    private void validateTimeRange(java.time.LocalTime startTime, java.time.LocalTime endTime) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw AppointmentErrorCode.SCHEDULE_INVALID.toException();
        }
    }

    private void validateStatus(Integer status) {
        if (!ScheduleStatus.ENABLED.getCode().equals(status) && !ScheduleStatus.DISABLED.getCode().equals(status)) {
            throw AppointmentErrorCode.SCHEDULE_INVALID.toException();
        }
    }

    private ScheduleRuleVO toVO(MerchantScheduleRule rule) {
        return ScheduleRuleVO.builder()
                .id(rule.getId())
                .merchantId(rule.getMerchantId())
                .weekday(rule.getWeekday())
                .startTime(rule.getStartTime())
                .endTime(rule.getEndTime())
                .unitMinutes(rule.getUnitMinutes())
                .status(rule.getStatus())
                .createdAt(rule.getCreatedAt())
                .updatedAt(rule.getUpdatedAt())
                .build();
    }
}
