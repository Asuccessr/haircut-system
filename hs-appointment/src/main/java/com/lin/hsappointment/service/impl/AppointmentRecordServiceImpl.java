package com.lin.hsappointment.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hsappointment.client.CatalogClient;
import com.lin.hsappointment.client.TradeClient;
import com.lin.hsappointment.client.dto.CatalogServiceDTO;
import com.lin.hsappointment.client.dto.TradeAppointmentOrderDTO;
import com.lin.hsappointment.client.dto.UserCurrentInfoDTO;
import com.lin.hsappointment.domain.dto.AdminAppointmentQueryDTO;
import com.lin.hsappointment.domain.dto.AppointmentCancelDTO;
import com.lin.hsappointment.domain.dto.AppointmentCreateDTO;
import com.lin.hsappointment.domain.dto.AppointmentQueryDTO;
import com.lin.hsappointment.domain.dto.AppointmentRejectDTO;
import com.lin.hsappointment.domain.dto.AppointmentRescheduleDTO;
import com.lin.hsappointment.domain.dto.AppointmentSlotQueryDTO;
import com.lin.hsappointment.domain.dto.MerchantAppointmentQueryDTO;
import com.lin.hsappointment.domain.po.AppointmentOperationLog;
import com.lin.hsappointment.domain.po.AppointmentRecord;
import com.lin.hsappointment.domain.po.MerchantScheduleException;
import com.lin.hsappointment.domain.po.MerchantScheduleRule;
import com.lin.hsappointment.domain.vo.AppointmentDetailVO;
import com.lin.hsappointment.domain.vo.AppointmentListItemVO;
import com.lin.hsappointment.domain.vo.AppointmentSlotVO;
import com.lin.hsappointment.domain.vo.MerchantAppointmentListItemVO;
import com.lin.hsappointment.enums.AppointmentAction;
import com.lin.hsappointment.enums.AppointmentOperatorType;
import com.lin.hsappointment.enums.AppointmentSource;
import com.lin.hsappointment.enums.AppointmentStatus;
import com.lin.hsappointment.enums.ScheduleExceptionType;
import com.lin.hsappointment.enums.ScheduleStatus;
import com.lin.hsappointment.exception.AppointmentBizException;
import com.lin.hsappointment.exception.AppointmentErrorCode;
import com.lin.hsappointment.mapper.AppointmentRecordMapper;
import com.lin.hsappointment.response.ApiResponse;
import com.lin.hsappointment.response.PageResult;
import com.lin.hsappointment.service.AppointmentAuthService;
import com.lin.hsappointment.service.IAppointmentOperationLogService;
import com.lin.hsappointment.service.IAppointmentRecordService;
import com.lin.hsappointment.service.IMerchantScheduleExceptionService;
import com.lin.hsappointment.service.IMerchantScheduleRuleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentRecordServiceImpl extends ServiceImpl<AppointmentRecordMapper, AppointmentRecord> implements IAppointmentRecordService {

    private static final String AUDIT_APPROVED = "APPROVED";
    private static final String PUBLISH_PUBLISHED = "PUBLISHED";
    private static final String LOCK_KEY_PREFIX = "appointment:lock:";
    private static final long LOCK_SECONDS = 8L;

    private final CatalogClient catalogClient;
    private final TradeClient tradeClient;
    private final AppointmentAuthService authService;
    private final StringRedisTemplate stringRedisTemplate;
    private final IMerchantScheduleRuleService scheduleRuleService;
    private final IMerchantScheduleExceptionService scheduleExceptionService;
    private final IAppointmentOperationLogService operationLogService;

    @Override
    public List<AppointmentSlotVO> getAvailableSlots(AppointmentSlotQueryDTO queryDTO) {
        CatalogServiceDTO service = requireBookableService(queryDTO.getServiceId());
        return buildAvailableSlots(service, queryDTO.getAppointmentDate(), null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppointmentDetailVO createAppointment(AppointmentCreateDTO request) {
        UserCurrentInfoDTO currentUser = authService.requireCurrentUser();
        CatalogServiceDTO service = requireBookableService(request.getServiceId());
        validateHomeService(request, service);

        LocalDateTime startTime = LocalDateTime.of(request.getAppointmentDate(), request.getStartTime());
        LocalDateTime endTime = startTime.plusMinutes(service.getDuration());
        validateFutureStart(startTime);
        assertSlotAvailable(service, request.getAppointmentDate(), startTime, null);

        String lockKey = buildLockKey(service.getMerchantId(), request.getAppointmentDate());
        String lockValue = IdUtil.fastSimpleUUID();
        Boolean locked = stringRedisTemplate.opsForValue().setIfAbsent(lockKey, lockValue, Duration.ofSeconds(LOCK_SECONDS));
        if (!Boolean.TRUE.equals(locked)) {
            throw AppointmentErrorCode.LOCK_FAILED.toException();
        }

        try {
            // 拿到锁后仍在事务内二次查询冲突，避免并发下重复预约。
            if (hasConflict(service.getMerchantId(), request.getAppointmentDate(), startTime, endTime, null)) {
                throw AppointmentErrorCode.SLOT_CONFLICT.toException();
            }

            LocalDateTime now = LocalDateTime.now();
            AppointmentRecord record = new AppointmentRecord()
                    .setAppointmentNo(buildAppointmentNo())
                    .setUserId(currentUser.getId())
                    .setMerchantId(service.getMerchantId())
                    .setServiceId(service.getServiceId())
                    .setAppointmentDate(request.getAppointmentDate())
                    .setStartTime(startTime)
                    .setEndTime(endTime)
                    .setDuration(service.getDuration())
                    .setIsHomeService(normalizeHomeFlag(request.getIsHomeService()))
                    .setAddressId(request.getAddressId())
                    .setAddressSnapshot(trimToNull(request.getAddressSnapshot()))
                    .setContactName(trimToNull(request.getContactName()))
                    .setContactPhone(trimToNull(request.getContactPhone()))
                    .setUserRemark(trimToNull(request.getUserRemark()))
                    .setStatus(AppointmentStatus.PENDING_CONFIRM.getCode())
                    .setSource(AppointmentSource.USER.name())
                    .setCreatedAt(now)
                    .setUpdatedAt(now);
            if (!save(record)) {
                throw AppointmentErrorCode.SAVE_FAILED.toException();
            }
            saveLog(record.getId(), currentUser.getId(), AppointmentOperatorType.USER, AppointmentAction.CREATE,
                    null, AppointmentStatus.PENDING_CONFIRM.getCode(), "用户创建预约");
            return toDetailVO(record);
        } finally {
            releaseLock(lockKey, lockValue);
        }
    }

    @Override
    public PageResult<AppointmentListItemVO> getMyAppointments(AppointmentQueryDTO queryDTO) {
        Long userId = authService.requireCurrentUserId();
        Page<AppointmentRecord> page = lambdaQuery()
                .eq(AppointmentRecord::getUserId, userId)
                .eq(StringUtils.hasText(queryDTO.getStatus()), AppointmentRecord::getStatus, queryDTO.getStatus())
                .eq(queryDTO.getServiceId() != null, AppointmentRecord::getServiceId, queryDTO.getServiceId())
                .ge(queryDTO.getStartDate() != null, AppointmentRecord::getAppointmentDate, queryDTO.getStartDate())
                .le(queryDTO.getEndDate() != null, AppointmentRecord::getAppointmentDate, queryDTO.getEndDate())
                .orderByDesc(AppointmentRecord::getStartTime)
                .page(new Page<>(normalizePage(queryDTO.getPageNum()), normalizePageSize(queryDTO.getPageSize())));
        Map<Long, TradeAppointmentOrderDTO> tradeOrderMap = listTradeOrdersByAppointmentIds(page.getRecords().stream()
                .map(AppointmentRecord::getId)
                .collect(Collectors.toList()));
        return PageResult.of(page, page.getRecords().stream()
                .map(record -> toListItemVO(record, tradeOrderMap.get(record.getId())))
                .collect(Collectors.toList()));
    }

    @Override
    public AppointmentDetailVO getUserAppointmentDetail(Long appointmentId) {
        Long userId = authService.requireCurrentUserId();
        AppointmentRecord record = getById(appointmentId);
        if (record == null) {
            throw AppointmentErrorCode.APPOINTMENT_NOT_FOUND.toException();
        }
        if (!Objects.equals(record.getUserId(), userId)) {
            throw AppointmentErrorCode.APPOINTMENT_FORBIDDEN.toException();
        }
        return toDetailVO(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelByUser(Long appointmentId, AppointmentCancelDTO request) {
        Long userId = authService.requireCurrentUserId();
        AppointmentRecord record = requireAppointment(appointmentId);
        if (!Objects.equals(record.getUserId(), userId)) {
            throw AppointmentErrorCode.APPOINTMENT_FORBIDDEN.toException();
        }
        cancel(record, userId, AppointmentOperatorType.USER, request == null ? null : request.getReason());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppointmentDetailVO rescheduleByUser(Long appointmentId, AppointmentRescheduleDTO request) {
        Long userId = authService.requireCurrentUserId();
        AppointmentRecord record = requireAppointment(appointmentId);
        if (!Objects.equals(record.getUserId(), userId)) {
            throw AppointmentErrorCode.APPOINTMENT_FORBIDDEN.toException();
        }
        AppointmentStatus currentStatus = parseStatus(record.getStatus());
        if (!currentStatus.canReschedule()) {
            throw AppointmentErrorCode.STATUS_CONFLICT.toException();
        }

        CatalogServiceDTO service = requireBookableService(record.getServiceId());
        LocalDateTime startTime = LocalDateTime.of(request.getAppointmentDate(), request.getStartTime());
        LocalDateTime endTime = startTime.plusMinutes(service.getDuration());
        validateFutureStart(startTime);
        assertSlotAvailable(service, request.getAppointmentDate(), startTime, record.getId());

        String lockKey = buildLockKey(record.getMerchantId(), request.getAppointmentDate());
        String lockValue = IdUtil.fastSimpleUUID();
        Boolean locked = stringRedisTemplate.opsForValue().setIfAbsent(lockKey, lockValue, Duration.ofSeconds(LOCK_SECONDS));
        if (!Boolean.TRUE.equals(locked)) {
            throw AppointmentErrorCode.LOCK_FAILED.toException();
        }

        try {
            if (hasConflict(record.getMerchantId(), request.getAppointmentDate(), startTime, endTime, record.getId())) {
                throw AppointmentErrorCode.SLOT_CONFLICT.toException();
            }
            String beforeStatus = record.getStatus();
            // 用户改约后需要商家重新确认，因此回到待确认状态。
            record.setAppointmentDate(request.getAppointmentDate())
                    .setStartTime(startTime)
                    .setEndTime(endTime)
                    .setDuration(service.getDuration())
                    .setStatus(AppointmentStatus.PENDING_CONFIRM.getCode())
                    .setUpdatedAt(LocalDateTime.now());
            if (!updateById(record)) {
                throw AppointmentErrorCode.SAVE_FAILED.toException();
            }
            saveLog(record.getId(), userId, AppointmentOperatorType.USER, AppointmentAction.RESCHEDULE,
                    beforeStatus, AppointmentStatus.PENDING_CONFIRM.getCode(), trimToNull(request.getReason()));
            return toDetailVO(record);
        } finally {
            releaseLock(lockKey, lockValue);
        }
    }

    @Override
    public PageResult<MerchantAppointmentListItemVO> getMerchantAppointments(MerchantAppointmentQueryDTO queryDTO) {
        Long merchantId = authService.requireCurrentMerchantId();
        Page<AppointmentRecord> page = lambdaQuery()
                .eq(AppointmentRecord::getMerchantId, merchantId)
                .eq(StringUtils.hasText(queryDTO.getStatus()), AppointmentRecord::getStatus, queryDTO.getStatus())
                .eq(queryDTO.getUserId() != null, AppointmentRecord::getUserId, queryDTO.getUserId())
                .eq(queryDTO.getServiceId() != null, AppointmentRecord::getServiceId, queryDTO.getServiceId())
                .ge(queryDTO.getStartDate() != null, AppointmentRecord::getAppointmentDate, queryDTO.getStartDate())
                .le(queryDTO.getEndDate() != null, AppointmentRecord::getAppointmentDate, queryDTO.getEndDate())
                .orderByDesc(AppointmentRecord::getStartTime)
                .page(new Page<>(normalizePage(queryDTO.getPageNum()), normalizePageSize(queryDTO.getPageSize())));
        return PageResult.of(page, page.getRecords().stream().map(this::toMerchantListItemVO).collect(Collectors.toList()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmByMerchant(Long appointmentId) {
        merchantTransition(appointmentId, AppointmentAction.CONFIRM, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectByMerchant(Long appointmentId, AppointmentRejectDTO request) {
        merchantTransition(appointmentId, AppointmentAction.REJECT, request == null ? null : request.getRemark());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeByMerchant(Long appointmentId) {
        merchantTransition(appointmentId, AppointmentAction.COMPLETE, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void noShowByMerchant(Long appointmentId) {
        merchantTransition(appointmentId, AppointmentAction.NO_SHOW, null);
    }

    @Override
    public PageResult<AppointmentDetailVO> getAdminAppointments(AdminAppointmentQueryDTO queryDTO) {
        authService.requireCurrentAdmin();
        Page<AppointmentRecord> page = lambdaQuery()
                .eq(queryDTO.getUserId() != null, AppointmentRecord::getUserId, queryDTO.getUserId())
                .eq(queryDTO.getMerchantId() != null, AppointmentRecord::getMerchantId, queryDTO.getMerchantId())
                .eq(queryDTO.getServiceId() != null, AppointmentRecord::getServiceId, queryDTO.getServiceId())
                .eq(StringUtils.hasText(queryDTO.getStatus()), AppointmentRecord::getStatus, queryDTO.getStatus())
                .ge(queryDTO.getStartDate() != null, AppointmentRecord::getAppointmentDate, queryDTO.getStartDate())
                .le(queryDTO.getEndDate() != null, AppointmentRecord::getAppointmentDate, queryDTO.getEndDate())
                .orderByDesc(AppointmentRecord::getStartTime)
                .page(new Page<>(normalizePage(queryDTO.getPageNum()), normalizePageSize(queryDTO.getPageSize())));
        return PageResult.of(page, page.getRecords().stream().map(this::toDetailVO).collect(Collectors.toList()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelByAdmin(Long appointmentId, AppointmentCancelDTO request) {
        UserCurrentInfoDTO admin = authService.requireCurrentAdmin();
        AppointmentRecord record = requireAppointment(appointmentId);
        cancel(record, admin.getId(), AppointmentOperatorType.ADMIN, request == null ? null : request.getReason());
    }

    private void merchantTransition(Long appointmentId, AppointmentAction action, String remark) {
        Long merchantId = authService.requireCurrentMerchantId();
        AppointmentRecord record = requireAppointment(appointmentId);
        if (!Objects.equals(record.getMerchantId(), merchantId)) {
            throw AppointmentErrorCode.APPOINTMENT_FORBIDDEN.toException();
        }

        AppointmentStatus currentStatus = parseStatus(record.getStatus());
        AppointmentStatus targetStatus = resolveMerchantTargetStatus(currentStatus, action);
        String beforeStatus = record.getStatus();
        record.setStatus(targetStatus.getCode())
                .setMerchantRemark(trimToNull(remark))
                .setUpdatedAt(LocalDateTime.now());
        if (!updateById(record)) {
            throw AppointmentErrorCode.SAVE_FAILED.toException();
        }
        saveLog(record.getId(), merchantId, AppointmentOperatorType.MERCHANT, action,
                beforeStatus, targetStatus.getCode(), trimToNull(remark));
    }

    private AppointmentStatus resolveMerchantTargetStatus(AppointmentStatus currentStatus, AppointmentAction action) {
        if (action == AppointmentAction.CONFIRM && currentStatus.canConfirm()) {
            return AppointmentStatus.CONFIRMED;
        }
        if (action == AppointmentAction.REJECT && currentStatus.canReject()) {
            return AppointmentStatus.REJECTED;
        }
        if (action == AppointmentAction.COMPLETE && currentStatus.canComplete()) {
            return AppointmentStatus.COMPLETED;
        }
        if (action == AppointmentAction.NO_SHOW && currentStatus.canNoShow()) {
            return AppointmentStatus.NO_SHOW;
        }
        throw AppointmentErrorCode.STATUS_CONFLICT.toException();
    }

    private void cancel(AppointmentRecord record, Long operatorId, AppointmentOperatorType operatorType, String reason) {
        AppointmentStatus currentStatus = parseStatus(record.getStatus());
        if (!currentStatus.canCancel()) {
            throw AppointmentErrorCode.STATUS_CONFLICT.toException();
        }
        String beforeStatus = record.getStatus();
        record.setStatus(AppointmentStatus.CANCELLED.getCode())
                .setCancelledBy(operatorType.name())
                .setCancelledReason(trimToNull(reason))
                .setUpdatedAt(LocalDateTime.now());
        if (!updateById(record)) {
            throw AppointmentErrorCode.SAVE_FAILED.toException();
        }
        saveLog(record.getId(), operatorId, operatorType, AppointmentAction.CANCEL,
                beforeStatus, AppointmentStatus.CANCELLED.getCode(), trimToNull(reason));
    }

    private void assertSlotAvailable(CatalogServiceDTO service, LocalDate date, LocalDateTime startTime, Long excludeAppointmentId) {
        boolean matched = buildAvailableSlots(service, date, excludeAppointmentId).stream()
                .anyMatch(slot -> slot.getStartTime().equals(startTime));
        if (!matched) {
            throw AppointmentErrorCode.SLOT_CONFLICT.toException();
        }
    }

    private List<AppointmentSlotVO> buildAvailableSlots(CatalogServiceDTO service, LocalDate date, Long excludeAppointmentId) {
        if (service.getDuration() == null || service.getDuration() <= 0) {
            throw AppointmentErrorCode.SERVICE_NOT_AVAILABLE.toException();
        }

        List<ScheduleWindow> windows = findScheduleWindows(service.getMerchantId(), date);
        if (windows.isEmpty()) {
            return List.of();
        }
        List<AppointmentRecord> occupiedRecords = listOccupiedAppointments(service.getMerchantId(), date, excludeAppointmentId);
        List<AppointmentSlotVO> slots = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (ScheduleWindow window : windows) {
            LocalDateTime cursor = LocalDateTime.of(date, window.startTime());
            LocalDateTime limit = LocalDateTime.of(date, window.endTime());
            while (!cursor.plusMinutes(service.getDuration()).isAfter(limit)) {
                LocalDateTime endTime = cursor.plusMinutes(service.getDuration());
                boolean future = !date.equals(LocalDate.now()) || cursor.isAfter(now);
                if (future && !overlapsAny(cursor, endTime, occupiedRecords)) {
                    slots.add(AppointmentSlotVO.builder()
                            .startTime(cursor)
                            .endTime(endTime)
                            .available(true)
                            .build());
                }
                cursor = cursor.plusMinutes(window.unitMinutes());
            }
        }
        return slots.stream()
                .sorted(Comparator.comparing(AppointmentSlotVO::getStartTime))
                .collect(Collectors.toList());
    }

    private List<ScheduleWindow> findScheduleWindows(Long merchantId, LocalDate date) {
        List<MerchantScheduleException> exceptions = scheduleExceptionService.lambdaQuery()
                .eq(MerchantScheduleException::getMerchantId, merchantId)
                .eq(MerchantScheduleException::getScheduleDate, date)
                .eq(MerchantScheduleException::getStatus, ScheduleStatus.ENABLED.getCode())
                .list();
        if (!CollectionUtils.isEmpty(exceptions)) {
            // 特殊日期优先级高于每周固定排班，CLOSED 表示当天不可预约。
            boolean closed = exceptions.stream()
                    .anyMatch(item -> ScheduleExceptionType.CLOSED.name().equals(item.getExceptionType()));
            if (closed) {
                return List.of();
            }
            return exceptions.stream()
                    .filter(item -> item.getStartTime() != null && item.getEndTime() != null)
                    .map(item -> new ScheduleWindow(item.getStartTime(), item.getEndTime(), 30))
                    .collect(Collectors.toList());
        }

        int weekday = date.getDayOfWeek().getValue();
        return scheduleRuleService.lambdaQuery()
                .eq(MerchantScheduleRule::getMerchantId, merchantId)
                .eq(MerchantScheduleRule::getWeekday, weekday)
                .eq(MerchantScheduleRule::getStatus, ScheduleStatus.ENABLED.getCode())
                .list()
                .stream()
                .filter(rule -> rule.getStartTime() != null && rule.getEndTime() != null && rule.getUnitMinutes() != null)
                .map(rule -> new ScheduleWindow(rule.getStartTime(), rule.getEndTime(), rule.getUnitMinutes()))
                .collect(Collectors.toList());
    }

    private List<AppointmentRecord> listOccupiedAppointments(Long merchantId, LocalDate date, Long excludeAppointmentId) {
        return lambdaQuery()
                .eq(AppointmentRecord::getMerchantId, merchantId)
                .eq(AppointmentRecord::getAppointmentDate, date)
                .in(AppointmentRecord::getStatus, occupiedStatusCodes())
                .ne(excludeAppointmentId != null, AppointmentRecord::getId, excludeAppointmentId)
                .list();
    }

    private boolean hasConflict(Long merchantId, LocalDate date, LocalDateTime startTime, LocalDateTime endTime, Long excludeAppointmentId) {
        // 半开区间 [start,end) 判断冲突：已有开始 < 新结束 且 已有结束 > 新开始。
        return lambdaQuery()
                .eq(AppointmentRecord::getMerchantId, merchantId)
                .eq(AppointmentRecord::getAppointmentDate, date)
                .in(AppointmentRecord::getStatus, occupiedStatusCodes())
                .lt(AppointmentRecord::getStartTime, endTime)
                .gt(AppointmentRecord::getEndTime, startTime)
                .ne(excludeAppointmentId != null, AppointmentRecord::getId, excludeAppointmentId)
                .count() > 0;
    }

    private boolean overlapsAny(LocalDateTime startTime, LocalDateTime endTime, List<AppointmentRecord> occupiedRecords) {
        return occupiedRecords.stream()
                .anyMatch(record -> record.getStartTime().isBefore(endTime) && record.getEndTime().isAfter(startTime));
    }

    private CatalogServiceDTO requireBookableService(Long serviceId) {
        ApiResponse<CatalogServiceDTO> response = catalogClient.getAppointmentService(serviceId);
        if (response == null || response.getData() == null) {
            throw AppointmentErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
        CatalogServiceDTO service = response.getData();
        if (!AUDIT_APPROVED.equals(service.getAuditStatus()) || !PUBLISH_PUBLISHED.equals(service.getPublishStatus())) {
            throw AppointmentErrorCode.SERVICE_NOT_AVAILABLE.toException();
        }
        return service;
    }

    private Map<Long, TradeAppointmentOrderDTO> listTradeOrdersByAppointmentIds(List<Long> appointmentIds) {
        if (appointmentIds == null || appointmentIds.isEmpty()) {
            return Collections.emptyMap();
        }
        ApiResponse<Map<Long, TradeAppointmentOrderDTO>> response = tradeClient.listOrdersByAppointmentIds(appointmentIds);
        if (response == null || response.getData() == null) {
            throw AppointmentErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
        return response.getData();
    }

    private void validateHomeService(AppointmentCreateDTO request, CatalogServiceDTO service) {
        Integer homeFlag = normalizeHomeFlag(request.getIsHomeService());
        if (homeFlag == 0) {
            return;
        }
        if (!Integer.valueOf(1).equals(service.getSupportHomeService())) {
            throw AppointmentErrorCode.HOME_SERVICE_NOT_SUPPORTED.toException();
        }
        if (!StringUtils.hasText(request.getContactName()) || !StringUtils.hasText(request.getContactPhone())) {
            throw AppointmentErrorCode.APPOINTMENT_TIME_INVALID.toException();
        }
    }

    private void validateFutureStart(LocalDateTime startTime) {
        if (!startTime.isAfter(LocalDateTime.now())) {
            throw AppointmentErrorCode.APPOINTMENT_TIME_INVALID.toException();
        }
    }

    private AppointmentRecord requireAppointment(Long appointmentId) {
        AppointmentRecord record = getById(appointmentId);
        if (record == null) {
            throw AppointmentErrorCode.APPOINTMENT_NOT_FOUND.toException();
        }
        return record;
    }

    private AppointmentStatus parseStatus(String status) {
        try {
            return AppointmentStatus.of(status);
        } catch (IllegalArgumentException exception) {
            throw new AppointmentBizException(org.springframework.http.HttpStatus.CONFLICT, 40904, "预约状态异常，请联系管理员");
        }
    }

    private List<String> occupiedStatusCodes() {
        return List.of(AppointmentStatus.PENDING_CONFIRM.getCode(), AppointmentStatus.CONFIRMED.getCode());
    }

    private void saveLog(Long appointmentId, Long operatorId, AppointmentOperatorType operatorType,
                         AppointmentAction action, String beforeStatus, String afterStatus, String remark) {
        AppointmentOperationLog log = new AppointmentOperationLog()
                .setAppointmentId(appointmentId)
                .setOperatorId(operatorId)
                .setOperatorType(operatorType.name())
                .setAction(action.name())
                .setBeforeStatus(beforeStatus)
                .setAfterStatus(afterStatus)
                .setRemark(remark)
                .setCreatedAt(LocalDateTime.now());
        operationLogService.save(log);
    }

    private void releaseLock(String lockKey, String lockValue) {
        String currentValue = stringRedisTemplate.opsForValue().get(lockKey);
        if (lockValue.equals(currentValue)) {
            stringRedisTemplate.delete(lockKey);
        }
    }

    private String buildLockKey(Long merchantId, LocalDate appointmentDate) {
        return LOCK_KEY_PREFIX + merchantId + ":" + appointmentDate;
    }

    private String buildAppointmentNo() {
        return "APT" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + IdUtil.fastSimpleUUID().substring(0, 8).toUpperCase();
    }

    private Integer normalizeHomeFlag(Integer value) {
        return Integer.valueOf(1).equals(value) ? 1 : 0;
    }

    private long normalizePage(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum.longValue();
    }

    private long normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10L;
        }
        return Math.min(pageSize, 100);
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private AppointmentListItemVO toListItemVO(AppointmentRecord record, TradeAppointmentOrderDTO tradeOrder) {
        return AppointmentListItemVO.builder()
                .appointmentId(record.getId())
                .appointmentNo(record.getAppointmentNo())
                .merchantId(record.getMerchantId())
                .serviceId(record.getServiceId())
                .tradeOrderId(tradeOrder == null ? null : tradeOrder.getOrderId())
                .tradeOrderNo(tradeOrder == null ? null : tradeOrder.getOrderNo())
                .tradeOrderStatus(tradeOrder == null ? null : tradeOrder.getStatus())
                .startTime(record.getStartTime())
                .endTime(record.getEndTime())
                .duration(record.getDuration())
                .isHomeService(record.getIsHomeService())
                .status(record.getStatus())
                .userRemark(record.getUserRemark())
                .merchantRemark(record.getMerchantRemark())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }

    private MerchantAppointmentListItemVO toMerchantListItemVO(AppointmentRecord record) {
        return MerchantAppointmentListItemVO.builder()
                .appointmentId(record.getId())
                .appointmentNo(record.getAppointmentNo())
                .userId(record.getUserId())
                .serviceId(record.getServiceId())
                .startTime(record.getStartTime())
                .endTime(record.getEndTime())
                .duration(record.getDuration())
                .isHomeService(record.getIsHomeService())
                .contactName(record.getContactName())
                .contactPhone(record.getContactPhone())
                .userRemark(record.getUserRemark())
                .merchantRemark(record.getMerchantRemark())
                .status(record.getStatus())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }

    private AppointmentDetailVO toDetailVO(AppointmentRecord record) {
        return AppointmentDetailVO.builder()
                .appointmentId(record.getId())
                .appointmentNo(record.getAppointmentNo())
                .userId(record.getUserId())
                .merchantId(record.getMerchantId())
                .serviceId(record.getServiceId())
                .appointmentDate(record.getAppointmentDate())
                .startTime(record.getStartTime())
                .endTime(record.getEndTime())
                .duration(record.getDuration())
                .isHomeService(record.getIsHomeService())
                .addressId(record.getAddressId())
                .addressSnapshot(record.getAddressSnapshot())
                .contactName(record.getContactName())
                .contactPhone(record.getContactPhone())
                .userRemark(record.getUserRemark())
                .merchantRemark(record.getMerchantRemark())
                .status(record.getStatus())
                .source(record.getSource())
                .cancelledBy(record.getCancelledBy())
                .cancelledReason(record.getCancelledReason())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }

    private record ScheduleWindow(LocalTime startTime, LocalTime endTime, Integer unitMinutes) {
    }
}
