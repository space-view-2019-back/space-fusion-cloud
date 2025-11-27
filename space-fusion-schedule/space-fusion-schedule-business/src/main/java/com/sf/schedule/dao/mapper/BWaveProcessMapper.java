package com.sf.schedule.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.schedule.model.dto.QueryWaveProcessCenterDTO;
import com.sf.schedule.model.entity.BWaveProcess;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.schedule.model.vo.WaveProcessVO;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 流程表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-10-17
 */
public interface BWaveProcessMapper extends BaseMapper<BWaveProcess> {
    Page<WaveProcessVO> centerPage(QueryWaveProcessCenterDTO queryDto);

    BWaveProcess getDetail(@Param("dataId") Long dataId, @Param("refId") Long refId);

    Integer handApplyCount(@Param("loginId") Long loginId);
}
