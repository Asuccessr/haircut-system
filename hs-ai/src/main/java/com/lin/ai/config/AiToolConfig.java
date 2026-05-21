package com.lin.ai.config;

import com.lin.ai.client.dto.AppointmentDetailDTO;
import com.lin.ai.client.dto.AppointmentListItemDTO;
import com.lin.ai.client.dto.AppointmentSlotDTO;
import com.lin.ai.client.dto.PageResult;
import com.lin.ai.client.dto.ServiceCategoryDTO;
import com.lin.ai.client.dto.ServiceDetailDTO;
import com.lin.ai.client.dto.ServiceListItemDTO;
import com.lin.ai.client.dto.UserCurrentInfoDTO;
import com.lin.ai.domain.dto.AppointmentDetailToolInput;
import com.lin.ai.domain.dto.AppointmentListToolInput;
import com.lin.ai.domain.dto.AvailableSlotsToolInput;
import com.lin.ai.domain.dto.DraftAppointmentToolInput;
import com.lin.ai.domain.dto.ServiceDetailToolInput;
import com.lin.ai.domain.dto.ServiceSearchToolInput;
import com.lin.ai.domain.dto.SubmitAppointmentDraftToolInput;
import com.lin.ai.domain.vo.AiDraftSubmitResult;
import com.lin.ai.domain.vo.AiDraftToolResult;
import com.lin.ai.service.AiCustomerToolService;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class AiToolConfig {

    @Bean
    public ToolCallbackProvider aiToolCallbackProvider(AiCustomerToolService toolService) {
        return ToolCallbackProvider.from(
                FunctionToolCallback.<Void, UserCurrentInfoDTO>builder(
                                "getCurrentUserInfo", toolService::getCurrentUserInfo)
                        .description("查询当前登录用户信息，适合确认昵称、商家身份和 merchantId。")
                        .inputType(Void.class)
                        .build(),
                FunctionToolCallback.<Void, List<ServiceCategoryDTO>>builder(
                                "listServiceCategories", toolService::listServiceCategories)
                        .description("查询服务分类列表，适合先了解可预约服务的大类。")
                        .inputType(Void.class)
                        .build(),
                FunctionToolCallback.<ServiceSearchToolInput, PageResult<ServiceListItemDTO>>builder(
                                "searchServices", toolService::searchServices)
                        .description("按关键字、分类、商家、是否支持上门等条件查询服务列表。")
                        .inputType(ServiceSearchToolInput.class)
                        .build(),
                FunctionToolCallback.<ServiceDetailToolInput, ServiceDetailDTO>builder(
                                "getServiceDetail", toolService::getServiceDetail)
                        .description("按 serviceId 查询服务详情，用于确认价格、时长、是否支持上门和商家信息。")
                        .inputType(ServiceDetailToolInput.class)
                        .build(),
                FunctionToolCallback.<AvailableSlotsToolInput, List<AppointmentSlotDTO>>builder(
                                "getAvailableSlots", toolService::getAvailableSlots)
                        .description("查询某个服务在指定日期的可预约时间段。")
                        .inputType(AvailableSlotsToolInput.class)
                        .build(),
                FunctionToolCallback.<AppointmentListToolInput, PageResult<AppointmentListItemDTO>>builder(
                                "listMyAppointments", toolService::listMyAppointments)
                        .description("查询当前用户自己的预约列表，支持状态、服务和日期范围筛选。")
                        .inputType(AppointmentListToolInput.class)
                        .build(),
                FunctionToolCallback.<AppointmentDetailToolInput, AppointmentDetailDTO>builder(
                                "getAppointmentDetail", toolService::getAppointmentDetail)
                        .description("查询某条预约的详细信息。")
                        .inputType(AppointmentDetailToolInput.class)
                        .build(),
                FunctionToolCallback.<DraftAppointmentToolInput, AiDraftToolResult>builder(
                                "draftAppointment", toolService::draftAppointment)
                        .description("把预约草稿写入会话上下文，可分多次补齐字段，并返回缺失项。")
                        .inputType(DraftAppointmentToolInput.class)
                        .build(),
                FunctionToolCallback.<SubmitAppointmentDraftToolInput, AiDraftSubmitResult>builder(
                                "submitAppointmentDraft", toolService::submitAppointmentDraft)
                        .description("校验并提交当前预约草稿；如果参数中带了新字段，会先合并再提交。")
                        .inputType(SubmitAppointmentDraftToolInput.class)
                        .build()
        );
    }
}
