package com.sf.form.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.model.dto.ProcessApprovalOperateDTO;
import com.sf.form.model.dto.ProcessApprovalQueryDTO;
import com.sf.form.model.dto.ProcessApprovalSubmitDTO;
import com.sf.form.model.enums.ProcessApprovalStatusEnum;
import com.sf.form.model.vo.ProcessApprovalVO;
import com.sf.form.model.vo.ProcessDefinitionValidationVO;
import com.sf.form.service.IBProcessApprovalRecordService;
import com.sf.form.service.IFlowableProcessService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 流程审批控制器
 * 提供给前端的审批流程相关接口
 *
 * @author system
 * @since 2025-01-01
 */
@Slf4j
@RestController
@RequestMapping("/process/approval")
@RequiredArgsConstructor
@Validated
@SatPermission(apiDesc = "流程审批控制器", satellite = false)
public class ProcessApprovalController {

    private final IBProcessApprovalRecordService approvalRecordService;
    private final IFlowableProcessService flowableProcessService;

    /**
     * 提交审批流程
     * 支持低代码表单的主表和子表数据提交
     */
    @PostMapping("/submit")
    @SatPermission(apiDesc = "提交审批流程", satellite = false)
    public CommonResponse<Long> submitApproval(@Valid @RequestBody ProcessApprovalSubmitDTO submitDTO) {
        log.info("收到审批提交请求，业务类型：{}，关联业务ID：{}", submitDTO.getBusType(), submitDTO.getRefId());
        
        try {
            submitDTO.setCurrentUserId(SpaceFusionStpUtil.getLoginId());
            Long approvalRecordId = approvalRecordService.submitApproval(submitDTO);
            return CommonResponse.success(approvalRecordId);
            
        } catch (Exception e) {
            log.error("提交审批流程失败", e);
            return CommonResponse.error("提交审批流程失败: " + e.getMessage());
        }
    }

    /**
     * 处理审批操作（同意、拒绝、撤销等）
     */
    @PostMapping("/operate")
    @SatPermission(apiDesc = "处理审批操作", satellite = false)
    public CommonResponse<Boolean> processApproval(@Valid @RequestBody ProcessApprovalOperateDTO operateDTO) {
        log.info("收到审批操作请求，记录ID：{}，操作类型：{}", 
                operateDTO.getApprovalRecordId(), operateDTO.getOperationType());
        
        try {
            Boolean result = approvalRecordService.processApproval(operateDTO);
            return result ? CommonResponse.success(result) : CommonResponse.error("审批操作失败");
            
        } catch (Exception e) {
            log.error("处理审批操作失败", e);
            return CommonResponse.error("处理审批操作失败: " + e.getMessage());
        }
    }

    /**
     * 分页查询审批记录
     */
    @PostMapping("/query/page")
    @SatPermission(apiDesc = "分页查询审批记录", satellite = false)
    public CommonResponse<IPage<ProcessApprovalVO>> queryApprovalPage(@Valid @RequestBody ProcessApprovalQueryDTO queryDTO) {
        log.info("收到审批记录查询请求，页码：{}，页大小：{}", queryDTO.getPageNum(), queryDTO.getPageSize());
        
        try {
            IPage<ProcessApprovalVO> page = approvalRecordService.queryApprovalPage(queryDTO);
            return CommonResponse.success(page);
            
        } catch (Exception e) {
            log.error("查询审批记录失败", e);
            return CommonResponse.error("查询审批记录失败: " + e.getMessage());
        }
    }

    /**
     * 获取审批详情
     */
    @GetMapping("/detail/{id}")
    @SatPermission(apiDesc = "获取审批详情", satellite = false)
    public CommonResponse<ProcessApprovalVO> getApprovalDetail(@PathVariable("id") Long id) {
        log.info("收到审批详情查询请求，记录ID：{}", id);
        
        try {
            ProcessApprovalVO detail = approvalRecordService.getApprovalDetail(id);
            return CommonResponse.success(detail);
            
        } catch (Exception e) {
            log.error("获取审批详情失败，记录ID：{}", id, e);
            return CommonResponse.error("获取审批详情失败: " + e.getMessage());
        }
    }

    /**
     * 撤销审批流程
     */
    @PostMapping("/cancel/{id}")
    @SatPermission(apiDesc = "撤销审批流程", satellite = false)
    public CommonResponse<Boolean> cancelApproval(@PathVariable("id") Long id, 
                                                 @RequestParam("reason") String reason) {
        log.info("收到撤销审批请求，记录ID：{}，理由：{}", id, reason);
        
        try {
            Boolean result = approvalRecordService.cancelApproval(id, reason);
            return result ? CommonResponse.success(result) : CommonResponse.error("撤销审批失败");
            
        } catch (Exception e) {
            log.error("撤销审批失败，记录ID：{}", id, e);
            return CommonResponse.error("撤销审批失败: " + e.getMessage());
        }
    }

