package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.RContractFavoriteMapper;
import com.sf.biz.model.dto.contract.ContractFavoritePageQueryDTO;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.RContractFavorite;
import com.sf.biz.model.vo.contract.ContractFavoriteVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IRContractFavoriteService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 合同收藏 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-11-24
 */
@Slf4j
@Service
public class RContractFavoriteServiceImpl extends ServiceImpl<RContractFavoriteMapper, RContractFavorite>
        implements IRContractFavoriteService {

    @Autowired
    private RContractFavoriteMapper contractFavoriteMapper;

    @Autowired
    private IBContractsService contractsService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean collect(Long contractId, Long currentUserId) {
        log.info("收藏合同，合同ID：{}，收藏人：{}", contractId, currentUserId);
        if (ObjectUtil.isNull(contractId)) {
            throw new InvalidParamException("合同ID不能为空");
        }
        // 1. 校验合同存在且未删除，已删除合同不允许收藏
        BContracts contract = contractsService.lambdaQuery()
                .eq(BContracts::getId, contractId)
                .eq(BContracts::getDelFlag, DeleteFlagEnum.NORMAL)
                .one();
        if (ObjectUtil.isNull(contract)) {
            throw new InvalidParamException("合同不存在或已删除，无法收藏");
        }

        // 2. 查询该用户对该合同的历史收藏记录（含已取消的，唯一索引为 user_id + contract_id 且 del_flag = 0）
        List<RContractFavorite> existList = lambdaQuery()
                .eq(RContractFavorite::getUserId, currentUserId)
                .eq(RContractFavorite::getContractId, contractId)
                .orderByDesc(RContractFavorite::getId)
                .list();

        // 3. 未收藏过：新增收藏记录
        if (CollectionUtil.isEmpty(existList)) {
            RContractFavorite favorite = new RContractFavorite()
                    .setUserId(currentUserId)
                    .setContractId(contractId);
            favorite.pushCreatedInfo(currentUserId);
            save(favorite);
            return true;
        }

        // 4. 已收藏：重复收藏幂等返回成功
        RContractFavorite exist = existList.get(0);
        if (DeleteFlagEnum.NORMAL.equals(exist.getDelFlag())) {
            log.info("合同已收藏，忽略本次收藏，合同ID：{}，收藏人：{}", contractId, currentUserId);
            return true;
        }

        // 5. 取消过收藏：恢复原记录，避免唯一索引冲突与数据冗余
        lambdaUpdate()
                .eq(RContractFavorite::getId, exist.getId())
                .set(RContractFavorite::getDelFlag, DeleteFlagEnum.NORMAL)
                .set(RContractFavorite::getUpdatedBy, currentUserId)
                .set(RContractFavorite::getUpdatedAt, LocalDateTime.now())
                .update();
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean cancel(Long contractId, Long currentUserId) {
        log.info("取消收藏合同，合同ID：{}，收藏人：{}", contractId, currentUserId);
        if (ObjectUtil.isNull(contractId)) {
            throw new InvalidParamException("合同ID不能为空");
        }
        // 取消收藏：逻辑删除，未收藏时不报错（幂等）
        boolean updated = lambdaUpdate()
                .eq(RContractFavorite::getUserId, currentUserId)
                .eq(RContractFavorite::getContractId, contractId)
                .eq(RContractFavorite::getDelFlag, DeleteFlagEnum.NORMAL)
                .set(RContractFavorite::getDelFlag, DeleteFlagEnum.REMOVE)
                .set(RContractFavorite::getUpdatedBy, currentUserId)
                .set(RContractFavorite::getUpdatedAt, LocalDateTime.now())
                .update();
        if (!updated) {
            log.info("该合同未收藏，无需取消，合同ID：{}，收藏人：{}", contractId, currentUserId);
        }
        return true;
    }

    @Override
    public Page<ContractFavoriteVO> listMyPage(ContractFavoritePageQueryDTO page, Long currentUserId) {
        // 收藏人固定为当前登录用户，避免前端越权查询他人收藏
        if (ObjectUtil.isNull(currentUserId)) {
            throw new InvalidParamException("当前用户不能为空");
        }
        page.setUserId(currentUserId);
        Page<ContractFavoriteVO> result = contractFavoriteMapper.listMyPage(page);
        log.info("查询合同收藏列表，收藏人：{}，总记录数：{}", currentUserId, result.getTotal());
        return result;
    }
}
