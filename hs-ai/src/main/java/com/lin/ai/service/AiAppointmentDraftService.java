package com.lin.ai.service;

import com.lin.ai.client.CatalogClient;
import com.lin.ai.client.dto.AppointmentCreateCommand;
import com.lin.ai.client.dto.ServiceDetailDTO;
import com.lin.ai.domain.dto.DraftAppointmentToolInput;
import com.lin.ai.domain.dto.SubmitAppointmentDraftToolInput;
import com.lin.ai.domain.vo.AiAppointmentDraftState;
import com.lin.ai.domain.vo.AiAppointmentDraftViewVO;
import com.lin.ai.domain.vo.AiDraftToolResult;
import com.lin.ai.exception.AiErrorCode;
import com.lin.common.utils.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 预约草稿管理服务类
 * <p>
 * 负责管理用户在 AI 对话过程中的预约草稿，支持分多次补齐预约信息。
 * 主要功能包括：
 * </p>
 * <ul>
 *   <li>保存和合并预约草稿到 Redis</li>
 *   <li>校验草稿完整性（必填字段、手机号格式、上门服务资格等）</li>
 *   <li>构建预约创建命令</li>
 *   <li>生成草稿视图和缺失字段提示</li>
 * </ul>
 * <p>
 * 草稿以 sessionId 为键存储在 Redis 中，会话结束后自动过期。
 * </p>
 *
 * @author lin
 * @since 2026-05-20
 */
@Service
@RequiredArgsConstructor
public class AiAppointmentDraftService {

    /** AI 聊天 Redis 服务，用于存储和读取草稿数据 */
    private final AiChatRedisService chatRedisService;

    /** 目录服务客户端，用于查询服务详情（验证上门服务资格） */
    private final CatalogClient catalogClient;

    /**
     * 保存预约草稿
     * <p>
     * 将用户提供的预约信息合并到当前会话的草稿中，并返回更新结果。
     * 支持部分字段更新，未提供的字段保持原值不变。
     * </p>
     *
     * @param sessionId 会话 ID
     * @param input     预约草稿输入，包含部分或全部预约字段
     * @return 草稿保存结果，包含是否齐全、缺失字段和完整草稿视图
     */
    public AiDraftToolResult saveDraft(String sessionId, DraftAppointmentToolInput input) {
        AiAppointmentDraftState state = mergeDraft(sessionId, input);
        return buildDraftResult(state, "预约草稿已更新");
    }

    /**
     * 合并预约草稿（使用 DraftAppointmentToolInput）
     * <p>
     * 从 Redis 中获取现有草稿，将新提供的字段合并进去，然后保存回 Redis。
     * 如果草稿不存在则创建新的草稿对象。
     * </p>
     *
     * @param sessionId 会话 ID
     * @param input     预约草稿输入
     * @return 合并后的草稿状态对象
     */
    public AiAppointmentDraftState mergeDraft(String sessionId, DraftAppointmentToolInput input) {
        AiAppointmentDraftState state = this.chatRedisService.getDraft(sessionId);
        if (state == null) {
            state = new AiAppointmentDraftState();
        }
        mergeState(state, input.getServiceId(), input.getAppointmentDate(), input.getStartTime(),
                input.getIsHomeService(), input.getAddressId(), input.getAddressSnapshot(),
                input.getContactName(), input.getContactPhone(), input.getUserRemark());
        state.setUpdatedAt(LocalDateTime.now());
        this.chatRedisService.saveDraft(sessionId, state);
        return state;
    }

    /**
     * 合并预约草稿（使用 SubmitAppointmentDraftToolInput）
     * <p>
     * 与 {@link #mergeDraft(String, DraftAppointmentToolInput)} 类似，
     * 但使用的是提交预约时的输入类型，两者字段相同，只是语义不同。
     * </p>
     *
     * @param sessionId 会话 ID
     * @param input     提交预约输入
     * @return 合并后的草稿状态对象
     */
    public AiAppointmentDraftState mergeDraft(String sessionId, SubmitAppointmentDraftToolInput input) {
        AiAppointmentDraftState state = this.chatRedisService.getDraft(sessionId);
        if (state == null) {
            state = new AiAppointmentDraftState();
        }
        mergeState(state, input.getServiceId(), input.getAppointmentDate(), input.getStartTime(),
                input.getIsHomeService(), input.getAddressId(), input.getAddressSnapshot(),
                input.getContactName(), input.getContactPhone(), input.getUserRemark());
        state.setUpdatedAt(LocalDateTime.now());
        this.chatRedisService.saveDraft(sessionId, state);
        return state;
    }

