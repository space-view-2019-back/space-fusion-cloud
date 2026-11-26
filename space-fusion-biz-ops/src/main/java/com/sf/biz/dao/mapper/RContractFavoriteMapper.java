package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.ContractFavoritePageQueryDTO;
import com.sf.biz.model.entity.RContractFavorite;
import com.sf.biz.model.vo.contract.ContractFavoriteVO;

/**
 * <p>
 * 合同收藏 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-11-24
 */
public interface RContractFavoriteMapper extends BaseMapper<RContractFavorite> {

    /**
     * 分页查询当前用户的合同收藏列表（合同已删除的记录不返回）
     *
     * @param page 分页及查询条件（userId 由服务端填充）
     * @return 合同收藏分页列表
     */
    Page<ContractFavoriteVO> listMyPage(ContractFavoritePageQueryDTO page);
}
