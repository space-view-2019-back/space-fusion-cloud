package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.QueryInstructionRecordDTO;
import com.ht.cloud.model.dto.ins.InstructionJoinParamDTO;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.vo.ins.InstructionJoinParamVo;
import com.ht.cloud.model.vo.ins.InstructionRecordVo;
import com.sf.core.model.vo.count.CountGroupVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-01
 */
public interface RTelemetryPlanInstructionMapper extends BaseMapper<RTelemetryPlanInstruction> {

    @Update("update r_telemetry_plan_instruction set sort = sort+1 where satellite_id = #{satelliteId} and instruction_send_type = 6 and send_status = 0 and sort >= #{sort} ")
    void updateUploadInstructionSort(@Param("satelliteId") Long satelliteId, @Param("sort") Integer sort);


    List<InstructionJoinParamVo> queryInsSendLog(InstructionJoinParamDTO query);

    void updateApplicationInfo(@Param("applicationId") Long applicationId, @Param("handleUser") String handleUser, @Param("updateMsg") String updateMsg);

    Page<InstructionRecordVo> sendList(@Param("query") QueryInstructionRecordDTO query);

    List<CountGroupVO> planInsGroup(List<Long> list);

    void resetSort(@Param("dataList") List<RTelemetryPlanInstruction> telemetryPlanInstructions);
}
