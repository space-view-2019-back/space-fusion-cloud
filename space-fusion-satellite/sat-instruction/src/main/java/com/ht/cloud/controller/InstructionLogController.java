package com.ht.cloud.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ht.cloud.model.entity.STelemetryPlanInstructionLog;
import com.ht.cloud.service.ISTelemetryPlanInstructionLogService;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 指令日志相关接口
 * @author: JiachengLai
 * @create: 2021-04-30
 **/
@Tag(name = "instructionLogController", description = "提供指令日志查询功能")
@RestController
@RequestMapping("/instructionLog")
public class InstructionLogController {

    @Autowired
    private ISTelemetryPlanInstructionLogService instructionLogService;

    /**
     * 查询指令日志（指令日志中包含指令信息）
     *
     * @param satelliteId 卫星ID
     * @param startTime   插入开始时间
     * @param endTime     插入结束时间
     * @return 指令日志List
     */
    @Operation(summary = "查询指令日志", description = "根据卫星ID和时间范围查询指令日志（指令日志中包含指令信息）")
    @PostMapping(value = "/query")
    public CommonResponse<List<STelemetryPlanInstructionLog>> query(
            @RequestParam("satelliteId") Long satelliteId,
            @RequestParam("startTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam("endTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        LambdaQueryWrapper<STelemetryPlanInstructionLog> instructionLogWrapper = Wrappers.lambdaQuery();
        instructionLogWrapper
                .eq(STelemetryPlanInstructionLog::getSatelliteId, satelliteId)
                .between(STelemetryPlanInstructionLog::getSatelliteTime, startTime, endTime)
                .orderByAsc(STelemetryPlanInstructionLog::getSatelliteTime);
        return CommonResponse.success(instructionLogService.listWithInstruction(instructionLogWrapper));
    }
}
