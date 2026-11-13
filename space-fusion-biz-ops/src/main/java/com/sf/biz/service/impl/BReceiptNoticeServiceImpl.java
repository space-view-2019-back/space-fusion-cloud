package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BReceiptNoticeMapper;
import com.sf.biz.model.dto.contract.ReceiptNoticePageQueryDTO;
import com.sf.biz.model.dto.contract.ReceiptNoticeSaveDTO;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BReceiptNotice;
import com.sf.biz.model.entity.RContractsSubject;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.vo.contract.ReceiptNoticeVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IBReceiptNoticeService;
import com.sf.biz.service.IRContractsSubjectNodesService;
import com.sf.biz.service.IRContractsSubjectService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 到款通知单 服务实现类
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
    private IBContractsService contractsService;

    @Autowired
    private IRContractsSubjectNodesService contractsSubjectNodesService;

    @Autowired
    private IRContractsSubjectService contractsSubjectService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> saveReceiptNotice(ReceiptNoticeSaveDTO saveDTO, Long currentUserId) {
        log.info("保存到款通知单，合同ID：{}，节点ID：{}，操作人：{}",
                saveDTO.getContractId(), saveDTO.getContractNodeId(), currentUserId);

        // 1. 合同校验：到款通知单仅允许登记「项目收款合同」
        BContracts contract = contractsService.getById(saveDTO.getContractId());
        if (ObjectUtil.isNull(contract) || DeleteFlagEnum.REMOVE.equals(contract.getDelFlag())) {
            throw new InvalidParamException("合同不存在");
        }
        if (!ContractNatureEnum.RECEIVABLE.equals(contract.getContractNature())) {
            throw new InvalidParamException("到款通知单仅支持【项目收款合同】，当前项目合同类型为："
                    + contract.getContractNature());
        }

        // 2. 合同节点校验：节点必须存在且属于该合同
        RContractsSubjectNodes node = contractsSubjectNodesService.getById(saveDTO.getContractNodeId());
        if (ObjectUtil.isNull(node) || DeleteFlagEnum.REMOVE.equals(node.getDelFlag())) {
            throw new InvalidParamException("合同节点不存在");
        }
        if (!Objects.equals(node.getContractId(), contract.getId())) {
            throw new InvalidParamException("合同节点与所选合同不匹配");
        }

        // 3. 到款金额校验：累计到款不得超过节点金额
        BigDecimal accumulated = sumReceiptAmount(node.getId(), saveDTO.getId());
        BigDecimal nodeAmount = ObjectUtil.defaultIfNull(node.getTaxNodeAmount(), BigDecimal.ZERO);
        BigDecimal receiptAmount = ObjectUtil.defaultIfNull(saveDTO.getReceiptAmount(), BigDecimal.ZERO);
        if (nodeAmount.compareTo(BigDecimal.ZERO) > 0
                && accumulated.add(receiptAmount).compareTo(nodeAmount) > 0) {
            throw new InvalidParamException("本次到款金额超出节点未到款金额，当前节点剩余可到款金额为："
                    + nodeAmount.subtract(accumulated).stripTrailingZeros().toPlainString() + " 万元");
        }

        // 4. 关联冗余字段：所属项目、合同标的
        RContractsSubject subject = ObjectUtil.isNull(node.getContractSubjectId())
                ? null : contractsSubjectService.getById(node.getContractSubjectId());

        BReceiptNotice receiptNotice = BeanUtil.copyProperties(saveDTO, BReceiptNotice.class);
        receiptNotice.setProjectId(ObjectUtil.isNull(subject) ? null : subject.getProjectId());
        receiptNotice.setContractSubjectId(node.getContractSubjectId());

        if (saveDTO.isAdd()) {
            receiptNotice.setId(IdUtil.getSnowflakeNextId());
            receiptNotice.pushCreatedInfo(currentUserId);
        } else {
            BReceiptNotice cache = getById(saveDTO.getId());
            if (ObjectUtil.isNull(cache) || DeleteFlagEnum.REMOVE.equals(cache.getDelFlag())) {
                throw new InvalidParamException("到款通知单不存在");
            }
            receiptNotice.pushUpdatedInfo(currentUserId);
        }

        saveOrUpdate(receiptNotice);
        return CommonResponse.success(receiptNotice.getId());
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
        boolean removed = lambdaUpdate()
                .eq(BReceiptNotice::getId, id)
                .eq(BReceiptNotice::getDelFlag, DeleteFlagEnum.NORMAL)
                .set(BReceiptNotice::getDelFlag, DeleteFlagEnum.REMOVE)
                .update();
        if (!removed) {
            throw new InvalidParamException("到款通知单不存在或已删除");
        }
    }

    /**
     * 统计节点已登记到款金额（排除当前单据）
     *
     * @param contractNodeId 合同节点ID
     * @param excludeId      需排除的单据ID（修改场景）
     * @return 累计到款金额
     */
    private BigDecimal sumReceiptAmount(Long contractNodeId, Long excludeId) {
        List<BReceiptNotice> noticeList = lambdaQuery()
                .eq(BReceiptNotice::getContractNodeId, contractNodeId)
                .eq(BReceiptNotice::getDelFlag, DeleteFlagEnum.NORMAL)
                .ne(ObjectUtil.isNotNull(excludeId), BReceiptNotice::getId, excludeId)
                .list();
        return noticeList.stream()
                .map(item -> ObjectUtil.defaultIfNull(item.getReceiptAmount(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
