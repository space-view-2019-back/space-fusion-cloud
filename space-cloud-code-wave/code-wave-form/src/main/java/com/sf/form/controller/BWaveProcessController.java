package com.sf.form.controller;

import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.BWaveProcessSubmitDTO;
import com.sf.form.model.entity.BWaveProcess;
import com.sf.form.model.vo.ProcessConfigInfo;
import com.sf.form.service.BWaveProcessService;
import com.sf.form.service.IBProcessDefinitionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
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

    private final BWaveProcessService waveProcessService;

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
