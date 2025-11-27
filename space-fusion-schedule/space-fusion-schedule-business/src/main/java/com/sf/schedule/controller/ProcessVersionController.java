package com.sf.schedule.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.schedule.model.dto.ProcessDefinitionCreateDTO;
import com.sf.schedule.model.dto.ProcessVersionCreateDTO;
import com.sf.schedule.model.dto.ProcessVersionQueryDTO;
import com.sf.schedule.model.dto.ProcessVersionUpdateDTO;
import com.sf.schedule.model.dto.QueryProcessDefinitionDetailByBusDTO;
import com.sf.schedule.model.entity.BProcessDefinition;
import com.sf.schedule.model.vo.ProcessDefinitionVO;
import com.sf.schedule.model.vo.ProcessVersionVO;
import com.sf.schedule.service.IBProcessDefinitionService;
import com.sf.schedule.service.IBProcessVersionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 流程版本管理控制器
 * 提供流程定义和版本管理的REST API接口
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@RestController
@RequestMapping("/process/version")
@RequiredArgsConstructor
@SatPermission(apiDesc = "流程版本管理控制器", satellite = false)
public class ProcessVersionController {

    private final IBProcessDefinitionService processDefinitionService;
    private final IBProcessVersionService processVersionService;

    // ==================== 流程定义管理 ====================

    /**
     * 创建流程定义
     *
     * @param createDTO 创建请求
     * @return 流程定义ID
     */
    @PostMapping("/definition/create")
    @SatPermission(apiDesc = "创建流程定义", satellite = false)
    public CommonResponse<Long> createProcessDefinition(@Valid @RequestBody ProcessDefinitionCreateDTO createDTO) {
        log.info("收到创建流程定义请求，业务ID：{}，业务类型：{}", createDTO.getBusId(), createDTO.getBusType());
        
        try {
            Long processDefinitionId = processDefinitionService.createProcessDefinition(createDTO);
            return CommonResponse.success(processDefinitionId);
        } catch (Exception e) {
            log.error("创建流程定义失败", e);
            return CommonResponse.error("创建流程定义失败：" + e.getMessage());
        }
    }