    /**
     * 暂停审批流程
     */
    @PostMapping("/suspend/{id}")
    @SatPermission(apiDesc = "暂停审批流程", satellite = false)
    public CommonResponse<Boolean> suspendApproval(@PathVariable("id") Long id, 
                                                  @RequestParam("reason") String reason) {
        log.info("收到暂停审批请求，记录ID：{}，理由：{}", id, reason);
        
        try {
            Boolean result = approvalRecordService.suspendApproval(id, reason);
            return result ? CommonResponse.success(result) : CommonResponse.error("暂停审批失败");
            
        } catch (Exception e) {
            log.error("暂停审批失败，记录ID：{}", id, e);
            return CommonResponse.error("暂停审批失败: " + e.getMessage());
        }
    }

    /**
     * 恢复审批流程
     */
    @PostMapping("/resume/{id}")
    @SatPermission(apiDesc = "恢复审批流程", satellite = false)
    public CommonResponse<Boolean> resumeApproval(@PathVariable("id") Long id, 
                                                 @RequestParam("reason") String reason) {
        log.info("收到恢复审批请求，记录ID：{}，理由：{}", id, reason);
        
        try {
            Boolean result = approvalRecordService.resumeApproval(id, reason);
            return result ? CommonResponse.success(result) : CommonResponse.error("恢复审批失败");
            
        } catch (Exception e) {
            log.error("恢复审批失败，记录ID：{}", id, e);
            return CommonResponse.error("恢复审批失败: " + e.getMessage());
        }
    }

    /**
     * 获取我的待办任务数量
     */
    @GetMapping("/my/pending/count")
    @SatPermission(apiDesc = "获取我的待办任务数量", satellite = false)
    public CommonResponse<Long> getMyPendingTaskCount() {
        try {
            // 从当前登录用户上下文获取用户ID
            Long currentUserId = getCurrentUserId();
            Long count = approvalRecordService.getMyPendingTaskCount(currentUserId);
            return CommonResponse.success(count);
            
        } catch (Exception e) {
            log.error("获取待办任务数量失败", e);
            return CommonResponse.error("获取待办任务数量失败: " + e.getMessage());
        }
    }

    /**
     * 获取我的申请统计
     */
    @GetMapping("/my/application/statistics")
    @SatPermission(apiDesc = "获取我的申请统计", satellite = false)
    public CommonResponse<Map<ProcessApprovalStatusEnum, Long>> getMyApplicationStatistics() {
        try {
            // 从当前登录用户上下文获取用户ID
            Long currentUserId = getCurrentUserId();
            Map<ProcessApprovalStatusEnum, Long> statistics = 
                    approvalRecordService.getMyApplicationStatistics(currentUserId);
            return CommonResponse.success(statistics);
            
        } catch (Exception e) {
            log.error("获取申请统计失败", e);
            return CommonResponse.error("获取申请统计失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户待办任务列表
     */
    @GetMapping("/my/tasks")
    @SatPermission(apiDesc = "获取用户待办任务列表", satellite = false)
    public CommonResponse<List<Map<String, Object>>> getMyPendingTasks(@RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                                      @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize) {
        try {
            // 从当前登录用户上下文获取用户ID
            Long currentUserId = getCurrentUserId();
            List<Map<String, Object>> tasks = flowableProcessService.getPendingTasks(currentUserId, pageNum, pageSize);
            return CommonResponse.success(tasks);
            
        } catch (Exception e) {
            log.error("获取待办任务列表失败", e);
            return CommonResponse.error("获取待办任务列表失败: " + e.getMessage());
        }
    }

    /**
     * 验证流程定义
     */
    @PostMapping("/validate/definition")
    @SatPermission(apiDesc = "验证流程定义", satellite = false)
    public CommonResponse<ProcessDefinitionValidationVO> validateProcessDefinition(@RequestBody Map<String, String> request) {
        String processDefinitionJson = request.get("processDefinitionJson");
        
        try {
            boolean isValid = flowableProcessService.validateProcessDefinition(processDefinitionJson);
            
            ProcessDefinitionValidationVO validationVO = new ProcessDefinitionValidationVO()
                    .setValid(isValid)
                    .setMessage(isValid ? "流程定义验证通过" : "流程定义格式不正确");
            
            return CommonResponse.success(validationVO);
            
        } catch (Exception e) {
            log.error("验证流程定义失败", e);
            ProcessDefinitionValidationVO validationVO = new ProcessDefinitionValidationVO()
                    .setValid(false)
                    .setMessage("验证流程定义失败: " + e.getMessage());
            return CommonResponse.success(validationVO);
        }
    }

    /**
     * 获取流程图片
     */
    @GetMapping("/image/{processInstanceId}")
    @SatPermission(apiDesc = "获取流程图片", satellite = false)
    public CommonResponse<String> getProcessImage(@PathVariable("processInstanceId") String processInstanceId) {
        try {
            String imageUrl = flowableProcessService.generateProcessImage(processInstanceId);
            return CommonResponse.success(imageUrl);
            
        } catch (Exception e) {
            log.error("获取流程图片失败，流程实例ID：{}", processInstanceId, e);
            return CommonResponse.error("获取流程图片失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前用户ID
     */
    private Long getCurrentUserId() {
        return SpaceFusionStpUtil.getLoginId();
    }
} 