    /**
     * 校验并构建预约创建命令
     * <p>
     * 在提交预约前调用，执行以下校验：
     * </p>
     * <ol>
     *   <li>检查草稿是否存在</li>
     *   <li>收集缺失的必填字段（serviceId、appointmentDate、startTime 等）</li>
     *   <li>如果是上门服务，验证联系电话格式（11 位手机号）</li>
     *   <li>如果是上门服务，调用目录服务验证该服务是否支持上门</li>
     *   <li>所有校验通过后，构建 AppointmentCreateCommand 对象</li>
     * </ol>
     *
     * @param state 预约草稿状态对象
     * @return 预约创建命令，可直接传递给预约微服务
     */
    public AppointmentCreateCommand validateAndBuildCreateCommand(AiAppointmentDraftState state) {
        if (state == null) {
            throw AiErrorCode.INVALID_APPOINTMENT_DRAFT.toException("还没有可提交的预约草稿");
        }
        
        // 1. 检查缺失字段
        List<String> missingFields = collectMissingFields(state);
        if (!missingFields.isEmpty()) {
            throw AiErrorCode.INVALID_APPOINTMENT_DRAFT
                    .toException("预约信息还不完整，缺少：" + String.join("、", missingFields));
        }
        
        // 2. 校验手机号格式
        if (StringUtils.hasText(state.getContactPhone())
                && !state.getContactPhone().matches("^1[3-9]\\d{9}$")) {
            throw AiErrorCode.INVALID_APPOINTMENT_DRAFT.toException("联系电话格式不正确");
        }
        
        // 3. 如果是上门服务，验证服务是否支持上门
        if (Integer.valueOf(1).equals(state.getIsHomeService())) {
            ServiceDetailDTO serviceDetail = requireServiceDetail(state.getServiceId());
            if (!Integer.valueOf(1).equals(serviceDetail.getSupportHomeService())) {
                throw AiErrorCode.INVALID_HOME_SERVICE.toException();
            }
        }
        
        // 4. 构建预约创建命令
        AppointmentCreateCommand command = new AppointmentCreateCommand();
        command.setServiceId(state.getServiceId());
        command.setAppointmentDate(state.getAppointmentDate());
        command.setStartTime(state.getStartTime());
        command.setIsHomeService(state.getIsHomeService());
        command.setAddressId(state.getAddressId());
        command.setAddressSnapshot(state.getAddressSnapshot());  // 地址快照，防止地址修改导致不一致
        command.setContactName(state.getContactName());
        command.setContactPhone(state.getContactPhone());
        command.setUserRemark(state.getUserRemark());  // 用户备注信息
        return command;
    }

    /**
     * 构建草稿视图对象
     * <p>
     * 将草稿状态转换为前端展示的视图对象，包含所有字段值和缺失字段列表。
     * ready 字段标识草稿是否已齐全，可以直接提交。
     * </p>
     *
     * @param state 预约草稿状态对象
     * @return 草稿视图对象，如果 state 为 null 则返回 null
     */
    public AiAppointmentDraftViewVO buildDraftView(AiAppointmentDraftState state) {
        if (state == null) {
            return null;
        }
        List<String> missingFields = collectMissingFields(state);
        return AiAppointmentDraftViewVO.builder()
                .serviceId(state.getServiceId())
                .appointmentDate(state.getAppointmentDate())
                .startTime(state.getStartTime())
                .isHomeService(state.getIsHomeService())
                .addressId(state.getAddressId())
                .addressSnapshot(state.getAddressSnapshot())
                .contactName(state.getContactName())
                .contactPhone(state.getContactPhone())
                .userRemark(state.getUserRemark())
                .ready(missingFields.isEmpty())  // 是否已齐全，可以提交
                .missingFields(missingFields)  // 缺失字段列表
                .updatedAt(state.getUpdatedAt())
                .build();
    }

