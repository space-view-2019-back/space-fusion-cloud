package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BAppropriationRequestMapper;
import com.sf.biz.model.dto.contract.AppropriationRequestPageQueryDTO;
import com.sf.biz.model.dto.contract.AppropriationRequestSaveDTO;
import com.sf.biz.model.entity.BAppropriationRequest;
import com.sf.biz.model.enums.NodePaymentConfirmStatusEnum;
import com.sf.biz.model.enums.NodePaymentSourceEnum;
import com.sf.biz.model.vo.contract.AppropriationRequestVO;
import com.sf.biz.service.IAppropriationRequestService;
import com.sf.biz.service.IContractNodePaymentService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 * 合同经费拨款请示 服务实现类
 * </p>
 * <p>
 * 本服务为「付款侧统一付款单据」的登记入口薄封装，实际落库与节点回写统一委托
 * {@link IContractNodePaymentService#saveRegisteredPayment}（登记即已确认），
 * 保证付款实绩只有单一出处，避免与节点字段重复计账。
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
    private IContractNodePaymentService contractNodePaymentService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> saveAppropriationRequest(AppropriationRequestSaveDTO saveDTO, Long currentUserId) {
        log.info("保存合同经费拨款请示，合同ID：{}，节点ID：{}，操作人：{}",
                saveDTO.getContractId(), saveDTO.getContractNodeId(), currentUserId);
        // 登记即已确认：统一走节点付款单服务，落库并回写节点
        return contractNodePaymentService.saveRegisteredPayment(saveDTO, currentUserId);
    }

    @Override
    public AppropriationRequestVO getAppropriationRequestDetail(Long id) {
        AppropriationRequestVO detail = appropriationRequestMapper.getDetail(id);
        if (ObjectUtil.isNull(detail)) {
            throw new InvalidParamException("合同经费拨款请示不存在");
        }
        fillEnumDesc(detail);
        return detail;
    }

    @Override
    public Page<AppropriationRequestVO> listPage(AppropriationRequestPageQueryDTO page) {
        Page<AppropriationRequestVO> result = appropriationRequestMapper.listPage(page);
        if (ObjectUtil.isNull(result) || CollectionUtil.isEmpty(result.getRecords())) {
            return result;
        }
        result.getRecords().forEach(this::fillEnumDesc);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAppropriationRequest(Long id) {
        BAppropriationRequest cache = getById(id);
        boolean removed = lambdaUpdate()
                .eq(BAppropriationRequest::getId, id)
                .eq(BAppropriationRequest::getDelFlag, DeleteFlagEnum.NORMAL)
                .set(BAppropriationRequest::getDelFlag, DeleteFlagEnum.REMOVE)
                .update();
        if (!removed) {
            throw new InvalidParamException("合同经费拨款请示不存在或已删除");
        }
        // 删除后重算节点付款结果与节点状态
        if (ObjectUtil.isNotNull(cache)) {
            contractNodePaymentService.recalcNodePaymentState(cache.getContractNodeId());
        }
    }

    /**
     * 回填来源与确认状态的中文描述
     *
     * @param vo 拨款请示VO
     */
    private void fillEnumDesc(AppropriationRequestVO vo) {
        if (ObjectUtil.isNull(vo)) {
            return;
        }
        NodePaymentSourceEnum source = NodePaymentSourceEnum.fromValue(vo.getSourceType());
        vo.setSourceTypeDesc(ObjectUtil.isNull(source) ? null : source.getDesc());
        NodePaymentConfirmStatusEnum status = NodePaymentConfirmStatusEnum.fromValue(vo.getConfirmStatus());
        vo.setConfirmStatusDesc(ObjectUtil.isNull(status) ? null : status.getDesc());
    }
}
