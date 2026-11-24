package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDetailDTO;
import com.ht.cloud.model.dto.template.QueryProcessTemplatePageDTO;
import com.ht.cloud.model.dto.template.SaveProcessTemplateDTO;
import com.ht.cloud.model.dto.template.SaveProcessTemplateDetailDTO;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.ht.cloud.model.vo.ProcessTemplatePageVo;
import com.sf.core.model.vo.process.SfProcessNodeVo;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
public interface IBProcessTemplateService extends IService<BProcessTemplate> {

    List<ProcessNodeVo> getTemplateConfig(QueryProcessTemplateDTO templateDTO);

    List<ProcessNodeVo> emptyTemplateConfig(Long templateId,Long loginId, Map<String, List<Long>> userMaps);

    List<ProcessNodeVo> validTemplateConfig(Long templateId, List<SfProcessNodeVo> processNodeVos, Long loginId);

    List<ProcessNodeVo> validTemplateConfig(Long templateId, List<SfProcessNodeVo> processNodeVos, Long loginId, Map<String,List<Long>> userMaps);

    /**
     * 流程模板分页列表
     *
     * @param dto 查询条件（分页参数 + 系统/模板名称检索）
     * @return 分页模板列表
     */
    Page<ProcessTemplatePageVo> listPage(QueryProcessTemplatePageDTO dto);

    /**
     * 流程模板详情
     * 返回模板基本信息与节点配置，节点按 sequence 升序
     *
     * @param dto 查询条件（模板ID）
     * @return 模板详情
     */
    List<ProcessNodeVo> templateDetail(QueryProcessTemplateDetailDTO dto);

    /**
     * 新增流程模板
     *
     * @param dto 模板参数（含初始节点配置）
     * @return 新增模板ID
     */
    Long saveTemplate(SaveProcessTemplateDTO dto);

    /**
     * 保存流程模板详情
     * 模板基本信息按提交内容更新，节点配置按全量覆盖方式保存
     *
     * @param dto 模板详情参数（含节点配置）
     * @return 是否保存成功
     */
    Boolean saveTemplateDetail(SaveProcessTemplateDetailDTO dto);
}
