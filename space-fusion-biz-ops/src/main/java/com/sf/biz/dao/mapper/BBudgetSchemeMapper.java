package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.budget.SchemeQueryDTO;
import com.sf.biz.model.entity.BBudgetScheme;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.biz.model.vo.budget.SchemeQueryVO;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-11-20
 */
public interface BBudgetSchemeMapper extends BaseMapper<BBudgetScheme> {

    Page<SchemeQueryVO> listPage(SchemeQueryDTO queryDTO);
}
