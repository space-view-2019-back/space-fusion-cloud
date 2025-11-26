package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.receivable.SchemeQueryDTO;
import com.sf.biz.model.entity.BReceivableScheme;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.biz.model.vo.receivable.SchemeQueryVO;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
public interface BReceivableSchemeMapper extends BaseMapper<BReceivableScheme> {

    Page<SchemeQueryVO> listPage(SchemeQueryDTO queryDTO);
}
