package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BAppropriationRequestMapper;
import com.sf.biz.model.dto.contract.AppropriationRequestPageQueryDTO;
import com.sf.biz.model.dto.contract.AppropriationRequestSaveDTO;
import com.sf.biz.model.entity.BAppropriationRequest;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.RContractsSubject;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.vo.contract.AppropriationRequestVO;
import com.sf.biz.service.IAppropriationRequestService;
import com.sf.biz.service.IBContractsService;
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
 * 合同经费拨款请示 服务实现类
 * </p>
 *
 * @since 2026-11-13
 */
@Slf4j
@Service
public class BAppropriationRequestServiceImpl extends ServiceImpl<BAppropriationRequestMapper, BAppropriationRequest> implements IAppropriationRequestService {

    @Autowired
    private BAppropriationRequestMapper appropriationRequestMapper;

    @Autowired
    private IBContractsService contractsService;

    @Autowired
    private IRContractsSubjectNodesService contractsSubjectNodesService;

    @Autowired
    private IRContractsSubjectService contractsSubjectService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> saveAppropriationRequest(AppropriationRequestSaveDTO saveDTO, Long currentUserId) {
        log.info("保存合同经费拨款请示，合同ID：{}，节点ID：{}，操作人：{}",
                saveDTO.getContractId(), saveDTO.getContractNodeId(), currentUserId);

        // 1. 合同校验：拨款请示仅允许登记「项目付款合同」
        BContracts contract = contractsService.getById(saveDTO.getContractId());
        if (ObjectUtil.isNull(contract) || DeleteFlagEnum.REMOVE.equals(contract.getDelFlag())) {
            throw new InvalidParamException("合同不存在");
        }
        if (!ContractNatureEnum.EXPENDITURE.equals(contract.getContractNature())) {
            throw new InvalidParamException("合同经费拨款请示仅支持【项目付款合同】，当前项目合同类型为："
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

        // 3. 拨款金额校验：累计拨款不得超过节点金额
        BigDecimal accumulated = sumAppropriationAmount(node.getId(), saveDTO.getId());
        BigDecimal nodeAmount = ObjectUtil.defaultIfNull(node.getTaxNodeAmount(), BigDecimal.ZERO);
        BigDecimal appropriationAmount = ObjectUtil.defaultIfNull(saveDTO.getAppropriationAmount(), BigDecimal.ZERO);
        if (nodeAmount.compareTo(BigDecimal.ZERO) > 0
                && accumulated.add(appropriationAmount).compareTo(nodeAmount) > 0) {
            throw new InvalidParamException("本次拨款金额超出节点未拨款金额，当前节点剩余可拨款金额为："
                    + nodeAmount.subtract(accumulated).stripTrailingZeros().toPlainString() + " 万元");
        }

        // 4. 关联冗余字段：所属项目、合同标的
        RContractsSubject subject = ObjectUtil.isNull(node.getContractSubjectId())
                ? null : contractsSubjectService.getById(node.getContractSubjectId());

        BAppropriationRequest appropriationRequest = BeanUtil.copyProperties(saveDTO, BAppropriationRequest.class);
        appropriationRequest.setProjectId(ObjectUtil.isNull(subject) ? null : subject.getProjectId());
        appropriationRequest.setContractSubjectId(node.getContractSubjectId());

        if (saveDTO.isAdd()) {
            appropriationRequest.setId(IdUtil.getSnowflakeNextId());
            appropriationRequest.pushCreatedInfo(currentUserId);
        } else {
            BAppropriationRequest cache = getById(saveDTO.getId());
            if (ObjectUtil.isNull(cache) || DeleteFlagEnum.REMOVE.equals(cache.getDelFlag())) {
                throw new InvalidParamException("合同经费拨款请示不存在");
            }
            appropriationRequest.pushUpdatedInfo(currentUserId);
        }

        saveOrUpdate(appropriationRequest);
        return CommonResponse.success(appropriationRequest.getId());
    }

    @Override
    public AppropriationRequestVO getAppropriationRequestDetail(Long id) {
        AppropriationRequestVO detail = appropriationRequestMapper.getDetail(id);
        if (ObjectUtil.isNull(detail)) {
            throw new InvalidParamException("合同经费拨款请示不存在");
        }
        return detail;
    }

    @Override
    public Page<AppropriationRequestVO> listPage(AppropriationRequestPageQueryDTO page) {
        return appropriationRequestMapper.listPage(page);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAppropriationRequest(Long id) {
        boolean removed = lambdaUpdate()
                .eq(BAppropriationRequest::getId, id)
                .eq(BAppropriationRequest::getDelFlag, DeleteFlagEnum.NORMAL)
                .set(BAppropriationRequest::getDelFlag, DeleteFlagEnum.REMOVE)
                .update();
        if (!removed) {
            throw new InvalidParamException("合同经费拨款请示不存在或已删除");
        }
    }

    /**
     * 统计节点已登记拨款金额（排除当前单据）
     *
     * @param contractNodeId 合同节点ID
     * @param excludeId      需排除的单据ID（修改场景）
     * @return 累计拨款金额
     */
    private BigDecimal sumAppropriationAmount(Long contractNodeId, Long excludeId) {
        List<BAppropriationRequest> requestList = lambdaQuery()
                .eq(BAppropriationRequest::getContractNodeId, contractNodeId)
                .eq(BAppropriationRequest::getDelFlag, DeleteFlagEnum.NORMAL)
                .ne(ObjectUtil.isNotNull(excludeId), BAppropriationRequest::getId, excludeId)
                .list();
        return requestList.stream()
                .map(item -> ObjectUtil.defaultIfNull(item.getAppropriationAmount(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
