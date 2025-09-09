package com.sf.process.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.process.model.dto.ProcessConvertRequestDTO;
import com.sf.process.model.dto.ProcessQueryDTO;
import com.sf.process.model.entity.BProcessConfig;
import com.sf.process.model.vo.ProcessConvertResponseVO;
import com.sf.process.service.IBProcessConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

/**
 * 流程转换控制器
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@RestController
@RequestMapping("/api/process")
@RequiredArgsConstructor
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
    @GetMapping("/conversions")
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
    @GetMapping("/conversions/{id}")
    @SatPermission(apiDesc = "根据ID查询转换记录详情", satellite = false)
    public CommonResponse<BProcessConfig> getConversionById(@PathVariable Long id) {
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
    @GetMapping(value = "/conversions/{id}/xml", produces = MediaType.APPLICATION_XML_VALUE)
    @SatPermission(apiDesc = "根据ID获取BPMN XML内容", satellite = false)
    public String getBpmnXmlById(@PathVariable Long id) {
        log.info("获取BPMN XML，记录ID: {}", id);
        
        BProcessConfig processConfig = processConfigService.getConversionById(id);
        return processConfig.getConvertedXml();
    }
} 