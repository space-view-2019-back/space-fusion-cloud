package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.ProcessNodeVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
public interface BProcessTemplateMapper extends BaseMapper<BProcessTemplate> {

    List<ProcessNodeVo> getTemplateConfig(QueryProcessTemplateDTO templateDTO);

    List<ProcessNodeVo> getTemplateConfigById(@Param("templateId") Long templateId,@Param("groupKey") Integer groupKey);
}
