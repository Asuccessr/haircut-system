package com.lin.hscatalog.mapper;

import com.lin.hscatalog.domain.po.ServiceCategory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 服务分类表 Mapper 接口
 * </p>
 *
 * @author 霖
 * @since 2026-04-16
 */
public interface ServiceCategoryMapper extends BaseMapper<ServiceCategory> {

    @Select("select * from service_category")
    List<ServiceCategory> selectAllCategory();
}
