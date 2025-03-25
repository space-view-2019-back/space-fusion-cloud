package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.entity.RProcessNode;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.core.model.bo.sys.QuerySystemDTO;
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
public interface RProcessNodeMapper extends BaseMapper<RProcessNode> {

    void batchUpdateNextNodeStatus(@Param("dataList") List<RProcessNode> dataList);

    Integer submitCount(QuerySystemDTO systemDTO);

    Integer handleWaitCount(QuerySystemDTO systemDTO);

    Integer handleCompleteCount(QuerySystemDTO systemDTO);

    Integer handleCcCount(QuerySystemDTO systemDTO);
}
