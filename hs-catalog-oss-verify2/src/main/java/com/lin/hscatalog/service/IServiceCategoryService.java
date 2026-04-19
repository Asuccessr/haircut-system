package com.lin.hscatalog.service;

import com.lin.hscatalog.domain.po.ServiceCategory;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hscatalog.domain.vo.ServiceCategoryVO;
import jakarta.validation.Valid;

import java.util.List;

/**
 * <p>
 * 服务分类表 服务类
 * </p>
 *
 * @author 霖
 * @since 2026-04-16
 */
public interface IServiceCategoryService extends IService<ServiceCategory> {

    List<ServiceCategoryVO> getServiceCategory();
}
