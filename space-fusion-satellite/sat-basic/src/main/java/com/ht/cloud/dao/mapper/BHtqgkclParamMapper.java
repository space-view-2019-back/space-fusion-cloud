package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.htqgkcl.QueryHtqgkclParamDto;
import com.ht.cloud.model.entity.BHtqgkclParam;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2024-06-21
 */
public interface BHtqgkclParamMapper extends BaseMapper<BHtqgkclParam> {

    Page<BHtqgkclParam> listPage(@Param("query") QueryHtqgkclParamDto dto);
}
