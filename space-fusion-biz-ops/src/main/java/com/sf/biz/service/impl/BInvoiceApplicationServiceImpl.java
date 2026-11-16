package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BInvoiceApplicationMapper;
import com.sf.biz.model.dto.invoice.InvoiceApplicationPageQueryDTO;
import com.sf.biz.model.dto.invoice.InvoiceApplicationSaveDTO;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BInvoiceApplication;
import com.sf.biz.model.entity.RContractsSubject;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.vo.invoice.InvoiceApplicationVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IInvoiceApplicationService;
import com.sf.biz.service.IRContractsSubjectNodesService;
import com.sf.biz.service.IRContractsSubjectService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * <p>
 * 发票开具申请单 服务实现类
 * </p>
 *
 * @since 2026-11-16
 */
@Slf4j
@Service
public class BInvoiceApplicationServiceImpl extends ServiceImpl<BInvoiceApplicationMapper, BInvoiceApplication> implements IInvoiceApplicationService {

    @Autowired
    private BInvoiceApplicationMapper invoiceApplicationMapper;

    @Autowired
    private IBContractsService contractsService;

    @Autowired
    private IRContractsSubjectNodesService contractsSubjectNodesService;

    @Autowired
    private IRContractsSubjectService contractsSubjectService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> saveInvoiceApplication(InvoiceApplicationSaveDTO saveDTO, Long currentUserId) {
        log.info("保存发票开具申请单，合同ID：{}，收款节点ID：{}，操作人：{}",
                saveDTO.getContractId(), saveDTO.getContractNodeId(), currentUserId);

        // 1. 合同校验：发票开具申请仅允许登记「项目收款合同」
        BContracts contract = contractsService.getById(saveDTO.getContractId());
        if (ObjectUtil.isNull(contract) || DeleteFlagEnum.REMOVE.equals(contract.getDelFlag())) {
            throw new InvalidParamException("合同不存在");
        }
        if (!ContractNatureEnum.RECEIVABLE.equals(contract.getContractNature())) {
            throw new InvalidParamException("发票开具申请仅支持【项目收款合同】，当前项目合同类型为："
                    + contract.getContractNature());
        }

        // 2. 收款节点校验：节点必须存在且属于该合同
        RContractsSubjectNodes node = contractsSubjectNodesService.getById(saveDTO.getContractNodeId());
        if (ObjectUtil.isNull(node) || DeleteFlagEnum.REMOVE.equals(node.getDelFlag())) {
            throw new InvalidParamException("收款节点不存在");
        }
        if (!Objects.equals(node.getContractId(), contract.getId())) {
            throw new InvalidParamException("收款节点与所选合同不匹配");
        }

        // 3. 关联冗余字段：所属项目、合同标的
        RContractsSubject subject = ObjectUtil.isNull(node.getContractSubjectId())
                ? null : contractsSubjectService.getById(node.getContractSubjectId());

        BInvoiceApplication invoiceApplication = BeanUtil.copyProperties(saveDTO, BInvoiceApplication.class);
        invoiceApplication.setProjectId(ObjectUtil.isNull(subject) ? null : subject.getProjectId());
        invoiceApplication.setContractSubjectId(node.getContractSubjectId());

        if (saveDTO.isAdd()) {
            invoiceApplication.setId(IdUtil.getSnowflakeNextId());
            invoiceApplication.pushCreatedInfo(currentUserId);
        } else {
            BInvoiceApplication cache = getById(saveDTO.getId());
            if (ObjectUtil.isNull(cache) || DeleteFlagEnum.REMOVE.equals(cache.getDelFlag())) {
                throw new InvalidParamException("发票开具申请单不存在");
            }
            invoiceApplication.pushUpdatedInfo(currentUserId);
        }

        saveOrUpdate(invoiceApplication);
        return CommonResponse.success(invoiceApplication.getId());
    }

    @Override
    public InvoiceApplicationVO getInvoiceApplicationDetail(Long id) {
        InvoiceApplicationVO detail = invoiceApplicationMapper.getDetail(id);
        if (ObjectUtil.isNull(detail)) {
            throw new InvalidParamException("发票开具申请单不存在");
        }
        return detail;
    }

    @Override
    public Page<InvoiceApplicationVO> listPage(InvoiceApplicationPageQueryDTO page) {
        return invoiceApplicationMapper.listPage(page);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteInvoiceApplication(Long id) {
        boolean removed = lambdaUpdate()
                .eq(BInvoiceApplication::getId, id)
                .eq(BInvoiceApplication::getDelFlag, DeleteFlagEnum.NORMAL)
                .set(BInvoiceApplication::getDelFlag, DeleteFlagEnum.REMOVE)
                .update();
        if (!removed) {
            throw new InvalidParamException("发票开具申请单不存在或已删除");
        }
    }
}