    /**
     * 分页查询流程定义列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    @PostMapping("/definition/query")
    @SatPermission(apiDesc = "分页查询流程定义列表", satellite = false)
    public CommonResponse<IPage<ProcessDefinitionVO>> queryProcessDefinitions(@RequestBody ProcessVersionQueryDTO queryDTO) {
        log.info("收到查询流程定义列表请求，查询条件：{}", queryDTO);
        
        try {
            IPage<ProcessDefinitionVO> page = processDefinitionService.queryProcessDefinitions(queryDTO);
            return CommonResponse.success(page);
        } catch (Exception e) {
            log.error("查询流程定义列表失败", e);
            return CommonResponse.error("查询流程定义列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程定义详情根据业务
     *
     * @return 流程定义详情
     */
    @PostMapping("/definition/detailByBus")
    @SatPermission(apiDesc = "获取流程定义详情根据业务", satellite = false)
    public CommonResponse<BProcessDefinition> getProcessDefinitionDetailByBus(@Validated @RequestBody QueryProcessDefinitionDetailByBusDTO dto) {

        try {
            BProcessDefinition detail = processDefinitionService.getProcessDefinitionDetailByBus(dto);
            return CommonResponse.success(detail);
        } catch (Exception e) {
            log.error("获取流程定义详情失败", e);
            return CommonResponse.error("获取流程定义详情失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程定义详情
     *
     * @param id 流程定义ID
     * @return 流程定义详情
     */
    @PostMapping("/definition/detail")
    @SatPermission(apiDesc = "获取流程定义详情", satellite = false)
    public CommonResponse<ProcessDefinitionVO> getProcessDefinitionDetail(@RequestParam Long id) {
        log.info("收到获取流程定义详情请求，ID：{}", id);
        
        try {
            ProcessDefinitionVO detail = processDefinitionService.getProcessDefinitionDetail(id);
            return CommonResponse.success(detail);
        } catch (Exception e) {
            log.error("获取流程定义详情失败", e);
            return CommonResponse.error("获取流程定义详情失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程定义的所有版本列表
     *
     * @param processDefinitionId 流程定义ID
     * @return 版本列表
     */
    @PostMapping("/definition/versions")
    @SatPermission(apiDesc = "获取流程定义的所有版本列表", satellite = false)
    public CommonResponse<List<ProcessVersionVO>> getProcessVersions(@RequestParam Long processDefinitionId) {
        log.info("收到获取流程版本列表请求，流程定义ID：{}", processDefinitionId);
        
        try {
            List<ProcessVersionVO> versions = processDefinitionService.getProcessVersions(processDefinitionId);
            return CommonResponse.success(versions);
        } catch (Exception e) {
            log.error("获取流程版本列表失败", e);
            return CommonResponse.error("获取流程版本列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程定义的最新已发布版本
     *
     * @param processDefinitionId 流程定义ID
     * @return 最新已发布版本
     */
    @PostMapping("/definition/latest-published")
    @SatPermission(apiDesc = "获取流程定义的最新已发布版本", satellite = false)
    public CommonResponse<ProcessVersionVO> getLatestPublishedVersion(@RequestParam Long processDefinitionId) {
        log.info("收到获取最新已发布版本请求，流程定义ID：{}", processDefinitionId);
        
        try {
            ProcessVersionVO version = processDefinitionService.getLatestPublishedVersion(processDefinitionId);
            return CommonResponse.success(version);
        } catch (Exception e) {
            log.error("获取最新已发布版本失败", e);
            return CommonResponse.error("获取最新已发布版本失败：" + e.getMessage());
        }
    }

    // ==================== 流程版本管理 ====================

    /**
     * 创建流程版本
     *
     * @param createDTO 创建请求
     * @return 版本ID
     */
    @PostMapping("/create")
    @SatPermission(apiDesc = "创建流程版本", satellite = false)
    public CommonResponse<Long> createProcessVersion(@Valid @RequestBody ProcessVersionCreateDTO createDTO) {
        log.info("收到创建流程版本请求，流程定义ID：{}，是否发布：{}", createDTO.getProcessDefinitionId(), createDTO.getPublished());
        
        try {
            Long versionId = processVersionService.createProcessVersion(createDTO);
            return CommonResponse.success(versionId);
        } catch (Exception e) {
            log.error("创建流程版本失败", e);
            return CommonResponse.error("创建流程版本失败：" + e.getMessage());
        }
    }

    /**
     * 更新流程版本（仅限草稿版本）
     *
     * @param updateDTO 更新请求
     * @return 更新结果
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新流程版本", satellite = false)
    public CommonResponse<Boolean> updateProcessVersion(@Valid @RequestBody ProcessVersionUpdateDTO updateDTO) {
        log.info("收到更新流程版本请求，版本ID：{}", updateDTO.getVersionId());
        
        try {
            Boolean result = processVersionService.updateProcessVersion(updateDTO);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("更新流程版本失败", e);
            return CommonResponse.error("更新流程版本失败：" + e.getMessage());
        }
    }

    /**
     * 发布流程版本
     *
     * @param versionId 版本ID
     * @return 发布结果
     */
    @PostMapping("/publish")
    @SatPermission(apiDesc = "发布流程版本", satellite = false)
    public CommonResponse<Boolean> publishProcessVersion(@RequestParam Long versionId) {
        log.info("收到发布流程版本请求，版本ID：{}", versionId);
        
        try {
            Boolean result = processVersionService.publishProcessVersion(versionId);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("发布流程版本失败", e);
            return CommonResponse.error("发布流程版本失败：" + e.getMessage());
        }
    }

    /**
     * 分页查询流程版本列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    @PostMapping("/query")
    @SatPermission(apiDesc = "分页查询流程版本列表", satellite = false)
    public CommonResponse<IPage<ProcessVersionVO>> queryProcessVersions(@RequestBody ProcessVersionQueryDTO queryDTO) {
        log.info("收到查询流程版本列表请求，查询条件：{}", queryDTO);
        
        try {
            IPage<ProcessVersionVO> page = processVersionService.queryProcessVersions(queryDTO);
            return CommonResponse.success(page);
        } catch (Exception e) {
            log.error("查询流程版本列表失败", e);
            return CommonResponse.error("查询流程版本列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程版本详情
     *
     * @param versionId 版本ID
     * @return 版本详情
     */
    @PostMapping("/detail")
    @SatPermission(apiDesc = "获取流程版本详情", satellite = false)
    public CommonResponse<ProcessVersionVO> getProcessVersionDetail(@RequestParam Long versionId) {
        log.info("收到获取流程版本详情请求，版本ID：{}", versionId);
        
        try {
            ProcessVersionVO detail = processVersionService.getProcessVersionDetail(versionId);
            return CommonResponse.success(detail);
        } catch (Exception e) {
            log.error("获取流程版本详情失败", e);
            return CommonResponse.error("获取流程版本详情失败：" + e.getMessage());
        }
    }

    /**
     * 获取流程定义的最新版本
     *
     * @param processDefinitionId 流程定义ID
     * @return 最新版本
     */
    @PostMapping("/latest")
    @SatPermission(apiDesc = "获取流程定义的最新版本", satellite = false)
    public CommonResponse<ProcessVersionVO> getLatestVersion(@RequestParam Long processDefinitionId) {
        log.info("收到获取最新版本请求，流程定义ID：{}", processDefinitionId);
        
        try {
            ProcessVersionVO version = processVersionService.getLatestVersion(processDefinitionId);
            return CommonResponse.success(version);
        } catch (Exception e) {
            log.error("获取最新版本失败", e);
            return CommonResponse.error("获取最新版本失败：" + e.getMessage());
        }
    }

    /**
     * 根据业务ID和业务类型获取最新已发布版本
     *
     * @param busId 业务ID
     * @param busType 业务类型
     * @return 最新已发布版本
     */
    @PostMapping("/latest-published-by-business")
    @SatPermission(apiDesc = "根据业务ID和业务类型获取最新已发布版本", satellite = false)
    public CommonResponse<ProcessVersionVO> getLatestPublishedVersionByBusiness(@RequestParam Long busId, @RequestParam Integer busType) {
        log.info("收到根据业务获取最新已发布版本请求，业务ID：{}，业务类型：{}", busId, busType);
        
        try {
            ProcessVersionVO version = processVersionService.getLatestPublishedVersionByBusiness(busId, busType);
            return CommonResponse.success(version);
        } catch (Exception e) {
            log.error("根据业务获取最新已发布版本失败", e);
            return CommonResponse.error("根据业务获取最新已发布版本失败：" + e.getMessage());
        }
    }

    /**
     * 删除流程版本（仅限草稿版本）
     *
     * @param versionId 版本ID
     * @return 删除结果
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除流程版本", satellite = false)
    public CommonResponse<Boolean> deleteProcessVersion(@RequestParam Long versionId) {
        log.info("收到删除流程版本请求，版本ID：{}", versionId);
        
        try {
            Boolean result = processVersionService.deleteProcessVersion(versionId);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("删除流程版本失败", e);
            return CommonResponse.error("删除流程版本失败：" + e.getMessage());
        }
    }
}
