package com.sf.biz.dao.mapper;

import com.sf.biz.model.entity.RModelNodes;
import com.sf.biz.model.dto.ModelNodePageQueryDTO;
import com.sf.biz.model.vo.ModelNodePageVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 型号节点关联表，用于记录各型号下节点的金额 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-09-18
 */
public interface RModelNodesMapper extends BaseMapper<RModelNodes> {

    /**
     * 分页查询型号节点金额信息
     *
     * @param page 分页参数
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    Page<ModelNodePageVO> pageQuery(@Param("page") Page<ModelNodePageVO> page, @Param("query") ModelNodePageQueryDTO queryDTO);

}