    /**
     * 构建草稿工具结果
     * <p>
     * 根据草稿状态生成工具调用结果，包含：
     * </p>
     * <ul>
     *   <li>ready：是否已齐全</li>
     *   <li>message：友好的提示信息（包含缺失字段）</li>
     *   <li>missingFields：缺失字段列表</li>
     *   <li>draft：完整草稿视图</li>
     * </ul>
     *
     * @param state          预约草稿状态对象
     * @param successMessage 成功时的基础提示消息
     * @return 草稿工具结果对象
     */
    private AiDraftToolResult buildDraftResult(AiAppointmentDraftState state, String successMessage) {
        AiAppointmentDraftViewVO draftView = buildDraftView(state);
        boolean ready = draftView != null && Boolean.TRUE.equals(draftView.getReady());
        String message = ready
                ? "预约信息已齐全，可以继续提交"
                : successMessage + "，还缺：" + String.join("、", draftView.getMissingFields());
        return AiDraftToolResult.builder()
                .ready(ready)
                .message(message)
                .missingFields(draftView == null ? List.of() : draftView.getMissingFields())
                .draft(draftView)
                .build();
    }

    /**
     * 收集缺失的必填字段
     * <p>
     * 根据草稿状态检查哪些必填字段还未填写：
     * </p>
     * <ul>
     *   <li>基础必填：serviceId、appointmentDate、startTime</li>
     *   <li>上门服务额外必填：address（addressId 或 addressSnapshot）、contactName、contactPhone</li>
     * </ul>
     *
     * @param state 预约草稿状态对象
     * @return 缺失字段名称列表
     */
    private List<String> collectMissingFields(AiAppointmentDraftState state) {
        List<String> missingFields = new ArrayList<>();
        if (state.getServiceId() == null) {
            missingFields.add("serviceId");
        }
        if (state.getAppointmentDate() == null) {
            missingFields.add("appointmentDate");
        }
        if (state.getStartTime() == null) {
            missingFields.add("startTime");
        }
        // 如果是上门服务，需要额外检查地址和联系人信息
        if (Integer.valueOf(1).equals(state.getIsHomeService())) {
            if (state.getAddressId() == null && !StringUtils.hasText(state.getAddressSnapshot())) {
                missingFields.add("address");
            }
            if (!StringUtils.hasText(state.getContactName())) {
                missingFields.add("contactName");
            }
            if (!StringUtils.hasText(state.getContactPhone())) {
                missingFields.add("contactPhone");
            }
        }
        return missingFields;
    }

    /**
     * 合并草稿状态
     * <p>
     * 将新提供的字段值合并到草稿状态中，只覆盖非 null / 非空的字段。
     * 这样支持分多次调用逐步补齐预约信息。
     * </p>
     *
     * @param state           草稿状态对象（会被修改）
     * @param serviceId       服务 ID
     * @param appointmentDate 预约日期
     * @param startTime       预约开始时间
     * @param isHomeService   是否上门服务（1=是，0=否）
     * @param addressId       地址 ID
     * @param addressSnapshot 地址快照字符串
     * @param contactName     联系人姓名
     * @param contactPhone    联系电话
     * @param userRemark      用户备注
     */
    private void mergeState(AiAppointmentDraftState state, Long serviceId,
                            java.time.LocalDate appointmentDate, java.time.LocalTime startTime,
                            Integer isHomeService, Long addressId, String addressSnapshot,
                            String contactName, String contactPhone, String userRemark) {
        if (serviceId != null) {
            state.setServiceId(serviceId);
        }
        if (appointmentDate != null) {
            state.setAppointmentDate(appointmentDate);
        }
        if (startTime != null) {
            state.setStartTime(startTime);
        }
        if (isHomeService != null) {
            state.setIsHomeService(isHomeService);
        }
        if (addressId != null) {
            state.setAddressId(addressId);
        }
        if (StringUtils.hasText(addressSnapshot)) {
            state.setAddressSnapshot(addressSnapshot);
        }
        if (StringUtils.hasText(contactName)) {
            state.setContactName(contactName);
        }
        if (StringUtils.hasText(contactPhone)) {
            state.setContactPhone(contactPhone);
        }
        if (StringUtils.hasText(userRemark)) {
            state.setUserRemark(userRemark);
        }
    }

    /**
     * 获取服务详情（带错误处理）
     * <p>
     * 调用目录服务查询服务详情，如果失败则抛出异常。
     * 用于验证上门服务资格时调用。
     * </p>
     *
     * @param serviceId 服务 ID
     * @return 服务详情 DTO
     */
    private ServiceDetailDTO requireServiceDetail(Long serviceId) {
        ApiResponse<ServiceDetailDTO> response = this.catalogClient.getServiceDetail(serviceId);
        if (response == null || !Integer.valueOf(200).equals(response.getCode()) || response.getData() == null) {
            throw AiErrorCode.REMOTE_SERVICE_ERROR.toException("查询服务详情失败");
        }
        return response.getData();
    }
}
