package com.lin.ai.service;

import com.lin.ai.client.AppointmentClient;
import com.lin.ai.client.CatalogClient;
import com.lin.ai.client.dto.AppointmentCreateCommand;
import com.lin.ai.client.dto.AppointmentDetailDTO;
import com.lin.ai.client.dto.AppointmentListItemDTO;
import com.lin.ai.client.dto.AppointmentListQueryRequest;
import com.lin.ai.client.dto.AppointmentSlotDTO;
import com.lin.ai.client.dto.AppointmentSlotQueryRequest;
import com.lin.ai.client.dto.PageResult;
import com.lin.ai.client.dto.ServiceCategoryDTO;
import com.lin.ai.client.dto.ServiceDetailDTO;
import com.lin.ai.client.dto.ServiceListItemDTO;
import com.lin.ai.client.dto.ServiceQueryRequest;
import com.lin.ai.client.dto.UserCurrentInfoDTO;
import com.lin.ai.config.FeignTokenHolder;
import com.lin.ai.constant.AiToolContextConstants;
import com.lin.ai.domain.dto.AppointmentDetailToolInput;
import com.lin.ai.domain.dto.AppointmentListToolInput;
import com.lin.ai.domain.dto.AvailableSlotsToolInput;
import com.lin.ai.domain.dto.DraftAppointmentToolInput;
import com.lin.ai.domain.dto.ServiceDetailToolInput;
import com.lin.ai.domain.dto.ServiceSearchToolInput;
import com.lin.ai.domain.dto.SubmitAppointmentDraftToolInput;
import com.lin.ai.domain.vo.AiAppointmentDraftState;
import com.lin.ai.domain.vo.AiDraftSubmitResult;
import com.lin.ai.domain.vo.AiDraftToolResult;
import com.lin.ai.domain.vo.AiRequestTrace;
import com.lin.ai.exception.AiErrorCode;
import com.lin.common.utils.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * AI 客服工具服务类
 * <p>
 * 提供 AI 对话中可调用的工具方法，用于查询用户信息、服务分类、服务详情、预约时段等，
 * 并支持预约草稿的保存和提交。所有工具方法都会记录审计日志到 Redis。
 * </p>
 *
 * @author lin
 * @since 2026-05-20
 */
@Service
@RequiredArgsConstructor
public class AiCustomerToolService {

    /** 目录服务客户端，用于查询服务和分类信息 */
    private final CatalogClient catalogClient;

    /** 预约服务客户端，用于查询和创建预约 */
    private final AppointmentClient appointmentClient;

    /** 预约草稿服务，用于管理会话中的预约草稿状态 */
    private final AiAppointmentDraftService appointmentDraftService;

    /** AI 聊天 Redis 服务，用于存储和清理会话数据 */
    private final AiChatRedisService chatRedisService;

    /** AI 聊天审计服务，用于记录工具调用日志 */
    private final AiChatAuditService chatAuditService;

    /**
     * 获取当前登录用户信息
     * <p>
     * 从 ToolContext 中提取当前用户信息，用于确认用户身份、昵称、商家身份等。
     * </p>
     *
     * @param unused      未使用的参数（保留用于 FunctionToolCallback 签名兼容）
     * @param toolContext AI 工具上下文，包含会话信息和用户数据
     * @return 当前用户信息 DTO
     */
    public UserCurrentInfoDTO getCurrentUserInfo(Void unused, ToolContext toolContext) {
        bindTokenFromContext(toolContext);
        try {
            UserCurrentInfoDTO currentUser = getCurrentUserFromContext(toolContext);
            this.chatAuditService.saveToolMessage(getTrace(toolContext), "getCurrentUserInfo", currentUser);
            return currentUser;
        } finally {
            FeignTokenHolder.clear();
        }
    }

