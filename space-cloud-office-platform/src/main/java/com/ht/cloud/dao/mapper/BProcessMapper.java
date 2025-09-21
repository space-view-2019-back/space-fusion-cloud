package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.process.QueryProcessCenterDTO;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.entity.BProcess;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
public interface BProcessMapper extends BaseMapper<BProcess> {

    Page<BProcess> listPage(QueryProcessDTO queryDto);

    BProcess getDetail(@Param("dataId") Long dataId,@Param("refId") Long refId);

    Page<BProcess> centerPage(QueryProcessCenterDTO queryDto);

    Integer handApplyCount(@Param("loginId") Long loginId);
}
