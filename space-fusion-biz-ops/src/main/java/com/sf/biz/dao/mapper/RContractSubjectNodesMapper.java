package com.sf.biz.dao.mapper;

import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.ContractNodeFundPageQueryDTO;
import com.sf.biz.model.dto.contract.ContractNodePageQueryDTO;
import com.sf.biz.model.vo.contract.ContractNodeFundPageVO;
import com.sf.biz.model.vo.contract.ContractNodePageVO;

/**
 * <p>
 * 合同节点信息表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-09-17
 */
public interface RContractSubjectNodesMapper extends BaseMapper<RContractsSubjectNodes> {

    /**
     * 分页查询合同节点列表（含合同/标的/项目信息与项目负责人）
     *
     * @param page 查询条件（含分页参数与数据范围）
     * @return 分页结果
     */
    Page<ContractNodePageVO> listPage(ContractNodePageQueryDTO page);

    /**
     * 分页查询已收款 / 已付款合同节点列表（节点维度聚合收付款实绩）
     * <p>
     * 收款口径：节点收款单中「已确认」的单据，按收款日期筛选年份；
     * 付款口径：合同经费拨款请示登记，按节点付款日期筛选年份。
     * </p>
     *
     * @param query 查询条件（含分页参数、数据范围、年份区间与合同类型）
     * @return 分页结果
     */
    Page<ContractNodeFundPageVO> listFundPage(ContractNodeFundPageQueryDTO query);
}
