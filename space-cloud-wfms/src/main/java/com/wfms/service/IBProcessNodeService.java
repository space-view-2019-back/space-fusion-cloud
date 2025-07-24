package com.wfms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.wfms.dto.node.QueryNodePageDTO;
import com.wfms.entity.BProcessNode;
import com.wfms.entity.SUser;
import com.wfms.enums.HolidayType;
import com.wfms.vo.process.ProcessNodeNameVo;
import com.wfms.vo.work.UserUnWriteWorkRecordVO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
public interface IBProcessNodeService extends IService<BProcessNode> {
    /**
     * 未填写工时的用户
     *
     * @return
     */
    List<UserUnWriteWorkRecordVO> unWriteWorkRecordUser(LocalDate workDate);

    /**
     * 获取已经分配且是未完成节点
     *
     * @param userId
     * @param queryDate
     * @return
     */
    Set<Long> assignUserNodes(Long userId, LocalDate queryDate);

    /**
     * 获取流程节点的信息（包含流程信息）
     *
     * @param queryIds
     * @return
     */
    Map<Long, List<ProcessNodeNameVo>> getProcessNodeInfoGroup(Set<Long> queryIds);

    Map<Long, String> getProcessNodeInfoMap(Set<Long> queryIds);

    void generateCallBack(BProcessNode processNode, List<SfProcessNodeVo> nodeVos);

    void updateNodeTimeList(List<BProcessNode> updateList);

    void updateNodeJoinInfo(List<BProcessNode> updateList);

    void updateByRemoveBranch(List<BProcessNode> nodeList);

    void updateMoveNodeInfo(List<BProcessNode> updateNodeList);

    List<BProcessNode> getShowWbsNode(List<Long> subProcessList);

    Page<BProcessNode> listPage(QueryNodePageDTO pageDTO);
}
