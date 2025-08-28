package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.InstructionJoinParamDTO;
import com.ht.cloud.model.entity.STelemetryPlanInstructionLog;
import com.ht.cloud.model.vo.param.InstructionJoinParamVo;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-12-03
 */
public interface ISTelemetryPlanInstructionLogService extends IService<STelemetryPlanInstructionLog> {

    Page<InstructionJoinParamVo> joinParam(InstructionJoinParamDTO query);
}
