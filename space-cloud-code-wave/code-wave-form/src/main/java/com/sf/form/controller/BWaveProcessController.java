package com.sf.form.controller;

import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.model.dto.BWaveProcessSubmitDTO;
import com.sf.form.model.dto.process.ApplyProcessNodeDTO;
import com.sf.form.model.entity.BWaveProcess;
import com.sf.form.service.IBWaveProcessNodeService;
import com.sf.form.service.IBWaveProcessService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 流程控制器
 * 提供流程相关的API接口
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@RestController
@RequestMapping("/api/wave-process")
@RequiredArgsConstructor
public class BWaveProcessController {


    @Autowired
    private final IBWaveProcessService waveProcessService;

    @Autowired
    private final IBWaveProcessNodeService waveProcessNodeService;

    /**
     * 提交流程
     * 将前端筛选过的节点转换为流程和节点数据并保存
     *
     * @param submitDTO 流程提交数据
     * @return 流程ID
     */
    @PostMapping("/submit")
    public CommonResponse<Long> submitProcess(@RequestBody BWaveProcessSubmitDTO submitDTO) {
        log.info("接收到流程提交请求，标题：{}", submitDTO.getTitle());
        Long processId = waveProcessService.submitProcess(submitDTO);
        return CommonResponse.success(processId);
    }

    /**
     * 发起审批节点
     *
     * @param applyProcessNodeDTO 审批节点请求参数，包含节点ID和处理信息
     * @return 处理结果
     */
    @SatPermission(apiDesc = "发起审批")
    @PostMapping("/applyNode")
    public CommonResponse<String> applyNode(@RequestBody @Valid ApplyProcessNodeDTO applyProcessNodeDTO) {
        applyProcessNodeDTO.setLoginId(SpaceFusionStpUtil.getLoginId());
        // 开启审批，调用方式
        // waveProcessService.applyNode(ApplyProcessNodeDTO.complete(processNodes.getFirst().getId(), loginId));
        return waveProcessNodeService.applyNode(applyProcessNodeDTO);
    }


    /**
     * 根据ID获取流程信息
     *
     * @param processId 流程ID
     * @return 流程信息
     */
    @GetMapping("/{processId}")
    public CommonResponse<BWaveProcess> getProcessById(@PathVariable Long processId) {
        log.info("获取流程信息，流程ID：{}", processId);
        
        BWaveProcess process = waveProcessService.getProcessById(processId);
        
        return CommonResponse.success(process);
    }

    /**
     * 更新流程状态
     *
     * @param processId 流程ID
     * @param status 状态
     * @param handleSequence 处理节点序号
     * @return 操作结果
     */
    @PutMapping("/{processId}/status")
    public CommonResponse<Void> updateProcessStatus(@PathVariable Long processId, 
                                                   @RequestParam Integer status, 
                                                   @RequestParam(required = false) Integer handleSequence) {
        log.info("更新流程状态，流程ID：{}，状态：{}，处理节点序号：{}", processId, status, handleSequence);
        
        waveProcessService.updateProcessStatus(processId, status, handleSequence);
        
        return CommonResponse.success();
    }
}
