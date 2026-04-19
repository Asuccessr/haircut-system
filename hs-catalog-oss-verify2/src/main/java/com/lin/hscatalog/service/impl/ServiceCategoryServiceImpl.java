package com.lin.hscatalog.service.impl;

import com.lin.hscatalog.domain.po.ServiceCategory;
import com.lin.hscatalog.domain.vo.ServiceCategoryVO;
import com.lin.hscatalog.mapper.ServiceCategoryMapper;
import com.lin.hscatalog.service.IServiceCategoryService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 服务分类表 服务实现类
 * </p>
 *
 * @author 霖
 * @since 2026-04-16
 */
@Service
@RequiredArgsConstructor
public class ServiceCategoryServiceImpl extends ServiceImpl<ServiceCategoryMapper, ServiceCategory> implements IServiceCategoryService {

    private final ServiceCategoryMapper ServiceCategoryMapper;

    @Override
    public List<ServiceCategoryVO> getServiceCategory() {
        List<ServiceCategory> serviceCategories = selectAllCategory();
        List<ServiceCategoryVO> serviceCategoryVO=new ArrayList<>();
        //将查询出来的服务数据转换成服务分类返回对象
        for (ServiceCategory serviceCategory : serviceCategories) {
            ServiceCategoryVO serviceCategoryVO1 = ServiceCategoryVO.builder()
                    .id(serviceCategory.getId())
                    .name(serviceCategory.getName())
                    .icon(serviceCategory.getIcon())
                    .sort(serviceCategory.getSort())
                    .build();
            serviceCategoryVO.add(serviceCategoryVO1);
        }
        return serviceCategoryVO;
    }

    private List<ServiceCategory> selectAllCategory() {
        List<ServiceCategory> serviceCategories = ServiceCategoryMapper.selectAllCategory();
        return serviceCategories;
    }
}
