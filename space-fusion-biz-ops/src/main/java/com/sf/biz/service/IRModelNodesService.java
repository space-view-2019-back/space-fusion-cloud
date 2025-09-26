package com.sf.biz.service;

import com.sf.biz.model.entity.RModelNodes;
import com.sf.biz.model.dto.ModelNodeAmountSummaryDTO;
import com.sf.biz.model.dto.ModelNodePageQueryDTO;
import com.sf.biz.model.vo.ModelNodePageVO;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 型号节点关联表，用于记录各型号下节点的金额 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-18
 */
public interface IRModelNodesService extends IService<RModelNodes> {

    /**
     * 批量保存或更新型号节点信息
     *
     * @param modelId 型号ID
     * @param nodeInfoList 节点信息列表
     * @param loginUserId 当前登录用户ID
     */
    void saveOrUpdateModelNodes(Long modelId, List<ModelNodeAmountSummaryDTO.ModelNodeInfo> nodeInfoList, Long loginUserId);

    /**
     * 根据型号ID获取节点信息列表
     *
     * @param modelId 型号ID
     * @return 节点信息列表
     */
    List<RModelNodes> getByModelId(Long modelId);

    /**
     * 分页查询型号节点金额信息
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    Page<ModelNodePageVO> pageQuery(ModelNodePageQueryDTO queryDTO);

    /**
     * 编辑单个型号节点
     *
     * @param nodeId 关联表ID
     * @param nodeType 节点性质
     * @param nodeAmount 新的节点金额
     * @param loginUserId 当前登录用户ID
     * @return 更新后的节点信息
     */
    RModelNodes editModelNode(Long nodeId, String nodeType, BigDecimal nodeAmount, Long loginUserId);

    /**
     * 删除单个型号节点
     *
     * @param nodeId 关联表ID
     * @param loginUserId 当前登录用户ID
     * @return 被删除节点的型号ID（用于重新计算总金额）
     */
    Long deleteModelNode(Long nodeId, Long loginUserId);
}
