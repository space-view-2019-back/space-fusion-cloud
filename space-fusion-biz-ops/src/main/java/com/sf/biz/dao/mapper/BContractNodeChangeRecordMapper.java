package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.ContractNodeChangeRecordPageQueryDTO;
import com.sf.biz.model.entity.BContractNodeChangeRecord;
import com.sf.biz.model.vo.contract.ContractNodeChangeRecordVO;

/**
 * <p>
 * 合同节点变更记录 Mapper 接口
 * </p>
 *
 * @since 2026-11-13
 */
public interface BContractNodeChangeRecordMapper extends BaseMapper<BContractNodeChangeRecord> {

    /**
     * 分页查询合同节点变更记录
     */
    Page<ContractNodeChangeRecordVO> listPage(ContractNodeChangeRecordPageQueryDTO page);
}
