package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.bo.ContractNodePaymentAmountBO;
import com.sf.biz.model.dto.contract.AppropriationRequestPageQueryDTO;
import com.sf.biz.model.dto.contract.ContractNodePaymentPageQueryDTO;
import com.sf.biz.model.entity.BAppropriationRequest;
import com.sf.biz.model.vo.contract.AppropriationRequestVO;
import com.sf.biz.model.vo.contract.ContractNodePaymentPageVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 合同经费拨款请示 Mapper 接口
 * </p>
 *
 * @since 2026-11-13
 */
public interface BAppropriationRequestMapper extends BaseMapper<BAppropriationRequest> {

    /**
     * 分页查询合同经费拨款请示
     */
    Page<AppropriationRequestVO> listPage(AppropriationRequestPageQueryDTO page);

    /**
     * 查询合同经费拨款请示详情
     */
    AppropriationRequestVO getDetail(@Param("id") Long id);

    /**
     * 分页查询节点付款明细
     * <p>
     * 一行 = 一张节点付款单（含待确认与已确认两类），带出所属项目 / 合同 / 标的 / 节点信息。
     * </p>
     *
     * @param query 查询条件（含分页参数与数据范围）
     * @return 分页结果
     */
    Page<ContractNodePaymentPageVO> listPaymentPage(ContractNodePaymentPageQueryDTO query);

    /**
     * 按节点批量聚合付款金额
     * <p>
     * 口径：统计未删除（del_flag = 0）的全部付款单，含待确认（PENDING_CONFIRM）与已确认（CONFIRMED），
     * 与节点付款额度校验口径一致——待确认单据同样占用节点可付款额度。
     * </p>
     *
     * @param nodeIds 合同节点ID集合
     * @return 节点维度付款金额聚合结果（无付款单的节点不会出现在结果中）
     */
    List<ContractNodePaymentAmountBO> sumAmountByNodeIds(@Param("nodeIds") List<Long> nodeIds);
}
