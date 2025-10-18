package com.sf.form.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.form.model.dto.QueryWaveProcessCenterDTO;
import com.sf.form.model.entity.BWaveProcess;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.form.model.vo.WaveProcessVO;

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
}
