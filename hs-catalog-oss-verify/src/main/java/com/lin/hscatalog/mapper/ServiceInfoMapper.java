package com.lin.hscatalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lin.hscatalog.domain.dto.AdminCatalogServiceQueryDTO;
import com.lin.hscatalog.domain.dto.ServiceQueryDTO;
import com.lin.hscatalog.domain.po.ServiceInfo;
import com.lin.hscatalog.domain.vo.AdminCatalogServiceListItemVO;
import com.lin.hscatalog.domain.vo.ServiceListItemVO;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 服务主表 Mapper 接口
 * </p>
 *
 * @author 雨
 * @since 2026-04-16
 */
public interface ServiceInfoMapper extends BaseMapper<ServiceInfo> {

    Page<ServiceListItemVO> selectPublicServicePage(Page<ServiceListItemVO> page, @Param("query") ServiceQueryDTO query);

    Page<AdminCatalogServiceListItemVO> selectAdminServicePage(Page<AdminCatalogServiceListItemVO> page,
                                                               @Param("query") AdminCatalogServiceQueryDTO query);
}
