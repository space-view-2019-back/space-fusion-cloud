package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDetailDTO;
import com.ht.cloud.model.dto.template.QueryProcessTemplatePageDTO;
import com.ht.cloud.model.dto.template.SaveProcessTemplateDTO;
import com.ht.cloud.model.dto.template.SaveProcessTemplateDetailDTO;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.ht.cloud.model.vo.ProcessTemplatePageVo;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IRProcessNodeService;
import com.ht.cloud.service.IRProcessNodeTemplateService;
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
@SatPermission(apiDesc = "流程模板")
public class ProcessTemplateController {

    /**
     * 流程模板服务接口
     */
    @Autowired
    private IBProcessTemplateService processTemplateService;

    /**
     * 流程模板服务接口
     */
    @Autowired
    private IRProcessNodeTemplateService processNodeTemplateService;

    /**
     * 获取流程节点审批模板配置
     * 根据传入的查询条件，获取对应的流程节点模板配置信息
     *
     * @param templateDTO 模板查询参数，包含模板ID等查询条件
     * @return 返回流程节点配置列表
     * success: 返回List<ProcessNodeVo>类型的节点配置信息
     * error: 返回错误信息
     */
    @SatPermission(apiDesc = "获取流程节点审批模板")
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
    @SatPermission(apiDesc = "获取流程节点审批模板(系统)",type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/getSysTemplateConfig")
    public CommonResponse<List<ProcessNodeVo>> getSysTemplateConfig(@RequestBody @Valid QueryProcessTemplateDTO templateDTO) {
        return CommonResponse.success(processTemplateService.getTemplateConfig(templateDTO));
    }


    /**
     * 流程模板分页列表
     * 支持按系统（系统ID / 系统名称）与模板名称检索
     *
     * @param queryDto 查询条件，包含分页参数、系统与模板名称
     * @return 分页返回模板列表（系统名称、模板名称、卡片数据、描述等）
     */
    @SatPermission(apiDesc = "模板列表")
    @PostMapping("/list")
    public CommonResponse<Page<ProcessTemplatePageVo>> list(@RequestBody @Valid QueryProcessTemplatePageDTO queryDto) {
        return CommonResponse.success(processTemplateService.listPage(queryDto));
    }


    /**
     * 流程模板详情
     * 根据模板ID返回模板的节点配置，节点按 sequence 升序
     *
     * @param queryDto 查询条件，包含模板ID
     * @return 返回模板节点配置列表
     */
    @SatPermission(apiDesc = "模板详情")
    @PostMapping("/templateDetail")
    public CommonResponse<List<ProcessNodeVo>> templateDetail(@RequestBody @Valid QueryProcessTemplateDetailDTO queryDto) {
        return CommonResponse.success(processTemplateService.templateDetail(queryDto));
    }

    /**
     * 新增流程模板
     * 可同时保存初始节点配置
     *
     * @param saveDto 模板参数，包含系统、模板名称、类型、卡片数据、描述及节点配置
     * @return 返回新增模板ID
     */
    @SatPermission(apiDesc = "新增流程模板")
    @PostMapping("/save")
    public CommonResponse<Long> save(@RequestBody @Valid SaveProcessTemplateDTO saveDto) {
        return CommonResponse.success(processTemplateService.saveTemplate(saveDto));
    }

    /**
     * 保存流程模板详情
     * 模板基本信息按提交内容更新，节点配置按全量覆盖方式保存
     *
     * @param saveDto 模板详情参数，包含模板ID、基本信息及节点配置
     * @return 返回是否保存成功
     */
    @SatPermission(apiDesc = "保存模板详情")
    @PostMapping("/saveDetail")
    public CommonResponse<Boolean> saveDetail(@RequestBody @Valid SaveProcessTemplateDetailDTO saveDto) {
        return CommonResponse.success(processTemplateService.saveTemplateDetail(saveDto));
    }

}