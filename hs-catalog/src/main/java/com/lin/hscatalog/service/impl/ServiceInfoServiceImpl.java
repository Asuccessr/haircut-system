package com.lin.hscatalog.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.common.service.OssService;
import com.lin.hscatalog.client.InternalMerchantClient;
import com.lin.hscatalog.client.UserClient;
import com.lin.hscatalog.client.dto.MerchantSimpleDTO;
import com.lin.hscatalog.client.dto.UserCurrentInfoDTO;
import com.lin.hscatalog.domain.dto.AdminCatalogServiceQueryDTO;
import com.lin.hscatalog.domain.dto.AdminServiceAuditRemarkDTO;
import com.lin.hscatalog.domain.dto.ServiceCreateDTO;
import com.lin.hscatalog.domain.dto.ServiceQueryDTO;
import com.lin.hscatalog.domain.dto.ServiceUpdateDTO;
import com.lin.hscatalog.domain.po.ServiceCategory;
import com.lin.hscatalog.domain.po.ServiceInfo;
import com.lin.hscatalog.domain.po.ServiceMedia;
import com.lin.hscatalog.domain.po.ServiceTag;
import com.lin.hscatalog.domain.vo.AdminCatalogServiceListItemVO;
import com.lin.hscatalog.domain.vo.InternalCatalogServiceVO;
import com.lin.hscatalog.domain.vo.MerchantServiceListItemVO;
import com.lin.hscatalog.domain.vo.ServiceDetailVO;
import com.lin.hscatalog.domain.vo.ServiceListItemVO;
import com.lin.hscatalog.enums.AuditStatus;
import com.lin.hscatalog.enums.CategoryStatus;
import com.lin.hscatalog.enums.DeleteStatus;
import com.lin.hscatalog.enums.PublishStatus;
import com.lin.hscatalog.exception.CatalogBizException;
import com.lin.hscatalog.exception.CatalogErrorCode;
import com.lin.hscatalog.mapper.ServiceInfoMapper;
import com.lin.hscatalog.response.ApiResponse;
import com.lin.hscatalog.response.PageResult;
import com.lin.hscatalog.service.IServiceCategoryService;
import com.lin.hscatalog.service.IServiceInfoService;
import com.lin.hscatalog.service.IServiceMediaService;
import com.lin.hscatalog.service.IServiceTagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 服务主表服务实现
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ServiceInfoServiceImpl extends ServiceImpl<ServiceInfoMapper, ServiceInfo> implements IServiceInfoService {

    private static final String ROLE_ADMIN = "ADMIN";

    private final UserClient userClient;
    private final InternalMerchantClient internalMerchantClient;
    private final IServiceTagService tagService;
    private final IServiceCategoryService categoryService;
    private final IServiceMediaService mediaService;
    private final OssService ossService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addService(ServiceCreateDTO serviceCreateDTO) {
        Long merchantId = getCurrentMerchantId();
        ServiceCategory serviceCategory = findEnabledCategory(serviceCreateDTO.getCategoryId());
        LocalDateTime now = LocalDateTime.now();
        List<String> mediaUrls = normalizeTextList(serviceCreateDTO.getMediaUrls());
        String coverUrl = resolveCoverUrl(serviceCreateDTO.getCoverUrl(), mediaUrls);
        validateOssImageUrls(coverUrl, mediaUrls);

        ServiceInfo serviceInfo = new ServiceInfo();
        // 新增服务先保存主表基础资料，图片本身已由前端直传 OSS。
        BeanUtils.copyProperties(serviceCreateDTO, serviceInfo);
        BeanUtils.copyProperties(serviceCreateDTO, serviceInfo);
        serviceInfo.setCoverUrl(coverUrl);
        // 新增服务时先落主表基础字段。
        BeanUtils.copyProperties(serviceCreateDTO, serviceInfo);
        serviceInfo.setMerchantId(merchantId);
        serviceInfo.setCategoryId(serviceCategory.getId());
        serviceInfo.setAuditStatus(AuditStatus.PENDING.getCode());
        serviceInfo.setPublishStatus(PublishStatus.DRAFT.getCode());
        serviceInfo.setUpdatedBy(merchantId);
        serviceInfo.setUpdatedBy(merchantId);
        serviceInfo.setSalesCount(0);
        serviceInfo.setDeleted(DeleteStatus.NOT_DELETED.getCode());
        serviceInfo.setCreatedBy(merchantId);
        serviceInfo.setUpdatedBy(merchantId);
        serviceInfo.setCreatedAt(now);
        serviceInfo.setUpdatedAt(now);
        if (!save(serviceInfo)) {
            throw CatalogErrorCode.SERVICE_SAVE_FAILED.toException();
        }

        // 新增服务要同时保存标签和图片。
        saveServiceTags(serviceInfo.getId(), serviceCreateDTO.getTags(), now);
        saveServiceMedias(serviceInfo.getId(), mediaUrls, now);
        log.info("创建服务成功，serviceId={}", serviceInfo.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteService(Long serviceId) {
        Long merchantId = getCurrentMerchantId();
        ServiceInfo serviceInfo = lambdaQuery()
                .eq(ServiceInfo::getId, serviceId)
                .eq(ServiceInfo::getDeleted, DeleteStatus.NOT_DELETED.getCode())
                .one();

        if (serviceInfo == null) {
            throw CatalogErrorCode.SERVICE_NOT_FOUND.toException();
        }
        if (!merchantId.equals(serviceInfo.getMerchantId())) {
            // 删除只允许当前商户操作自己的服务。
            throw CatalogErrorCode.SERVICE_FORBIDDEN.toException();
        }

        // 删除走逻辑删除，保留审计字段。
        serviceInfo.setDeleted(DeleteStatus.DELETED.getCode());
        serviceInfo.setUpdatedBy(merchantId);
        serviceInfo.setUpdatedAt(LocalDateTime.now());
        serviceInfo.setUpdatedBy(merchantId);
        if (!updateById(serviceInfo)) {
            throw CatalogErrorCode.SERVICE_DELETE_FAILED.toException();
        }
    }

    @Override
    public PageResult<ServiceListItemVO> getServiceList(ServiceQueryDTO queryDTO) {
        Page<ServiceListItemVO> page = new Page<>(queryDTO.getPageNum().longValue(), queryDTO.getPageSize().longValue());
        // 用户端列表只返回已审核且已发布的服务。
        Page<ServiceListItemVO> servicePage = baseMapper.selectPublicServicePage(page, queryDTO);
        if (CollectionUtils.isEmpty(servicePage.getRecords())) {
            return PageResult.empty(queryDTO.getPageNum(), queryDTO.getPageSize());
        }

        // 分页后再批量补标签，避免 N+1 查询。
        Map<Long, List<String>> tagsMap = getTagsMap(servicePage.getRecords().stream()
                .map(ServiceListItemVO::getServiceId)
                .collect(Collectors.toList()));
        Map<Long, String> merchantNameMap = getMerchantNameMap(servicePage.getRecords().stream()
                .map(ServiceListItemVO::getMerchantId)
                .collect(Collectors.toList()));
        servicePage.getRecords().forEach(item -> {
            item.setTags(tagsMap.getOrDefault(item.getServiceId(), Collections.emptyList()));
            item.setMerchantName(merchantNameMap.get(item.getMerchantId()));
        });
        return PageResult.of(servicePage);
    }

    @Override
    public ServiceDetailVO getServiceDetail(Long serviceId) {
        ServiceInfo serviceInfo = getById(serviceId);
        if (serviceInfo == null || DeleteStatus.DELETED.getCode().equals(serviceInfo.getDeleted())) {
            throw CatalogErrorCode.SERVICE_NOT_FOUND.toException();
        }
        if (!isVisibleToUser(serviceInfo)) {
            // 详情接口和列表保持同样的公开可见性规则。
            throw CatalogErrorCode.SERVICE_NOT_VISIBLE.toException();
        }

        String categoryName = Optional.ofNullable(categoryService.getById(serviceInfo.getCategoryId()))
                .map(ServiceCategory::getName)
                .orElse("未知分类");
        String merchantName = getMerchantNameMap(List.of(serviceInfo.getMerchantId())).get(serviceInfo.getMerchantId());

        // 图片和标签允许为空，不作为异常处理。
        List<String> mediaUrls = getMediaUrls(serviceId);
        List<String> tags = getTagsName(serviceId);

        return ServiceDetailVO.builder()
                .serviceId(serviceInfo.getId())
                .merchantId(serviceInfo.getMerchantId())
                .merchantName(merchantName)
                .categoryId(serviceInfo.getCategoryId())
                .categoryName(categoryName)
                .serviceName(serviceInfo.getServiceName())
                .coverUrl(serviceInfo.getCoverUrl())
                .description(serviceInfo.getDescription())
                .price(serviceInfo.getPrice())
                .duration(serviceInfo.getDuration())
                .supportHomeService(serviceInfo.getSupportHomeService())
                .salesCount(serviceInfo.getSalesCount())
                .mediaUrls(mediaUrls)
                .tags(tags)
                .auditStatus(serviceInfo.getAuditStatus())
                .publishStatus(serviceInfo.getPublishStatus())
                .build();
    }

    @Override
    public InternalCatalogServiceVO getAppointmentService(Long serviceId) {
        ServiceInfo serviceInfo = getById(serviceId);
        if (serviceInfo == null || DeleteStatus.DELETED.getCode().equals(serviceInfo.getDeleted())) {
            throw CatalogErrorCode.SERVICE_NOT_FOUND.toException();
        }
        // 预约模块只需要服务快照和上下架状态，是否可预约由预约模块统一判断。
        return InternalCatalogServiceVO.builder()
                .serviceId(serviceInfo.getId())
                .merchantId(serviceInfo.getMerchantId())
                .categoryId(serviceInfo.getCategoryId())
                .serviceName(serviceInfo.getServiceName())
                .coverUrl(serviceInfo.getCoverUrl())
                .price(serviceInfo.getPrice())
                .duration(serviceInfo.getDuration())
                .supportHomeService(serviceInfo.getSupportHomeService())
                .auditStatus(serviceInfo.getAuditStatus())
                .publishStatus(serviceInfo.getPublishStatus())
                .build();
    }

    @Override
    public PageResult<MerchantServiceListItemVO> getMerchantServiceList(Integer pageNum, Integer pageSize) {
        Long merchantId = getCurrentMerchantId();
        Page<ServiceInfo> page = new Page<>(pageNum.longValue(), pageSize.longValue());

        Page<ServiceInfo> servicePage = lambdaQuery()
                .eq(ServiceInfo::getMerchantId, merchantId)
                .eq(ServiceInfo::getDeleted, DeleteStatus.NOT_DELETED.getCode())
                .orderByDesc(ServiceInfo::getCreatedAt)
                .page(page);

        if (CollectionUtils.isEmpty(servicePage.getRecords())) {
            return PageResult.empty(pageNum, pageSize);
        }

        List<Long> categoryIds = servicePage.getRecords().stream()
                .map(ServiceInfo::getCategoryId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, String> categoryMap = categoryService.lambdaQuery()
                .in(ServiceCategory::getId, categoryIds)
                .select(ServiceCategory::getId, ServiceCategory::getName)
                .list()
                .stream()
                .collect(Collectors.toMap(ServiceCategory::getId, ServiceCategory::getName));

        List<MerchantServiceListItemVO> voList = servicePage.getRecords().stream()
                .map(info -> MerchantServiceListItemVO.builder()
                        .serviceId(info.getId())
                        .categoryId(info.getCategoryId())
                    .categoryName(categoryMap.getOrDefault(info.getCategoryId(), "未知分类"))
                    .serviceName(info.getServiceName())
                    .coverUrl(info.getCoverUrl())
                    .mediaUrls(getMediaUrls(info.getId()))
                    .price(info.getPrice())
                        .duration(info.getDuration())
                        .supportHomeService(info.getSupportHomeService())
                        .auditStatus(info.getAuditStatus())
                        .publishStatus(info.getPublishStatus())
                        .salesCount(info.getSalesCount())
                        .createdAt(info.getCreatedAt())
                        .updatedAt(info.getUpdatedAt())
                        .build())
                .collect(Collectors.toList());

        return PageResult.<MerchantServiceListItemVO>builder()
                .items(voList)
                .total(servicePage.getTotal())
                .page(servicePage.getCurrent())
                .pageSize(servicePage.getSize())
                .build();
    }

    @Override
    public PageResult<AdminCatalogServiceListItemVO> getAdminCatalogServices(AdminCatalogServiceQueryDTO queryDTO) {
        // 管理端接口必须先确认当前登录账号是管理员。
        requireCurrentAdmin();
        Page<AdminCatalogServiceListItemVO> page = new Page<>(queryDTO.getPageNum().longValue(), queryDTO.getPageSize().longValue());
        Page<AdminCatalogServiceListItemVO> servicePage = baseMapper.selectAdminServicePage(page, queryDTO);
        if (CollectionUtils.isEmpty(servicePage.getRecords())) {
            return PageResult.empty(queryDTO.getPageNum(), queryDTO.getPageSize());
        }
        return PageResult.of(servicePage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveService(Long serviceId, AdminServiceAuditRemarkDTO request) {
        auditService(serviceId, request.getRemark(), AuditStatus.APPROVED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectService(Long serviceId, AdminServiceAuditRemarkDTO request) {
        auditService(serviceId, request.getRemark(), AuditStatus.REJECTED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateService(Long serviceId, ServiceUpdateDTO serviceUpdateDTO) {
        Long merchantId = getCurrentMerchantId();

        ServiceInfo serviceInfo = lambdaQuery()
                .eq(ServiceInfo::getId, serviceId)
                .eq(ServiceInfo::getDeleted, DeleteStatus.NOT_DELETED.getCode())
                .one();
        if (serviceInfo == null) {
            throw CatalogErrorCode.SERVICE_NOT_FOUND.toException();
        }
        if (!merchantId.equals(serviceInfo.getMerchantId())) {
            throw CatalogErrorCode.SERVICE_FORBIDDEN.toException();
        }

        ServiceCategory serviceCategory = findEnabledCategory(serviceUpdateDTO.getCategoryId());
        List<String> mediaUrls = normalizeTextList(serviceUpdateDTO.getMediaUrls());
        String coverUrl = resolveCoverUrl(serviceUpdateDTO.getCoverUrl(), mediaUrls);
        validateOssImageUrls(coverUrl, mediaUrls);
        BeanUtils.copyProperties(serviceUpdateDTO, serviceInfo);
        serviceInfo.setCoverUrl(coverUrl);
        serviceInfo.setCategoryId(serviceCategory.getId());
        serviceInfo.setUpdatedAt(LocalDateTime.now());
        serviceInfo.setAuditStatus(AuditStatus.PENDING.getCode());
        serviceInfo.setPublishStatus(PublishStatus.DRAFT.getCode());
        // 重新提审时清空上一轮审核备注。
        serviceInfo.setUpdatedBy(merchantId);

        serviceInfo.setUpdatedBy(merchantId);
        if (!updateById(serviceInfo)) {
            throw CatalogErrorCode.SERVICE_SAVE_FAILED.toException();
        }
        tagService.lambdaUpdate()
                .eq(ServiceTag::getServiceId, serviceId)
                .remove();
        saveServiceTags(serviceId, serviceUpdateDTO.getTags(), LocalDateTime.now());

        mediaService.lambdaUpdate()
                .eq(ServiceMedia::getServiceId, serviceId)
                .remove();
        saveServiceMedias(serviceId, mediaUrls, LocalDateTime.now());
        log.info("更新服务成功，serviceId={}", serviceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishService(Long serviceId) {
        Long merchantId = getCurrentMerchantId();

        ServiceInfo serviceInfo = lambdaQuery()
                .eq(ServiceInfo::getId, serviceId)
                .eq(ServiceInfo::getDeleted, DeleteStatus.NOT_DELETED.getCode())
                .one();

        if (serviceInfo == null) {
            throw CatalogErrorCode.SERVICE_NOT_FOUND.toException();
        }
        if (!merchantId.equals(serviceInfo.getMerchantId())) {
            throw CatalogErrorCode.SERVICE_FORBIDDEN.toException();
        }
        if (!AuditStatus.APPROVED.getCode().equals(serviceInfo.getAuditStatus())) {
            throw CatalogErrorCode.SERVICE_PUBLISH_FALSE.toException();
        }
        if (PublishStatus.PUBLISHED.getCode().equals(serviceInfo.getPublishStatus())) {
            log.warn("服务已处于上架状态，serviceId={}", serviceId);
            return;
        }

        serviceInfo.setPublishStatus(PublishStatus.PUBLISHED.getCode());
        serviceInfo.setUpdatedBy(merchantId);
        serviceInfo.setUpdatedAt(LocalDateTime.now());
        if (!updateById(serviceInfo)) {
            throw CatalogErrorCode.SERVICE_SAVE_FAILED.toException();
        }
        log.info("商家上架服务成功，serviceId={}", serviceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unpublishService(Long serviceId) {
        Long merchantId = getCurrentMerchantId();

        ServiceInfo serviceInfo = lambdaQuery()
                .eq(ServiceInfo::getId, serviceId)
                .eq(ServiceInfo::getDeleted, DeleteStatus.NOT_DELETED.getCode())
                .one();

        if (serviceInfo == null) {
            throw CatalogErrorCode.SERVICE_NOT_FOUND.toException();
        }
        if (!merchantId.equals(serviceInfo.getMerchantId())) {
            throw CatalogErrorCode.SERVICE_FORBIDDEN.toException();
        }
        if (PublishStatus.DRAFT.getCode().equals(serviceInfo.getPublishStatus())) {
            log.warn("服务已处于下架状态，serviceId={}", serviceId);
            return;
        }

        serviceInfo.setPublishStatus(PublishStatus.DRAFT.getCode());
        serviceInfo.setUpdatedBy(merchantId);
        serviceInfo.setUpdatedAt(LocalDateTime.now());
        if (!updateById(serviceInfo)) {
            throw CatalogErrorCode.SERVICE_SAVE_FAILED.toException();
        }
        log.info("商家下架服务成功，serviceId={}", serviceId);
    }

    private void auditService(Long serviceId, String remark, AuditStatus targetStatus) {
        UserCurrentInfoDTO currentAdmin = requireCurrentAdmin();
        ServiceInfo serviceInfo = lambdaQuery()
                .eq(ServiceInfo::getId, serviceId)
                .eq(ServiceInfo::getDeleted, DeleteStatus.NOT_DELETED.getCode())
                .one();
        if (serviceInfo == null) {
            throw CatalogErrorCode.SERVICE_NOT_FOUND.toException();
        }
        if (!AuditStatus.PENDING.getCode().equals(serviceInfo.getAuditStatus())) {
            throw new CatalogBizException(HttpStatus.CONFLICT, 40901, "当前服务不在待审核状态");
        }

        // 审核通过或拒绝都只改审核结果，不自动上架。
        serviceInfo.setAuditStatus(targetStatus.getCode());
        serviceInfo.setAuditStatus(targetStatus.getCode());
        serviceInfo.setPublishStatus(PublishStatus.DRAFT.getCode());
        serviceInfo.setAuditRemark(normalizeRemark(remark));
        serviceInfo.setUpdatedBy(currentAdmin.getId());
        serviceInfo.setUpdatedAt(LocalDateTime.now());
        if (!updateById(serviceInfo)) {
            throw new CatalogBizException(HttpStatus.INTERNAL_SERVER_ERROR, 50003, "保存审核结果失败，请稍后重试");
        }
    }

    private UserCurrentInfoDTO requireCurrentAdmin() {
        ApiResponse<UserCurrentInfoDTO> response = userClient.getCurrentUserInfo();
        if (response == null || response.getData() == null || response.getData().getId() == null) {
            throw new CatalogBizException(HttpStatus.UNAUTHORIZED, 40102, "获取当前登录用户失败，请重新登录后重试");
        }
        List<String> roleCodes = response.getData().getRoleCodes();
        if (CollectionUtils.isEmpty(roleCodes) || !roleCodes.contains(ROLE_ADMIN)) {
            throw new CatalogBizException(HttpStatus.FORBIDDEN, 40303, "当前账号没有管理员权限");
        }
        return response.getData();
    }

    private Long getCurrentMerchantId() {
        Long merchantId = userClient.getMerchant();
        if (merchantId == null) {
            throw CatalogErrorCode.MERCHANT_IDENTITY_REQUIRED.toException();
        }
        return merchantId;
    }

    private ServiceCategory findEnabledCategory(Long categoryId) {
        ServiceCategory serviceCategory = categoryService.lambdaQuery()
                .eq(ServiceCategory::getId, categoryId)
                .eq(ServiceCategory::getStatus, CategoryStatus.ENABLED.getCode())
                .one();
        if (serviceCategory == null) {
            throw CatalogErrorCode.CATEGORY_NOT_FOUND.toException();
        }
        return serviceCategory;
    }

    private void saveServiceTags(Long serviceId, List<String> tags, LocalDateTime now) {
        List<String> normalizedTags = normalizeTextList(tags);
        if (normalizedTags.isEmpty()) {
            return;
        }

        List<ServiceTag> serviceTags = normalizedTags.stream()
                .map(tagName -> {
                    ServiceTag serviceTag = new ServiceTag();
                    serviceTag.setServiceId(serviceId);
                    serviceTag.setTagName(tagName);
                    serviceTag.setCreatedAt(now);
                    return serviceTag;
                })
                .collect(Collectors.toList());
        if (!tagService.saveBatch(serviceTags)) {
            throw CatalogErrorCode.SERVICE_SAVE_FAILED.toException();
        }
    }

    private void saveServiceMedias(Long serviceId, List<String> mediaUrls, LocalDateTime now) {
        List<String> normalizedMedias = normalizeTextList(mediaUrls);
        if (normalizedMedias.isEmpty()) {
            return;
        }

        List<ServiceMedia> serviceMedias = new ArrayList<>();
        for (int i = 0; i < normalizedMedias.size(); i++) {
            ServiceMedia serviceMedia = new ServiceMedia();
            serviceMedia.setServiceId(serviceId);
            serviceMedia.setMediaUrl(normalizedMedias.get(i));
            serviceMedia.setSort(i + 1);
            serviceMedia.setCreatedAt(now);
            serviceMedias.add(serviceMedia);
        }
        if (!mediaService.saveBatch(serviceMedias)) {
            throw CatalogErrorCode.SERVICE_SAVE_FAILED.toException();
        }
    }

    private String resolveCoverUrl(String coverUrl, List<String> mediaUrls) {
        String normalizedCoverUrl = normalizeText(coverUrl);
        if (StringUtils.hasText(normalizedCoverUrl)) {
            return normalizedCoverUrl;
        }
        // 未单独传封面时，默认使用第一张服务图，减少前端重复传参。
        return CollectionUtils.isEmpty(mediaUrls) ? null : mediaUrls.get(0);
    }

    private void validateOssImageUrls(String coverUrl, List<String> mediaUrls) {
        validateOssImageUrl(coverUrl);
        if (!CollectionUtils.isEmpty(mediaUrls)) {
            mediaUrls.forEach(this::validateOssImageUrl);
        }
    }

    private void validateOssImageUrl(String imageUrl) {
        if (StringUtils.hasText(imageUrl) && !ossService.isTrustedAccessUrl(imageUrl)) {
            throw new CatalogBizException(HttpStatus.BAD_REQUEST, 40031, "图片地址不合法，请先上传到系统 OSS");
        }
    }

    private List<String> normalizeTextList(List<String> source) {
        if (CollectionUtils.isEmpty(source)) {
            return Collections.emptyList();
        }
        return source.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
    }

    private String normalizeText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String normalizeRemark(String remark) {
        return StringUtils.hasText(remark) ? remark.trim() : null;
    }

    private Map<Long, List<String>> getTagsMap(List<Long> serviceIds) {
        if (CollectionUtils.isEmpty(serviceIds)) {
            return Collections.emptyMap();
        }

        return tagService.lambdaQuery()
                .in(ServiceTag::getServiceId, serviceIds)
                .select(ServiceTag::getServiceId, ServiceTag::getTagName)
                .list()
                .stream()
                .collect(Collectors.groupingBy(
                        ServiceTag::getServiceId,
                        Collectors.mapping(ServiceTag::getTagName, Collectors.toList())
                ));
    }

    private Map<Long, String> getMerchantNameMap(List<Long> merchantIds) {
        List<Long> normalizedIds = merchantIds == null ? Collections.emptyList() : merchantIds.stream()
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        if (normalizedIds.isEmpty()) {
            return Collections.emptyMap();
        }

        ApiResponse<List<MerchantSimpleDTO>> response = internalMerchantClient.listMerchantSimple(normalizedIds);
        if (response == null || CollectionUtils.isEmpty(response.getData())) {
            return Collections.emptyMap();
        }

        return response.getData().stream()
                .filter(item -> item.getMerchantId() != null && StringUtils.hasText(item.getShopName()))
                .collect(Collectors.toMap(
                        MerchantSimpleDTO::getMerchantId,
                        item -> item.getShopName().trim(),
                        (left, right) -> left
                ));
    }

    private List<String> getTagsName(Long serviceId) {
        List<String> tags = tagService.lambdaQuery()
                .eq(ServiceTag::getServiceId, serviceId)
                .select(ServiceTag::getTagName)
                .list()
                .stream()
                .map(ServiceTag::getTagName)
                .collect(Collectors.toList());
        return tags.isEmpty() ? Collections.emptyList() : tags;
    }

    private List<String> getMediaUrls(Long serviceId) {
        List<String> mediaUrls = mediaService.lambdaQuery()
                .eq(ServiceMedia::getServiceId, serviceId)
                .orderByAsc(ServiceMedia::getSort)
                .select(ServiceMedia::getMediaUrl)
                .list()
                .stream()
                .map(ServiceMedia::getMediaUrl)
                .collect(Collectors.toList());
        return mediaUrls.isEmpty() ? Collections.emptyList() : mediaUrls;
    }

    private boolean isVisibleToUser(ServiceInfo serviceInfo) {
        return DeleteStatus.NOT_DELETED.getCode().equals(serviceInfo.getDeleted())
                && AuditStatus.APPROVED.getCode().equals(serviceInfo.getAuditStatus())
                && PublishStatus.PUBLISHED.getCode().equals(serviceInfo.getPublishStatus());
    }
}
