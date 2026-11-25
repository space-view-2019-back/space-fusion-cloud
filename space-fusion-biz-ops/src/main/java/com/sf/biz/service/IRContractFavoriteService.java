package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.contract.ContractFavoritePageQueryDTO;
import com.sf.biz.model.entity.RContractFavorite;
import com.sf.biz.model.vo.contract.ContractFavoriteVO;

/**
 * <p>
 * 合同收藏 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-11-24
 */
public interface IRContractFavoriteService extends IService<RContractFavorite> {

    /**
     * 收藏合同（重复收藏幂等；取消过的收藏会被恢复）
     *
     * @param contractId    合同ID
     * @param currentUserId 当前用户ID
     * @return 是否收藏成功
     */
    Boolean collect(Long contractId, Long currentUserId);

    /**
     * 取消收藏（逻辑删除收藏记录，未收藏时也返回成功）
     *
     * @param contractId    合同ID
     * @param currentUserId 当前用户ID
     * @return 是否取消成功
     */
    Boolean cancel(Long contractId, Long currentUserId);

    /**
     * 分页查询当前用户的合同收藏列表（合同已删除的记录不返回）
     *
     * @param page          分页及查询条件
     * @param currentUserId 当前用户ID
     * @return 合同收藏分页列表
     */
    Page<ContractFavoriteVO> listMyPage(ContractFavoritePageQueryDTO page, Long currentUserId);
}
