package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.ContractPageQueryDTO;
import com.sf.biz.model.entity.BContracts;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.biz.model.vo.contract.ContractVO;

/**
 * <p>
 * 合同信息主表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-09-17
 */
public interface BContractsMapper extends BaseMapper<BContracts> {

    Page<ContractVO> listPage(ContractPageQueryDTO page);
}
