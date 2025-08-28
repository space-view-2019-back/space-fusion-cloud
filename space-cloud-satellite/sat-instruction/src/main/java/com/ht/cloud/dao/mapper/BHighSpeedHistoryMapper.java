package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.QueryHighInsAppDto;
import com.ht.cloud.model.entity.BHighSpeedHistory;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2024-06-27
 */
public interface BHighSpeedHistoryMapper extends BaseMapper<BHighSpeedHistory> {

    Page<BHighSpeedHistory> listPage(@Param("query") QueryHighInsAppDto queryDto);
}
