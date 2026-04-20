package com.lin.hsappointment.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hsappointment.domain.dto.ScheduleRuleCreateDTO;
import com.lin.hsappointment.domain.dto.ScheduleRuleUpdateDTO;
import com.lin.hsappointment.domain.po.MerchantScheduleRule;
import com.lin.hsappointment.domain.vo.ScheduleRuleVO;

import java.util.List;

public interface IMerchantScheduleRuleService extends IService<MerchantScheduleRule> {

    ScheduleRuleVO createRule(ScheduleRuleCreateDTO request);

    ScheduleRuleVO updateRule(Long ruleId, ScheduleRuleUpdateDTO request);

    void deleteRule(Long ruleId);

    List<ScheduleRuleVO> listCurrentMerchantRules();
}
