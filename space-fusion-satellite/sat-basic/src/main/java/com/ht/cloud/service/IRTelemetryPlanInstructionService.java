package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QueryInstructionRecordDTO;
import com.ht.cloud.model.dto.ins.InstructionJoinParamDTO;
import com.ht.cloud.model.dto.telemetry.QueryTelemetryListDto;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.vo.ins.InstructionJoinParamVo;
import com.ht.cloud.model.vo.ins.InstructionRecordVo;
import com.ht.cloud.model.vo.telemetry.TelemetryVO;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-01
 */
public interface IRTelemetryPlanInstructionService extends IService<RTelemetryPlanInstruction> {

    void updateUploadInstructionSort(Long satelliteId, Integer sort);

    List<InstructionJoinParamVo> joinParam(InstructionJoinParamDTO query);

    void updateApplicationInfo(Long applicationId, String format);

    Page<InstructionRecordVo> sendList(QueryInstructionRecordDTO query);

    List<TelemetryVO> telemetryList(QueryTelemetryListDto query);

    Map<Long, Integer> planInsGroup(List<Long> list);

    void resetSort(Long telemetryPlanId);
}
