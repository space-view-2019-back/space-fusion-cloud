package com.ht.cloud.dao.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.data.QueryAisHistoryDto;
import com.ht.cloud.model.entity.BAisHistory;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-08-01
 */
@DS("sat-db")
public interface BAisHistoryMapper extends BaseMapper<BAisHistory> {

    Page<BAisHistory> listPage(@Param("query") QueryAisHistoryDto queryDto);
}
