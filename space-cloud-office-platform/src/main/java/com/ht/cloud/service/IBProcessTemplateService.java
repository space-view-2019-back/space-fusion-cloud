package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.Valid;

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
}
