package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.AppropriationRequestPageQueryDTO;
import com.sf.biz.model.entity.BAppropriationRequest;
import com.sf.biz.model.vo.contract.AppropriationRequestVO;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 合同经费拨款请示 Mapper 接口
 * </p>
 *
 * @since 2026-11-13
 */
public interface BAppropriationRequestMapper extends BaseMapper<BAppropriationRequest> {

    /**
     * 分页查询合同经费拨款请示
     */
    Page<AppropriationRequestVO> listPage(AppropriationRequestPageQueryDTO page);

    /**
     * 查询合同经费拨款请示详情
     */
    AppropriationRequestVO getDetail(@Param("id") Long id);
}
