package com.wfms.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wfms.dto.node.QueryNodePageDTO;
import com.wfms.entity.BProcessNode;
import com.wfms.vo.process.ProcessNodeNameVo;
import com.wfms.vo.work.UserUnWriteWorkRecordVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
public interface BProcessNodeMapper extends BaseMapper<BProcessNode> {

    void updateNodeTime(@Param("processId") Long processId, @Param("betweenSeconds") String betweenSeconds);

    List<ProcessNodeNameVo> getProcessNodeInfo(@Param("queryIds") Set<Long> queryIds);

    Set<Long> assignUserNodes(@Param("userId") Long userId, @Param("queryDate") LocalDate queryDate);

    List<UserUnWriteWorkRecordVO> unWriteWorkRecordUser(@Param("workDate") LocalDate workDate);


    void updateNodeTimeList(@Param("dataList") List<BProcessNode> updateList);

    void updateNodeJoinInfo(@Param("dataList") List<BProcessNode> updateList);

    void updateByRemoveBranch(@Param("dataList") List<BProcessNode> nodeList);

    void updateMoveNodeInfo(@Param("dataList") List<BProcessNode> updateNodeList);

    Page<BProcessNode> listPage(QueryNodePageDTO pageDTO);
}
