package com.wfms.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wfms.dto.process.QueryWbsProgressProcessDTO;
import com.wfms.dto.user.QueryProcessDTO;
import com.wfms.entity.BProcess;
import com.wfms.vo.process.ProcessVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
public interface BProcessMapper extends BaseMapper<BProcess> {
    Page<ProcessVo> getListPage(@Param("query") QueryProcessDTO query);

    List<BProcess> getWbsProgressProcess(@Param("query") QueryWbsProgressProcessDTO query);
}
