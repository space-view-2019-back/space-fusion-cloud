package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.bo.ContractNodeReceiptAmountBO;
import com.sf.biz.model.dto.contract.ContractNodeReceiptPageQueryDTO;
import com.sf.biz.model.entity.BContractNodeReceipt;
import com.sf.biz.model.vo.contract.ContractNodeReceiptPageVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 节点收款单 Mapper 接口
 * </p>
 *
 * @since 2026-12-19
 */
public interface BContractNodeReceiptMapper extends BaseMapper<BContractNodeReceipt> {

    /**
     * 按节点批量聚合收款金额
     * <p>
     * 口径：统计未删除（del_flag = 0）的全部收款单，含待确认（PENDING_CONFIRM）与已确认（CONFIRMED），
     * 与节点收款额度校验口径一致——待确认单据同样占用节点可收款额度。
     * </p>
     *
     * @param nodeIds 合同节点ID集合
     * @return 节点维度收款金额聚合结果（无收款单的节点不会出现在结果中）
     */
    List<ContractNodeReceiptAmountBO> sumAmountByNodeIds(@Param("nodeIds") List<Long> nodeIds);

    /**
     * 分页查询节点收款明细
     * <p>
     * 一行 = 一张收款单（含待确认与已确认两类），带出所属项目 / 合同 / 标的 / 节点信息。
     * </p>
     *
     * @param query 查询条件（含分页参数与数据范围）
     * @return 分页结果
     */
    Page<ContractNodeReceiptPageVO> listReceiptPage(ContractNodeReceiptPageQueryDTO query);
}
