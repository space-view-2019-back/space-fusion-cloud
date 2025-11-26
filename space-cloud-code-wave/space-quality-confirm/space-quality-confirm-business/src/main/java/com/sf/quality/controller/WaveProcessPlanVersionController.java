package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.process.ProcessCallbackBO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.quality.model.dto.processPlan.ProcessPlanDefinitionCreateDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanDefinitionUpdateDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanQueryDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanVersionCreateDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanVersionStartApprovalDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanVersionUpdateDTO;
import com.sf.quality.model.dto.remoteProcess.ProcessCallbackDTO;
import com.sf.quality.model.enums.ProcessPlanVersionStatus;
import com.sf.quality.model.vo.ProcessPlanDefinitionVO;
import com.sf.quality.model.vo.ProcessPlanVersionDetailVO;
import com.sf.quality.model.vo.ProcessPlanVersionVO;
import com.sf.quality.service.IBWaveProcessPlanDefinitionService;
import com.sf.quality.service.IBWaveProcessPlanVersionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

/**
 * 流程策划版本管理控制器
 * 提供流程策划定义和版本管理的REST API接口
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@RestController
@RequestMapping("/wave-process-plan-version")
@RequiredArgsConstructor
@SatPermission(apiDesc = "流程策划版本管理控制器")
public class WaveProcessPlanVersionController {

    private final IBWaveProcessPlanDefinitionService processPlanDefinitionService;
    private final IBWaveProcessPlanVersionService processPlanVersionService;

    // ==================== 流程策划定义管理 ====================

    /**
     * 创建流程策划定义
     *
     * @param createDTO 创建请求
     * @return 流程策划定义ID
     */
    @PostMapping("/definition/create")
    @SatPermission(apiDesc = "创建流程策划定义")
    public CommonResponse<Long> createProcessPlanDefinition(@Valid @RequestBody ProcessPlanDefinitionCreateDTO createDTO) {
        log.info("收到创建流程策划定义请求，名称：{}", createDTO.getName());

        try {
            Long processPlanDefinitionId = processPlanDefinitionService.createProcessPlanDefinition(createDTO);
            return CommonResponse.success(processPlanDefinitionId);
        } catch (Exception e) {
            log.error("创建流程策划定义失败", e);
            return CommonResponse.error("创建流程策划定义失败：" + e.getMessage());
        }
    }

    /**
     * 更新流程策划定义
     *
     * @param updateDTO 更新请求
     * @return 是否成功
     */
    @PostMapping("/definition/update")
    @SatPermission(apiDesc = "更新流程策划定义")
    public CommonResponse<Boolean> updateProcessPlanDefinition(@Valid @RequestBody ProcessPlanDefinitionUpdateDTO updateDTO) {
        log.info("收到更新流程策划定义请求，ID：{}", updateDTO.getId());

        try {
            Boolean result = processPlanDefinitionService.updateProcessPlanDefinition(updateDTO);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("更新流程策划定义失败", e);
            return CommonResponse.error("更新流程策划定义失败：" + e.getMessage());
        }
    }

    /**
     * 分页查询流程策划定义列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    @PostMapping("/definition/query")
    @SatPermission(apiDesc = "分页查询流程策划定义列表")
    public CommonResponse<IPage<ProcessPlanDefinitionVO>> queryProcessPlanDefinitions(@RequestBody ProcessPlanQueryDTO queryDTO) {
        log.info("收到查询流程策划定义列表请求，查询条件：{}", queryDTO);

        try {
            IPage<ProcessPlanDefinitionVO> page = processPlanDefinitionService.queryProcessPlanDefinitions(queryDTO);
            return CommonResponse.success(page);
        } catch (Exception e) {
            log.error("查询流程策划定义列表失败", e);
            return CommonResponse.error("查询流程策划定义列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程策划定义详情
     *
     * @param id 流程策划定义ID
     * @return 流程策划定义详情
     */
    @PostMapping("/definition/detail")
    @SatPermission(apiDesc = "获取流程策划定义详情")
    public CommonResponse<ProcessPlanDefinitionVO> getProcessPlanDefinitionDetail(@RequestParam Long id) {
        log.info("收到获取流程策划定义详情请求，ID：{}", id);

        try {
            ProcessPlanDefinitionVO detail = processPlanDefinitionService.getProcessPlanDefinitionDetail(id);
            return CommonResponse.success(detail);
        } catch (Exception e) {
            log.error("获取流程策划定义详情失败", e);
            return CommonResponse.error("获取流程策划定义详情失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程策划定义的所有版本列表
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 版本列表
     */
    @PostMapping("/definition/versions")
    @SatPermission(apiDesc = "获取流程策划定义的所有版本列表")
    public CommonResponse<List<ProcessPlanVersionVO>> getProcessPlanVersions(@RequestParam Long processPlanDefinitionId) {
        log.info("收到获取流程策划版本列表请求，流程策划定义ID：{}", processPlanDefinitionId);

        try {
            List<ProcessPlanVersionVO> versions = processPlanDefinitionService.getProcessPlanVersions(processPlanDefinitionId);
            return CommonResponse.success(versions);
        } catch (Exception e) {
            log.error("获取流程策划版本列表失败", e);
            return CommonResponse.error("获取流程策划版本列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程策划定义的最新已发布版本
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 最新已发布版本
     */
    @PostMapping("/definition/latest-published")
    @SatPermission(apiDesc = "获取流程策划定义的最新已发布版本")
    public CommonResponse<ProcessPlanVersionVO> getLatestPublishedVersion(@RequestParam Long processPlanDefinitionId) {
        log.info("收到获取最新已发布版本请求，流程策划定义ID：{}", processPlanDefinitionId);

        try {
            ProcessPlanVersionVO version = processPlanDefinitionService.getLatestPublishedVersion(processPlanDefinitionId);
            return CommonResponse.success(version);
        } catch (Exception e) {
            log.error("获取最新已发布版本失败", e);
            return CommonResponse.error("获取最新已发布版本失败：" + e.getMessage());
        }
    }

    // ==================== 流程策划版本管理 ====================

    /**
     * 创建流程策划版本
     *
     * @param createDTO 创建请求
     * @return 版本ID
     */
    @PostMapping("/create")
    @SatPermission(apiDesc = "创建流程策划版本")
    public CommonResponse<Long> createProcessPlanVersion(@Valid @RequestBody ProcessPlanVersionCreateDTO createDTO) {
        log.info("收到创建流程策划版本请求，流程策划定义ID：{}", createDTO.getProcessPlanDefinitionId());

        try {
            Long versionId = processPlanVersionService.createProcessPlanVersion(createDTO);
            return CommonResponse.success(versionId);
        } catch (Exception e) {
            log.error("创建流程策划版本失败", e);
            return CommonResponse.error("创建流程策划版本失败：" + e.getMessage());
        }
    }

    /**
     * 更新流程策划版本（仅限草稿版本）
     *
     * @param updateDTO 更新请求
     * @return 更新结果
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新流程策划版本")
    public CommonResponse<Boolean> updateProcessPlanVersion(@Valid @RequestBody ProcessPlanVersionUpdateDTO updateDTO) {
        log.info("收到更新流程策划版本请求，版本ID：{}", updateDTO.getVersionId());

        try {
            Boolean result = processPlanVersionService.updateProcessPlanVersion(updateDTO);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("更新流程策划版本失败", e);
            return CommonResponse.error("更新流程策划版本失败：" + e.getMessage());
        }
    }

    /**
     * 发起流程策划版本审批
     */
    @PostMapping("/startApproval")
    @SatPermission(apiDesc = "发起流程策划版本审批")
    public CommonResponse<?> startApproval(@Valid @RequestBody ProcessPlanVersionStartApprovalDTO dto) {
        log.info("收到发起流程策划版本审批请求，版本 {}", dto);
        return processPlanVersionService.startApproval(dto);
    }

    /**
     * 发布流程策划版本审批成功回调
     *
     * @param callbackBO 回调BO
     * @return 发布结果
     */
    @PostMapping("/publishApplyCallBackComplete")
    @SatPermission(apiDesc = "发布流程策划版本审批成功回调", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> publishApplyCallBackComplete(@RequestBody ProcessCallbackBO callbackBO) {
        log.info("流程处理回调(成功) {}", callbackBO);
        String callbackData = callbackBO.getCallbackData();
        ProcessCallbackDTO dto = JacksonUtil.parseObject(callbackData, ProcessCallbackDTO.class);
        if(Objects.isNull(dto)){
            log.error("OA流程回参不能为null");
            return CommonResponse.error("OA流程回参不能为null");
        }
        log.info("收到发布流程策划版本请求，版本 {}", dto);
        try {
            return processPlanVersionService.publishProcessPlanVersionCallback(dto, ProcessPlanVersionStatus.PUBLISHED);
        } catch (Exception e) {
            log.error("发布流程策划版本失败", e);
            return CommonResponse.error("发布流程策划版本失败：" + e.getMessage());
        }
    }

    /**
     * 发布流程策划版本审批拒绝回调
     *
     * @param callbackBO 回调BO
     * @return 发布结果
     */
    @PostMapping("/publishApplyCallBackReject")
    @SatPermission(apiDesc = "发布流程策划版本审批拒绝回调", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> publishApplyCallBackReject(@RequestBody ProcessCallbackBO callbackBO) {
        log.info("流程处理回调(拒绝) {}", callbackBO);
        String callbackData = callbackBO.getCallbackData();
        ProcessCallbackDTO dto = JacksonUtil.parseObject(callbackData, ProcessCallbackDTO.class);
        if(Objects.isNull(dto)){
            log.error("OA流程回参不能为null");
            return CommonResponse.error("OA流程回参不能为null");
        }
        log.info("收到发布流程策划版本请求，版本 {}", dto);
        try {
            return processPlanVersionService.publishProcessPlanVersionCallback(dto, ProcessPlanVersionStatus.APPROVAL_FAILED);
        } catch (Exception e) {
            log.error("拒绝发布流程策划版本失败", e);
            return CommonResponse.error("拒绝发布流程策划版本失败：" + e.getMessage());
        }
    }

    /**
     * 发布流程策划版本审批取消回调
     *
     * @param callbackBO 回调BO
     * @return 发布结果
     */
    @PostMapping("/publishApplyCallBackCancel")
    @SatPermission(apiDesc = "发布流程策划版本审批拒绝回调", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> publishApplyCallBackCancel(@RequestBody ProcessCallbackBO callbackBO) {
        log.info("流程处理回调(取消) {}", callbackBO);
        String callbackData = callbackBO.getCallbackData();
        ProcessCallbackDTO dto = JacksonUtil.parseObject(callbackData, ProcessCallbackDTO.class);
        if(Objects.isNull(dto)){
            log.error("OA流程回参不能为null");
            return CommonResponse.error("OA流程回参不能为null");
        }
        log.info("收到发布流程策划版本请求，版本 {}", dto);
        try {
            return processPlanVersionService.publishProcessPlanVersionCallback(dto, ProcessPlanVersionStatus.DRAFT);
        } catch (Exception e) {
            log.error("拒绝发布流程策划版本失败", e);
            return CommonResponse.error("拒绝发布流程策划版本失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程策划版本详情
     *
     * @param versionId 版本ID
     * @return 版本详情
     */
/*    @PostMapping("/detail")
    @SatPermission(apiDesc = "获取流程策划版本详情")
    public CommonResponse<ProcessPlanVersionVO> getProcessPlanVersionDetail(@RequestParam Long versionId) {
        log.info("收到获取流程策划版本详情请求，版本ID：{}", versionId);

        try {
            ProcessPlanVersionVO detail = processPlanVersionService.getProcessPlanVersionDetail(versionId);
            return CommonResponse.success(detail);
        } catch (Exception e) {
            log.error("获取流程策划版本详情失败", e);
            return CommonResponse.error("获取流程策划版本详情失败：" + e.getMessage());
        }
    }*/

    /**
     * 获取流程策划版本详情（包含节点和关联信息）
     *
     * @param versionId 版本ID
     * @return 版本详情（包含嵌套的节点和关联信息）
     */
    @PostMapping("/detail")
    @SatPermission(apiDesc = "获取流程策划版本详情（包含节点和关联信息）")
    public CommonResponse<ProcessPlanVersionDetailVO> getProcessPlanVersionDetailWithNodes(@RequestParam Long versionId) {
        log.info("收到获取流程策划版本详情（包含节点和关联信息）请求，版本ID：{}", versionId);

        try {
            ProcessPlanVersionDetailVO detail = processPlanVersionService.getProcessPlanVersionDetailWithNodes(versionId);
            return CommonResponse.success(detail);
        } catch (Exception e) {
            log.error("获取流程策划版本详情（包含节点和关联信息）失败", e);
            return CommonResponse.error("获取流程策划版本详情（包含节点和关联信息）失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程策划定义的最新版本
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 最新版本
     */
    @PostMapping("/latest")
    @SatPermission(apiDesc = "获取流程策划定义的最新版本")
    public CommonResponse<ProcessPlanVersionVO> getLatestVersion(@RequestParam Long processPlanDefinitionId) {
        log.info("收到获取最新版本请求，流程策划定义ID：{}", processPlanDefinitionId);

        try {
            ProcessPlanVersionVO version = processPlanVersionService.getLatestVersion(processPlanDefinitionId);
            return CommonResponse.success(version);
        } catch (Exception e) {
            log.error("获取最新版本失败", e);
            return CommonResponse.error("获取最新版本失败：" + e.getMessage());
        }
    }

    /**
     * 删除流程策划版本（仅限草稿版本）
     *
     * @param versionId 版本ID
     * @return 删除结果
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除流程策划版本")
    public CommonResponse<Boolean> deleteProcessPlanVersion(@RequestParam Long versionId) {
        log.info("收到删除流程策划版本请求，版本ID：{}", versionId);

        try {
            Boolean result = processPlanVersionService.deleteProcessPlanVersion(versionId);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("删除流程策划版本失败", e);
            return CommonResponse.error("删除流程策划版本失败：" + e.getMessage());
        }
    }
}