    /**
     * 查询服务分类列表
     * <p>
     * 返回所有可用的服务分类，帮助 AI 了解可预约服务的大类，便于引导用户选择。
     * </p>
     *
     * @param unused      未使用的参数（保留用于 FunctionToolCallback 签名兼容）
     * @param toolContext AI 工具上下文
     * @return 服务分类列表，如果查询失败则返回空列表
     */
    public List<ServiceCategoryDTO> listServiceCategories(Void unused, ToolContext toolContext) {
        bindTokenFromContext(toolContext);
        try {
            List<ServiceCategoryDTO> categories = requireData(
                    this.catalogClient.listServiceCategories(), "查询服务分类失败");
            this.chatAuditService.saveToolMessage(getTrace(toolContext), "listServiceCategories", categories);
            return categories == null ? Collections.emptyList() : categories;
        } finally {
            FeignTokenHolder.clear();
        }
    }

    /**
     * 搜索服务列表
     * <p>
     * 根据关键字、分类 ID、商家 ID、是否支持上门等条件分页查询服务列表。
     * 默认每页返回 5 条记录，便于 AI 逐步展示给用户。
     * </p>
     *
     * @param input       搜索条件输入，包含关键字、分类、商家、排序等
     * @param toolContext AI 工具上下文
     * @return 分页的服务列表结果
     */
    public PageResult<ServiceListItemDTO> searchServices(ServiceSearchToolInput input, ToolContext toolContext) {
        bindTokenFromContext(toolContext);
        try {
            ServiceQueryRequest request = new ServiceQueryRequest();
            request.setPageNum(input == null || input.getPageNum() == null ? 1 : input.getPageNum());
            request.setPageSize(input == null || input.getPageSize() == null ? 5 : input.getPageSize());
            if (input != null) {
                request.setKeyword(input.getKeyword());
                request.setCategoryId(input.getCategoryId());
                request.setMerchantId(input.getMerchantId());
                request.setSupportHomeService(input.getSupportHomeService());
                request.setSort(input.getSort());
            }
            PageResult<ServiceListItemDTO> result = requireData(
                    this.catalogClient.searchServices(request), "查询服务列表失败");
            this.chatAuditService.saveToolMessage(getTrace(toolContext), "searchServices", result);
            return result;
        } finally {
            FeignTokenHolder.clear();
        }
    }

    /**
     * 查询服务详情
     * <p>
     * 根据服务 ID 获取服务的详细信息，包括价格、时长、是否支持上门、商家信息等，
     * 用于 AI 向用户确认具体服务内容。
     * </p>
     *
     * @param input       服务详情查询输入，必须包含 serviceId
     * @param toolContext AI 工具上下文
     * @return 服务详情 DTO
     */
    public ServiceDetailDTO getServiceDetail(ServiceDetailToolInput input, ToolContext toolContext) {
        if (input == null || input.getServiceId() == null) {
            throw AiErrorCode.INVALID_TOOL_ARGUMENT.toException("缺少 serviceId");
        }
        bindTokenFromContext(toolContext);
        try {
            ServiceDetailDTO result = requireData(
                    this.catalogClient.getServiceDetail(input.getServiceId()), "查询服务详情失败");
            this.chatAuditService.saveToolMessage(getTrace(toolContext), "getServiceDetail", result);
            return result;
        } finally {
            FeignTokenHolder.clear();
        }
    }

    /**
     * 查询可预约时间段
     * <p>
     * 根据服务 ID 和预约日期，查询该服务在指定日期的所有可预约时间段，
     * 帮助用户选择合适的预约时间。
     * </p>
     *
     * @param input       可预约时段查询输入，必须包含 serviceId 和 appointmentDate
     * @param toolContext AI 工具上下文
     * @return 可预约时间段列表，如果查询失败则返回空列表
     */
    public List<AppointmentSlotDTO> getAvailableSlots(AvailableSlotsToolInput input, ToolContext toolContext) {
        if (input == null || input.getServiceId() == null || input.getAppointmentDate() == null) {
            throw AiErrorCode.INVALID_TOOL_ARGUMENT.toException("缺少 serviceId 或 appointmentDate");
        }
        bindTokenFromContext(toolContext);
        try {
            AppointmentSlotQueryRequest request = new AppointmentSlotQueryRequest();
            request.setServiceId(input.getServiceId());
            request.setAppointmentDate(input.getAppointmentDate());
            List<AppointmentSlotDTO> result = requireData(
                    this.appointmentClient.getAvailableSlots(request), "查询可预约时间段失败");
            this.chatAuditService.saveToolMessage(getTrace(toolContext), "getAvailableSlots", result);
            return result == null ? Collections.emptyList() : result;
        } finally {
            FeignTokenHolder.clear();
        }
    }

