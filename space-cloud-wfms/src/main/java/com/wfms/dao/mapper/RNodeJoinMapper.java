package com.wfms.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wfms.entity.BProcessNode;
import com.wfms.entity.RNodeJoin;
import com.wfms.vo.process.NodeJoinVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2024-07-02
 */
public interface RNodeJoinMapper extends BaseMapper<RNodeJoin> {

    List<NodeJoinVo> getNodeJoinInfo(@Param("processId") Long processId);


    /**
     * 当前节点关联流程的数+被关联数
     *
     * @param nodeId
     * @return
     */
    int joinNodeCount(@Param("nodeId") Long nodeId, @Param("joinNodeId") Long joinNodeId);

    int canMoveNode(Long nodeId);

    List<BProcessNode> queryNodeJoinInfo(@Param("nodeId") Long nodeId);

    List<NodeJoinVo> getCalcNodeJoinList(@Param("processId") Long processId);

    List<Long> getSubProcessId(@Param("processIdList") List<Long> processIdList);
}
