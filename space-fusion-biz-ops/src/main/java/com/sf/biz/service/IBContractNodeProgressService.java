package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.contract.ContractNodeOverdueProgressDTO;
import com.sf.biz.model.entity.BContractNodeProgress;
import com.sf.biz.model.vo.contract.ContractNodeProgressVO;
import com.sf.core.model.bo.user.LoginUserInfo;

import java.util.List;

/**
 * <p>
 * 合同节点逾期进展填报 服务类
 * </p>
 * <p>填报前置条件：合同节点已逾期（计划时间早于当天且节点未完成），且当前登录人为该项目负责人；每次填报追加一条记录，历史不覆盖。</p>
 *
 * @author Wh
 * @since 2026-12-18
 */
public interface IBContractNodeProgressService extends IService<BContractNodeProgress> {

    /**
     * 填报合同节点逾期进展
     *
     * @param reportDTO   填报内容（逾期原因、当期进展、目标完成计划）
     * @param currentUser 当前登录用户
     * @return 填报记录ID
     */
    Long reportOverdueProgress(ContractNodeOverdueProgressDTO reportDTO, LoginUserInfo currentUser);

    /**
     * 查询合同节点的逾期进展填报历史
     *
     * @param nodeId 合同节点ID
     * @return 填报记录列表，按填报时间倒序
     */
    List<ContractNodeProgressVO> listByNodeId(Long nodeId);

}