    /**
     * 查询我的预约列表
     * <p>
     * 分页查询当前用户的预约列表，支持按状态、服务 ID、日期范围筛选，
     * 帮助用户查看历史预约和即将进行的预约。
     * </p>
     *
     * @param input       预约列表查询输入，包含分页、状态、服务等筛选条件
     * @param toolContext AI 工具上下文
     * @return 分页的预约列表结果
     */
    public PageResult<AppointmentListItemDTO> listMyAppointments(AppointmentListToolInput input, ToolContext toolContext) {
        bindTokenFromContext(toolContext);
        try {
            AppointmentListQueryRequest request = new AppointmentListQueryRequest();
            request.setPageNum(input == null || input.getPageNum() == null ? 1 : input.getPageNum());
            request.setPageSize(input == null || input.getPageSize() == null ? 5 : input.getPageSize());
            if (input != null) {
                request.setStatus(input.getStatus());
                request.setServiceId(input.getServiceId());
                request.setStartDate(input.getStartDate());
                request.setEndDate(input.getEndDate());
            }
            PageResult<AppointmentListItemDTO> result = requireData(
                    this.appointmentClient.listMyAppointments(request), "查询预约列表失败");
            this.chatAuditService.saveToolMessage(getTrace(toolContext), "listMyAppointments", result);
            return result;
        } finally {
            FeignTokenHolder.clear();
        }
    }

    /**
     * 查询预约详情
     * <p>
     * 根据预约 ID 获取某条预约的详细信息，包括服务、时间、状态、商家等，
     * 用于用户确认或修改预约。
     * </p>
     *
     * @param input       预约详情查询输入，必须包含 appointmentId
     * @param toolContext AI 工具上下文
     * @return 预约详情 DTO
     */
    public AppointmentDetailDTO getAppointmentDetail(AppointmentDetailToolInput input, ToolContext toolContext) {
        if (input == null || input.getAppointmentId() == null) {
            throw AiErrorCode.INVALID_TOOL_ARGUMENT.toException("缺少 appointmentId");
        }
        bindTokenFromContext(toolContext);
        try {
            AppointmentDetailDTO result = requireData(
                    this.appointmentClient.getAppointmentDetail(input.getAppointmentId()), "查询预约详情失败");
            this.chatAuditService.saveToolMessage(getTrace(toolContext), "getAppointmentDetail", result);
            return result;
        } finally {
            FeignTokenHolder.clear();
        }
    }

    /**
     * 保存预约草稿
     * <p>
     * 将用户提供的预约信息保存到会话上下文中作为草稿，支持分多次补齐字段。
     * 每次调用会合并新字段并返回缺失项提示，直到所有必填字段齐全。
     * </p>
     *
     * @param input       预约草稿输入，包含部分或全部预约字段
     * @param toolContext AI 工具上下文，用于获取会话 ID
     * @return 草稿保存结果，包含当前草稿状态和缺失字段提示
     */
    public AiDraftToolResult draftAppointment(DraftAppointmentToolInput input, ToolContext toolContext) {
        String sessionId = requireSessionId(toolContext);
        // draftAppointment 只操作 Redis，不调用 Feign，无需设置 Token
        AiDraftToolResult result = this.appointmentDraftService.saveDraft(sessionId,
                input == null ? new DraftAppointmentToolInput() : input);
        this.chatAuditService.saveToolMessage(getTrace(toolContext), "draftAppointment", result);
        return result;
    }

