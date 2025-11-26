package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.project.ProjectPageQueryDTO;
import com.sf.biz.model.entity.BProjects;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.biz.model.vo.ProjectPageVO;

/**
 * <p>
 * 项目信息主表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
public interface BProjectsMapper extends BaseMapper<BProjects> {

    Page<ProjectPageVO> listPage(ProjectPageQueryDTO queryDTO);
}
