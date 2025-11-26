package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.revenue.SchemeQueryDTO;
import com.sf.biz.model.entity.BRevenueScheme;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.biz.model.vo.revenue.SchemeQueryVO;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-10-20
 */
public interface BRevenueSchemeMapper extends BaseMapper<BRevenueScheme> {

    Page<SchemeQueryVO> listPage(SchemeQueryDTO queryDTO);
}
