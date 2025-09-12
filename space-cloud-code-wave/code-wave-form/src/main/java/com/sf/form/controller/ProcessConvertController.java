package com.sf.form.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.model.dto.ProcessBasicInfoDTO;
import com.sf.form.model.dto.ProcessConvertRequestDTO;
import com.sf.form.model.dto.ProcessDataDTO;
import com.sf.form.model.dto.ProcessQueryDTO;
import com.sf.form.model.dto.ProcessSaveDTO;
import com.sf.form.model.dto.ProcessUpdateDTO;
import com.sf.form.model.entity.BProcessConfig;
import com.sf.form.model.vo.ProcessConvertResponseVO;
import com.sf.form.service.IBProcessConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 流程转换控制器
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@RestController
@RequestMapping("/process")
@RequiredArgsConstructor
@SatPermission(apiDesc = "流程转换控制器", satellite = false)
public class ProcessConvertController {

    private final IBProcessConfigService processConfigService;

    /**
     * 转换钉钉流程JSON为BPMN XML
     *
     * @param request 转换请求
     * @return 转换结果
     */
    @PostMapping("/convert")
    @SatPermission(apiDesc = "转换钉钉流程JSON为BPMN XML", satellite = false)
    public CommonResponse<ProcessConvertResponseVO> convertProcess(@RequestBody ProcessConvertRequestDTO request) {
        log.info("收到流程转换请求，业务ID: {}", request.getBusId());
        request.setCreateBy(SpaceFusionStpUtil.getLoginId());
        ProcessConvertResponseVO response = processConfigService.convertDingTalkToBpmn(request);
        
        if (Boolean.TRUE.equals(response.getSuccess())) {
            return CommonResponse.success(response);
        } else {
            return CommonResponse.error(response.getMessage());
        }
    }

    /**
     * 获取转换后的BPMN XML（纯文本格式）
     *
     * @param request 转换请求
     * @return BPMN XML字符串
     */
    @PostMapping(value = "/convert/xml", produces = MediaType.APPLICATION_XML_VALUE)
    @SatPermission(apiDesc = "获取转换后的BPMN XML（纯文本格式）", satellite = false)
    public String convertToXml(@RequestBody ProcessConvertRequestDTO request) {
        log.info("收到BPMN XML转换请求，业务ID: {}", request.getBusId());
        
        ProcessConvertResponseVO response = processConfigService.convertDingTalkToBpmn(request);
        
        if (Boolean.TRUE.equals(response.getSuccess())) {
            return response.getBpmnXml();
        } else {
            throw new RuntimeException("转换失败：" + response.getMessage());
        }
    }

    /**
     * 分页查询转换记录
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    @PostMapping("/conversions")
    @SatPermission(apiDesc = "分页查询转换记录", satellite = false)
    public CommonResponse<IPage<BProcessConfig>> queryConversions(ProcessQueryDTO queryDTO) {
        log.info("查询转换记录，查询条件: {}", queryDTO);
        
        IPage<BProcessConfig> page = processConfigService.queryConversions(queryDTO);
        return CommonResponse.success(page);
    }

    /**
     * 根据ID查询转换记录详情
     *
     * @param id 记录ID
     * @return 转换记录详情
     */
    @PostMapping("/detail")
    @SatPermission(apiDesc = "根据ID查询转换记录详情", satellite = false)
    public CommonResponse<BProcessConfig> getConversionById(@RequestParam Long id) {
        log.info("查询转换记录详情，ID: {}", id);
        
        BProcessConfig processConfig = processConfigService.getConversionById(id);
        return CommonResponse.success(processConfig);
    }

    /**
     * 根据ID获取BPMN XML内容
     *
     * @param id 记录ID
     * @return BPMN XML字符串
     */
    @PostMapping(value = "/detail/xml", produces = MediaType.APPLICATION_XML_VALUE)
    @SatPermission(apiDesc = "根据ID获取BPMN XML内容", satellite = false)
    public String getBpmnXmlById(@RequestParam Long id) {
        log.info("获取BPMN XML，记录ID: {}", id);
        
        BProcessConfig processConfig = processConfigService.getConversionById(id);
        return processConfig.getConvertedXml();
    }

    /**
     * 保存流程配置（完整保存，兼容旧版本）
     *
     * @param saveDTO 保存请求
     * @return 流程配置ID
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "保存流程配置", satellite = false)
    public CommonResponse<Long> saveProcess(@RequestBody ProcessSaveDTO saveDTO) {
        log.info("收到流程保存请求，业务ID：{}，流程名称：{}", saveDTO.getBusId(), saveDTO.getProcessName());
        
        try {
            Long configId = processConfigService.saveProcess(saveDTO);
            return CommonResponse.success(configId);
            
        } catch (Exception e) {
            log.error("保存流程配置失败", e);
            return CommonResponse.error("保存流程配置失败: " + e.getMessage());
        }
    }

    /**
     * 第一步：保存流程基本信息（流程名称、业务ID、业务类型）
     *
     * @param basicInfoDTO 基本信息保存请求
     * @return 流程配置ID
     */
    @PostMapping("/save/basic")
    @SatPermission(apiDesc = "保存流程基本信息", satellite = false)
    public CommonResponse<Long> saveProcessBasicInfo(@RequestBody ProcessBasicInfoDTO basicInfoDTO) {
        log.info("收到流程基本信息保存请求，业务ID：{}，流程名称：{}", basicInfoDTO.getBusId(), basicInfoDTO.getProcessName());
        
        try {
            Long configId = processConfigService.saveProcessBasicInfo(basicInfoDTO);
            return CommonResponse.success(configId);
            
        } catch (Exception e) {
            log.error("保存流程基本信息失败", e);
            return CommonResponse.error("保存流程基本信息失败: " + e.getMessage());
        }
    }

