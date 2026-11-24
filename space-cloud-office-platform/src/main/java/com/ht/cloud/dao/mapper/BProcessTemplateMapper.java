package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.ht.cloud.model.dto.template.QueryProcessTemplatePageDTO;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.ht.cloud.model.vo.ProcessTemplatePageVo;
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

    /**
     * 流程模板分页列表
     *
     * @param dto 查询条件（分页参数 + 系统/模板名称检索）
     * @return 分页模板列表
     */
    Page<ProcessTemplatePageVo> listPage(QueryProcessTemplatePageDTO dto);
}
