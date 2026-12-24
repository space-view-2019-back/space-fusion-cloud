package com.sf.biz.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BReceiptNoticeMapper;
import com.sf.biz.model.dto.contract.ReceiptNoticePageQueryDTO;
import com.sf.biz.model.dto.contract.ReceiptNoticeSaveDTO;
import com.sf.biz.model.entity.BReceiptNotice;
import com.sf.biz.model.enums.NodeReceiptSourceEnum;
import com.sf.biz.model.vo.contract.ReceiptNoticeVO;
import com.sf.biz.service.IBReceiptNoticeService;
import com.sf.biz.service.IContractNodeReceiptService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 * 到款通知单 服务实现类
 * </p>
 * <p>
 * 收款侧统一收款单据后，到款通知单 = 节点收款单的「市场部直接登记」入口：
 * 与 {@code b_contract_node_receipt} 共用同一张表，登记即视为已确认，确认金额足额节点含税金额时节点随即置为完成状态（已结清）。
 * 业务校验与节点回写统一由 {@link IContractNodeReceiptService} 处理。
 * </p>
 *
 * @since 2026-11-13
 */
@Slf4j
@Service
public class BReceiptNoticeServiceImpl extends ServiceImpl<BReceiptNoticeMapper, BReceiptNotice> implements IBReceiptNoticeService {

    @Autowired
    private BReceiptNoticeMapper receiptNoticeMapper;

    @Autowired
    private IContractNodeReceiptService contractNodeReceiptService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> saveReceiptNotice(ReceiptNoticeSaveDTO saveDTO, Long currentUserId) {
        log.info("保存到款通知单，合同ID：{}，节点ID：{}，操作人：{}",
                saveDTO.getContractId(), saveDTO.getContractNodeId(), currentUserId);
        // 统一走节点收款单（市场部登记来源）：登记即已确认，并回写节点完成状态
        return contractNodeReceiptService.saveMarketReceipt(saveDTO, currentUserId);
    }

    @Override
    public ReceiptNoticeVO getReceiptNoticeDetail(Long id) {
        ReceiptNoticeVO detail = receiptNoticeMapper.getDetail(id);
        if (ObjectUtil.isNull(detail)) {
            throw new InvalidParamException("到款通知单不存在");
        }
        return detail;
    }

    @Override
    public Page<ReceiptNoticeVO> listPage(ReceiptNoticePageQueryDTO page) {
        return receiptNoticeMapper.listPage(page);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteReceiptNotice(Long id) {
        BReceiptNotice cache = getById(id);
        if (ObjectUtil.isNull(cache) || DeleteFlagEnum.REMOVE.equals(cache.getDelFlag())) {
            throw new InvalidParamException("到款通知单不存在或已删除");
        }
        boolean removed = lambdaUpdate()
                .eq(BReceiptNotice::getId, id)
                .eq(BReceiptNotice::getSourceType, NodeReceiptSourceEnum.MARKET)
                .eq(BReceiptNotice::getDelFlag, DeleteFlagEnum.NORMAL)
                .set(BReceiptNotice::getDelFlag, DeleteFlagEnum.REMOVE)
                .update();
        if (!removed) {
            throw new InvalidParamException("到款通知单不存在或已删除");
        }
        // 收款单删除后重算节点：累计已收款金额与节点状态同步回退
        contractNodeReceiptService.recalcNodeReceiptState(cache.getContractNodeId());
    }
}