    /**
     * 第二步：保存流程数据（流程定义JSON）
     *
     * @param dataDTO 流程数据保存请求
     * @return 保存结果
     */
    @PostMapping("/save/data")
    @SatPermission(apiDesc = "保存流程数据", satellite = false)
    public CommonResponse<Boolean> saveProcessData(@RequestBody ProcessDataDTO dataDTO) {
        log.info("收到流程数据保存请求，配置ID：{}", dataDTO.getConfigId());
        
        try {
            Boolean result = processConfigService.saveProcessData(dataDTO);
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("保存流程数据失败", e);
            return CommonResponse.error("保存流程数据失败: " + e.getMessage());
        }
    }

    /**
     * 更新流程配置
     *
     * @param updateDTO 更新请求
     * @return 更新结果
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新流程配置", satellite = false)
    public CommonResponse<Boolean> updateProcess(@RequestBody ProcessUpdateDTO updateDTO) {
        log.info("收到流程更新请求，配置ID：{}", updateDTO.getId());
        
        try {
            Boolean result = processConfigService.updateProcess(updateDTO);
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("更新流程配置失败", e);
            return CommonResponse.error("更新流程配置失败: " + e.getMessage());
        }
    }

    /**
     * 发布流程（必须存在流程数据才能发布）
     *
     * @param id 流程配置ID
     * @return 发布结果
     */
    @PostMapping("/publish")
    @SatPermission(apiDesc = "发布流程配置", satellite = false)
    public CommonResponse<Boolean> publishProcess(@RequestParam Long id) {
        log.info("收到流程发布请求，配置ID：{}", id);
        
        try {
            // 检查流程配置是否存在
            BProcessConfig processConfig = processConfigService.getById(id);
            if (processConfig == null) {
                return CommonResponse.error("流程配置不存在，ID：" + id);
            }
            
            // 检查是否有流程数据
            if (processConfig.getProcessJson() == null || processConfig.getProcessJson().trim().isEmpty()) {
                return CommonResponse.error("流程配置缺少流程数据，无法发布。请先保存流程定义数据。");
            }
            
            Boolean result = processConfigService.publishProcess(id);
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("发布流程配置失败", e);
            return CommonResponse.error("发布流程配置失败: " + e.getMessage());
        }
    }

    /**
     * 删除流程配置（检查是否有相关流程实例）
     *
     * @param id 流程配置ID
     * @return 删除结果
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除流程配置", satellite = false)
    public CommonResponse<Boolean> deleteProcess(@RequestParam Long id) {
        log.info("收到流程删除请求，配置ID：{}", id);
        
        try {
/*            // 检查流程配置是否存在
            BProcessConfig processConfig = processConfigService.getById(id);
            if (processConfig == null) {
                return CommonResponse.error("流程配置不存在，ID：" + id);
            }
            
            // 检查是否有相关流程实例（不仅仅是判断是否发布）
            boolean hasRelatedProcesses = processConfigService.hasRelatedProcesses(id);
            if (hasRelatedProcesses) {
                return CommonResponse.error("该流程配置存在相关的流程实例，无法删除。请先处理相关流程实例。");
            }*/
            
            Boolean result = processConfigService.deleteProcess(id);
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("删除流程配置失败", e);
            return CommonResponse.error("删除流程配置失败: " + e.getMessage());
        }
    }

    /**
     * 取消发布流程
     *
     * @param id 流程配置ID
     * @return 取消发布结果
     */
    @PostMapping("/unpublish")
    @SatPermission(apiDesc = "取消发布流程配置", satellite = false)
    public CommonResponse<Boolean> unpublishProcess(@RequestParam Long id) {
        log.info("收到流程取消发布请求，配置ID：{}", id);
        
        try {
            Boolean result = processConfigService.unpublishProcess(id);
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("取消发布流程配置失败", e);
            return CommonResponse.error("取消发布流程配置失败: " + e.getMessage());
        }
    }

    /**
     * 根据业务ID获取流程配置
     *
     * @param busId 业务ID
     * @return 流程配置
     */
    @PostMapping("/by-business")
    @SatPermission(apiDesc = "根据业务ID获取流程配置", satellite = false)
    public CommonResponse<BProcessConfig> getProcessByBusId(@RequestParam Long busId) {
        log.info("收到根据业务ID查询流程配置请求，业务ID：{}", busId);
        
        try {
            BProcessConfig processConfig = processConfigService.getByBusId(busId);
            return CommonResponse.success(processConfig);
            
        } catch (Exception e) {
            log.error("查询流程配置失败", e);
            return CommonResponse.error("查询流程配置失败: " + e.getMessage());
        }
    }
} 