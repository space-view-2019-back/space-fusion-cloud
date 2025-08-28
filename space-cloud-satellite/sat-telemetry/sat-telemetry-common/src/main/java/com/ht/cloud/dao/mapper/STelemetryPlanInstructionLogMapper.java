package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.InstructionJoinParamDTO;
import com.ht.cloud.model.entity.STelemetryPlanInstructionLog;
import com.ht.cloud.model.vo.param.InstructionJoinParamVo;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-12-03
 */
public interface STelemetryPlanInstructionLogMapper extends BaseMapper<STelemetryPlanInstructionLog> {


    Page<InstructionJoinParamVo> sendInstructionList(@Param("query") InstructionJoinParamDTO query);

}
