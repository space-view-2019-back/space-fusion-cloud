package com.sf.biz.dao.mapper;

import com.sf.biz.model.dto.dict.QueryCustomDictDTO;
import com.sf.biz.model.entity.DCustomDict;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.vo.dict.CustomDictVO;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
public interface DCustomDictMapper extends BaseMapper<DCustomDict> {

    /**
     * 自定义字典分页列表
     *
     * @param dto 查询条件
     * @return 分页字典列表
     */
    Page<CustomDictVO> listPage(QueryCustomDictDTO dto);

}
