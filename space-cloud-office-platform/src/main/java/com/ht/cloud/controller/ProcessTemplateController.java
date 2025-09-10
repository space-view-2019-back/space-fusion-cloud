package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.ht.cloud.service.IBProcessTemplateService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 流程模板控制器
 * 用于管理审批流程模板配置，包括模板的查询、创建、更新等操作
 *
 * @author Claude
 * @since 2024-03-xx
 */
@Slf4j
@RestController
@RequestMapping("/processTemplate")
@SatPermission(apiDesc = "流程模板", satellite = false)
public class ProcessTemplateController {

    /**
     * 流程模板服务接口
     */
    @Autowired
    private IBProcessTemplateService processTemplateService;

    /**
     * 获取流程节点审批模板配置
     * 根据传入的查询条件，获取对应的流程节点模板配置信息
     *
     * @param templateDTO 模板查询参数，包含模板ID等查询条件
     * @return 返回流程节点配置列表
     * success: 返回List<ProcessNodeVo>类型的节点配置信息
     * error: 返回错误信息
     */
    @SatPermission(apiDesc = "获取流程节点审批模板", satellite = false)
    @PostMapping("/getTemplateConfig")
    public CommonResponse<List<ProcessNodeVo>> getTemplateConfig(@RequestBody @Valid QueryProcessTemplateDTO templateDTO) {
        if(ObjectUtil.isNull(templateDTO.getSystemId())){
            return CommonResponse.error("系统ID必传");
        }
        templateDTO.setLoginId(SpaceFusionStpUtil.getLoginId());
        return CommonResponse.success(processTemplateService.getTemplateConfig(templateDTO));
    }

    /**
     * 获取流程节点审批模板配置(系统)
     * 根据传入的查询条件，获取对应的流程节点模板配置信息
     *
     * @param templateDTO 模板查询参数，包含模板ID等查询条件
     * @return 返回流程节点配置列表
     * success: 返回List<ProcessNodeVo>类型的节点配置信息
     * error: 返回错误信息
     */
    @SatPermission(apiDesc = "获取流程节点审批模板(系统)", satellite = false,type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/getSysTemplateConfig")
    public CommonResponse<List<ProcessNodeVo>> getSysTemplateConfig(@RequestBody @Valid QueryProcessTemplateDTO templateDTO) {
        return CommonResponse.success(processTemplateService.getTemplateConfig(templateDTO));
    }
}