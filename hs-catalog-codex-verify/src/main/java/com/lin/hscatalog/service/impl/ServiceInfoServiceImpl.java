package com.lin.hscatalog.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hscatalog.client.UserClient;
import com.lin.hscatalog.domain.dto.ServiceCreateDTO;
import com.lin.hscatalog.domain.dto.ServiceQueryDTO;
import com.lin.hscatalog.domain.po.ServiceCategory;
import com.lin.hscatalog.domain.po.ServiceInfo;
import com.lin.hscatalog.domain.po.ServiceMedia;
import com.lin.hscatalog.domain.po.ServiceTag;
import com.lin.hscatalog.domain.vo.ServiceDetailVO;
import com.lin.hscatalog.domain.vo.ServiceListItemVO;
import com.lin.hscatalog.exception.CatalogErrorCode;
import com.lin.hscatalog.mapper.ServiceInfoMapper;
import com.lin.hscatalog.response.PageResult;
import com.lin.hscatalog.service.IServiceCategoryService;
import com.lin.hscatalog.service.IServiceInfoService;
import com.lin.hscatalog.service.IServiceMediaService;
import com.lin.hscatalog.service.IServiceTagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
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
 * <p>
 * 服务主表 服务实现类
 * </p>
 *
 * @author 雨
 * @since 2026-04-16
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ServiceInfoServiceImpl extends ServiceImpl<ServiceInfoMapper, ServiceInfo> implements IServiceInfoService {
    private static final Integer NOT_DELETED = 0;
    private static final Integer DELETED = 1;
    private static final Integer CATEGORY_ENABLED = 1;
    private static final String AUDIT_STATUS_PENDING = "PENDING";
    private static final String AUDIT_STATUS_APPROVED = "APPROVED";
    private static final String PUBLISH_STATUS_DRAFT = "DRAFT";
    private static final String PUBLISH_STATUS_PUBLISHED = "PUBLISHED";

    private final UserClient userClient;
    private final IServiceTagService tagService;
    private final IServiceCategoryService categoryService;
    private final IServiceMediaService mediaService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addService(ServiceCreateDTO serviceCreateDTO) {
        Long merchantId = getCurrentMerchantId();
        ServiceCategory serviceCategory = findEnabledCategory(serviceCreateDTO.getCategoryId());
        LocalDateTime now = LocalDateTime.now();

        ServiceInfo serviceInfo = new ServiceInfo();
        // 先写入服务主表基础信息。
        BeanUtils.copyProperties(serviceCreateDTO, serviceInfo);
        serviceInfo.setMerchantId(merchantId);
        serviceInfo.setCategoryId(serviceCategory.getId());
        serviceInfo.setAuditStatus(AUDIT_STATUS_PENDING);
        serviceInfo.setPublishStatus(PUBLISH_STATUS_DRAFT);
        serviceInfo.setSalesCount(0);
        serviceInfo.setDeleted(NOT_DELETED);
        serviceInfo.setCreatedBy(merchantId);
        serviceInfo.setUpdatedBy(merchantId);
        serviceInfo.setCreatedAt(now);
        serviceInfo.setUpdatedAt(now);
        if (!save(serviceInfo)) {
            throw CatalogErrorCode.SERVICE_SAVE_FAILED.toException();
        }

        // 新增服务要写主表、标签、图片三类数据。
        saveServiceTags(serviceInfo.getId(), serviceCreateDTO.getTags(), now);
        saveServiceMedias(serviceInfo.getId(), serviceCreateDTO.getMediaUrls(), now);
        log.info("创建服务成功，服务ID={}", serviceInfo.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteService(Long serviceId) {
        Long merchantId = getCurrentMerchantId();
        ServiceInfo serviceInfo = lambdaQuery()
                .eq(ServiceInfo::getId, serviceId)
                .eq(ServiceInfo::getDeleted, NOT_DELETED)
                .one();

        if (serviceInfo == null) {
            throw CatalogErrorCode.SERVICE_NOT_FOUND.toException();
        }
        if (!merchantId.equals(serviceInfo.getMerchantId())) {
            // 删除只允许当前商户操作自己的服务。
            throw CatalogErrorCode.SERVICE_FORBIDDEN.toException();
        }

        // 删除走逻辑删除，保留审计数据。
        serviceInfo.setDeleted(DELETED);
        serviceInfo.setUpdatedBy(merchantId);
        serviceInfo.setUpdatedAt(LocalDateTime.now());
        if (!updateById(serviceInfo)) {
            throw CatalogErrorCode.SERVICE_DELETE_FAILED.toException();
        }
    }

    @Override
    public PageResult<ServiceListItemVO> getServiceList(ServiceQueryDTO queryDTO) {
        Page<ServiceListItemVO> page = new Page<>(queryDTO.getPageNum().longValue(), queryDTO.getPageSize().longValue());
        // 列表只查可公开服务。
        Page<ServiceListItemVO> servicePage = baseMapper.selectPublicServicePage(page, queryDTO);
        if (CollectionUtils.isEmpty(servicePage.getRecords())) {
            return PageResult.empty(queryDTO.getPageNum(), queryDTO.getPageSize());
        }

        // 分页后再批量补标签，避免 N+1。
        Map<Long, List<String>> tagsMap = getTagsMap(servicePage.getRecords().stream()
                .map(ServiceListItemVO::getServiceId)
                .collect(Collectors.toList()));
        servicePage.getRecords().forEach(item -> item.setTags(tagsMap.getOrDefault(item.getServiceId(), Collections.emptyList())));
        return PageResult.of(servicePage);
    }

    @Override
    public ServiceDetailVO getServiceDetail(Long serviceId) {
        ServiceInfo serviceInfo = getById(serviceId);
        if (serviceInfo == null || DELETED.equals(serviceInfo.getDeleted())) {
            throw CatalogErrorCode.SERVICE_NOT_FOUND.toException();
        }
        if (!isVisibleToUser(serviceInfo)) {
            // 详情接口与列表保持同样的可见性规则。
            throw CatalogErrorCode.SERVICE_NOT_VISIBLE.toException();
        }

        String categoryName = Optional.ofNullable(categoryService.getById(serviceInfo.getCategoryId()))
                .map(ServiceCategory::getName)
                .orElse("未知分类");

        // 图片和标签允许为空，不作为异常处理。
        List<String> mediaUrls = getMediaUrls(serviceId);
        List<String> tags = getTagsName(serviceId);

        return ServiceDetailVO.builder()
                .serviceId(serviceInfo.getId())
                .merchantId(serviceInfo.getMerchantId())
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

    private Long getCurrentMerchantId() {
        Long merchantId = userClient.getMerchant();
        if (merchantId == null) {
            log.error("获取商户身份失败，无法继续处理服务操作");
            throw CatalogErrorCode.MERCHANT_IDENTITY_REQUIRED.toException();
        }
        return merchantId;
    }

    private ServiceCategory findEnabledCategory(Long categoryId) {
        ServiceCategory serviceCategory = categoryService.lambdaQuery()
                .eq(ServiceCategory::getId, categoryId)
                .eq(ServiceCategory::getStatus, CATEGORY_ENABLED)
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

    private Map<Long, List<String>> getTagsMap(List<Long> serviceIds) {
        if (CollectionUtils.isEmpty(serviceIds)) {
            return Collections.emptyMap();
        }

        Map<Long, List<String>> tagsMap = tagService.lambdaQuery()
                .in(ServiceTag::getServiceId, serviceIds)
                .select(ServiceTag::getServiceId, ServiceTag::getTagName)
                .list()
                .stream()
                .collect(Collectors.groupingBy(
                        ServiceTag::getServiceId,
                        Collectors.mapping(ServiceTag::getTagName, Collectors.toList())
                ));
        // 无标签是正常情况，返回空列表即可。
        return tagsMap;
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
        return NOT_DELETED.equals(serviceInfo.getDeleted())
                && AUDIT_STATUS_APPROVED.equals(serviceInfo.getAuditStatus())
                && PUBLISH_STATUS_PUBLISHED.equals(serviceInfo.getPublishStatus());
    }
}
