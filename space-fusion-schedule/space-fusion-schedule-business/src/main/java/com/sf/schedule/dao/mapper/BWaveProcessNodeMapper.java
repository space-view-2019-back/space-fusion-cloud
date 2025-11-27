package com.sf.schedule.dao.mapper;

import com.sf.schedule.model.entity.BWaveProcessNode;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 流程节点表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-10-17
 */
public interface BWaveProcessNodeMapper extends BaseMapper<BWaveProcessNode> {

    void batchUpdateNextNodeStatus(@Param("dataList")  List<BWaveProcessNode> updateProcessNodeList);
}