    /**
     * 提交预约草稿
     * <p>
     * 校验当前会话中的预约草稿，如果参数中带了新字段会先合并再校验。
     * 校验通过后调用预约服务创建正式预约，并清除 Redis 中的草稿数据。
     * </p>
     *
     * @param input       提交预约输入，可选包含补充字段
     * @param toolContext AI 工具上下文，用于获取会话 ID
     * @return 提交结果，包含成功标志、提示消息和预约详情
     */
    public AiDraftSubmitResult submitAppointmentDraft(SubmitAppointmentDraftToolInput input, ToolContext toolContext) {
        String sessionId = requireSessionId(toolContext);
        AiAppointmentDraftState state = this.appointmentDraftService.mergeDraft(sessionId,
                input == null ? new SubmitAppointmentDraftToolInput() : input);
        // 在调用任何 Feign 接口（包括 validateAndBuildCreateCommand 内部的服务详情查询）之前先绑定 Token
        bindTokenFromContext(toolContext);
        try {
            AppointmentCreateCommand command = this.appointmentDraftService.validateAndBuildCreateCommand(state);
            AppointmentDetailDTO appointment = requireData(
                    this.appointmentClient.createAppointment(command), "提交预约失败");
            this.chatRedisService.clearDraft(sessionId);
            AiDraftSubmitResult result = AiDraftSubmitResult.builder()
                    .success(true)
                    .message("预约已提交成功")
                    .appointment(appointment)
                    .draft(null)
                    .build();
            this.chatAuditService.saveToolMessage(getTrace(toolContext), "submitAppointmentDraft", result);
            return result;
        } finally {
            FeignTokenHolder.clear();
        }
    }

    /**
     * 从工具上下文中提取当前用户信息
     *
     * @param toolContext AI 工具上下文
     * @return 当前用户信息 DTO
     */
    private UserCurrentInfoDTO getCurrentUserFromContext(ToolContext toolContext) {
        Object userObject = toolContext.getContext().get(AiToolContextConstants.CURRENT_USER);
        if (userObject instanceof UserCurrentInfoDTO currentUser) {
            return currentUser;
        }
        throw AiErrorCode.USER_NOT_LOGIN.toException();
    }

    /**
     * 从工具上下文中提取请求追踪信息
     *
     * @param toolContext AI 工具上下文
     * @return 请求追踪对象，如果不存在则返回 null
     */
    private AiRequestTrace getTrace(ToolContext toolContext) {
        Object traceObject = toolContext.getContext().get(AiToolContextConstants.REQUEST_TRACE);
        return traceObject instanceof AiRequestTrace trace ? trace : null;
    }

    /**
     * 从工具上下文中获取必需的会话 ID
     *
     * @param toolContext AI 工具上下文
     * @return 会话 ID
     */
    private String requireSessionId(ToolContext toolContext) {
        AiRequestTrace trace = getTrace(toolContext);
        if (trace == null || trace.getSessionId() == null) {
            throw AiErrorCode.INVALID_TOOL_ARGUMENT.toException("缺少会话上下文");
        }
        return trace.getSessionId();
    }

    /**
     * 将 ToolContext 中的 Authorization Token 设置到当前线程，供 Feign 拦截器使用。
     * <p>
     * Tool Calling 运行在 Reactor/异步线程中，无法通过 RequestContextHolder 获取原始请求，
     * 因此通过 FeignTokenHolder 在线程级别传递 Token。
     * 调用完成后必须调用 {@link FeignTokenHolder#clear()} 清除，防止内存泄漏。
     * </p>
     *
     * @param toolContext AI 工具上下文
     */
    private void bindTokenFromContext(ToolContext toolContext) {
        Object tokenObj = toolContext.getContext().get(AiToolContextConstants.AUTH_TOKEN);
        if (tokenObj instanceof String token && !token.isBlank()) {
            FeignTokenHolder.set(token);
        }
    }

    /**
     * 校验远程服务响应并提取数据
     * <p>
     * 统一处理 Feign 客户端返回的 ApiResponse，如果响应失败则抛出异常。
     * </p>
     *
     * @param response 远程服务响应
     * @param message  错误提示消息
     * @param <T>      数据类型
     * @return 响应中的数据
     */
    private <T> T requireData(ApiResponse<T> response, String message) {
        if (response == null || !Integer.valueOf(200).equals(response.getCode())) {
            throw AiErrorCode.REMOTE_SERVICE_ERROR.toException(response == null ? message : response.getMessage());
        }
        return response.getData();
    }
}
