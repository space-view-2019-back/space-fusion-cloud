package com.sf.biz.service.impl;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceResponseBody;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.constant.SfBizDictGlobalConstant;
import com.sf.biz.model.dto.ding.DingProcessDTO;
import com.sf.biz.model.entity.BDingProcessInstances;
import com.sf.biz.dao.mapper.BDingProcessInstancesMapper;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IBDingProcessInstancesService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.service.IDCustomDictService;
import com.sf.biz.service.IRContractsSubjectNodesService;
import com.sf.biz.util.CalcUtil;
import com.sf.biz.util.DingDingUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 钉钉审批流程实例 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
@Slf4j
@Service
public class BDingProcessInstancesServiceImpl extends ServiceImpl<BDingProcessInstancesMapper, BDingProcessInstances> implements IBDingProcessInstancesService {


    @Autowired
    private IRContractsSubjectNodesService contractNodesService;

    @Autowired
    private IBContractsService contractsService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private BDingProcessInstancesMapper dingProcessInstancesMapper;

    /**
     * 更新实例的其他字段（状态未变化时）
     *
     * @param instance      实例
     * @param processDetail 流程详情
     */
    private void updateInstanceFields(BDingProcessInstances instance, com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResult processDetail) {
        boolean needUpdate = false;

        // 检查各个字段是否有变化
        if (!StrUtil.equals(instance.getResult(), processDetail.getResult())) {
            instance.setResult(processDetail.getResult());
            needUpdate = true;
        }

        LocalDateTime newFinishTime = convertToLocalDateTime(processDetail.getFinishTime());
        if (!java.util.Objects.equals(instance.getFinishTime(), newFinishTime)) {
            instance.setFinishTime(newFinishTime);
            needUpdate = true;
        }

        String newOperationRecords = JacksonUtil.toJsonString(processDetail.getOperationRecords());
        if (!StrUtil.equals(instance.getOperationRecords(), newOperationRecords)) {
            instance.setOperationRecords(newOperationRecords);
            needUpdate = true;
        }

        String newTasks = JacksonUtil.toJsonString(processDetail.getTasks());
        if (!StrUtil.equals(instance.getTasks(), newTasks)) {
            instance.setTasks(newTasks);
            needUpdate = true;
        }

        if (needUpdate) {
            updateById(instance);
            log.debug("更新流程实例 {} 的详细信息", instance.getProcessInstanceId());
        }
    }

    /**
     * 将钉钉API返回的时间字符串转换为LocalDateTime
     *
     * @param timeStr 时间字符串
     * @return LocalDateTime
     */
    private LocalDateTime convertToLocalDateTime(String timeStr) {
        return LocalDateTimeUtil.parse(timeStr, "yyyy-MM-dd'T'HH:mm'Z'");
    }

    @Override
    public void saveData(String processCode, String instanceId, GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResult processDetail) {
        // 创建流程实例实体
        // 创建流程实例实体
        BDingProcessInstances entity = new BDingProcessInstances()
                .setProcessCode(processCode)
                .setProcessInstanceId(instanceId)
                .setTitle(processDetail.getTitle())
                .setBusinessId(processDetail.getBusinessId())
                .setStatus(processDetail.getStatus())
                .setResult(processDetail.getResult())
                .setOriginatorUserId(processDetail.getOriginatorUserId())
                .setOriginatorDeptId(processDetail.getOriginatorDeptId())
                .setOriginatorDeptName(processDetail.getOriginatorDeptName())
                .setCreateTime(convertToLocalDateTime(processDetail.getCreateTime()))
                .setFinishTime(convertToLocalDateTime(processDetail.getFinishTime()))
                .setApproverUserIds(JacksonUtil.toJsonString(processDetail.getApproverUserIds()))
                .setCcUserIds(JacksonUtil.toJsonString(processDetail.getCcUserIds()))
                .setFormComponentValues(JacksonUtil.toJsonString(processDetail.getFormComponentValues()))
                .setOperationRecords(JacksonUtil.toJsonString(processDetail.getOperationRecords()))
                .setTasks(JacksonUtil.toJsonString(processDetail.getTasks()))
                .setBizAction(processDetail.getBizAction())
                .setBizData(processDetail.getBizData())
                .setAttachedProcessInstanceIds(JacksonUtil.toJsonString(processDetail.getAttachedProcessInstanceIds()))
                .setMainProcessInstanceId(processDetail.getMainProcessInstanceId());
        save(entity);
    }

    public void save(GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResult processDetail, BDingProcessInstances processInstances) {
        processInstances.setStatus(processDetail.getStatus());
        processInstances.setResult(processDetail.getResult());
        processInstances.setFinishTime(convertToLocalDateTime(processDetail.getFinishTime()));
        processInstances.setOperationRecords(JacksonUtil.toJsonString(processDetail.getOperationRecords()));
        updateById(processInstances);
        if (processInstances.processCompleted() ) {
            RContractsSubjectNodes contractsSubjectNodes =   dingProcessInstancesMapper.getJoinEty(processInstances.getId());
            if(ObjectUtil.isNotNull(contractsSubjectNodes)){
                calcContractNodeData(processInstances.getProcessCode(),contractsSubjectNodes,Boolean.TRUE);
            }
        }
    }


    @Override
    public void calcContractNodeData(String processCode, RContractsSubjectNodes contractNodes){
        calcContractNodeData(processCode,contractNodes,Boolean.FALSE);
    }

    public void calcContractNodeData(String processCode, RContractsSubjectNodes contractNodes , boolean fromJob){
        Map<String,String> processCodeMap = JacksonUtil.jsonToMap(customDictService.getValue(SfBizDictGlobalConstant.DING_PROCESS_CRAWL_JOB), String.class,String.class);
        if(processCodeMap.containsKey(processCode)){
            processCode = processCodeMap.get(processCode);
        }
        //合同经费拨款请示
        if("PROC-00877770-790A-46C4-AA32-F45BBB721DD4".equals(processCode)){
            // 暂时不需要处理
            log.info("合同经费拨款请示#暂时不需要处理");
            return;
        }
        //可能会关联多个，找到其他的关联记录
        List<BDingProcessInstances> cacheList = dingProcessInstancesMapper.getJoinList(contractNodes.getId(),processCode);

        long completedCount =  cacheList.stream().filter(BDingProcessInstances::processCompleted).count();
        //全部审批都通过了，进行状态更迭
        if(completedCount == cacheList.size()){
            switch (processCode) {
                //发票开具申请单
                case "PROC-5FYJ94FV-AZJ38GPG2T2M56AH6Z532-3VUB9YSJ-U" -> {
                    handleInvoiceApply(contractNodes,cacheList);
                }
                //到款通知单
                case "PROC-27E43C5C-A448-4714-9F7E-BE1A1A8A1E01" -> {
                    handlePaymentResult(contractNodes,cacheList);
                }
            }
            contractNodesService.calculateNodeStatusInternal(contractNodes,contractsService.getById(contractNodes.getContractId()));
            if(fromJob){
                contractNodesService.updateById(contractNodes);
            }

        }
    }

    private void handlePaymentResult(RContractsSubjectNodes contractNodes, List<BDingProcessInstances> dingProcessInstancesListL) {
        List<RContractsSubjectNodes.PaymentInfo> paymentInfos = new ArrayList<>();
        //到款金额（元）
        BigDecimal total = CalcUtil.saveScale4(
                dingProcessInstancesListL.stream().filter(BDingProcessInstances::processCompleted).map((instances) -> {
                    List<GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResultFormComponentValues> valuesList = JacksonUtil.jsonToList(instances.getFormComponentValues(), GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResultFormComponentValues.class);
                    LocalDate date    = LocalDateTimeUtil.parseDate(valuesList.stream().filter(item -> "DDDateField_GMGFLQCCHI00".equals(item.getId())).findFirst().get().getValue(),
                                DatePattern.NORM_DATE_PATTERN) ;
                    BigDecimal amount =  CalcUtil.saveScale6(new BigDecimal(valuesList.stream().filter(item -> "TextField-K2AD4O5B".equals(item.getId())).findFirst().get().getValue()).divide(CalcUtil.BIG_DEC_10000));
                    paymentInfos.add(new RContractsSubjectNodes.PaymentInfo(amount,date));
                    return amount ;
                }).toList());
        contractNodes.setTaxValidNodeAmount(total);
        paymentInfos.sort(Comparator.comparing(RContractsSubjectNodes.PaymentInfo::getDate).reversed());
        contractNodes.setPaymentInfo(JacksonUtil.toJsonString(paymentInfos));
    }

    private void handleInvoiceApply(RContractsSubjectNodes contractNodes, List<BDingProcessInstances> dingProcessInstancesListL) {
        //本次开具金额（元）
        BigDecimal total = CalcUtil.saveScale4(
                dingProcessInstancesListL.stream().filter(BDingProcessInstances::processCompleted).map((instances) -> {
                    List<GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResultFormComponentValues> valuesList = JacksonUtil.jsonToList(instances.getFormComponentValues(), GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResultFormComponentValues.class);
                    return  CalcUtil.saveScale6(new BigDecimal(valuesList.stream().filter(item -> "MoneyField-JSY8TC1O".equals(item.getId())).findFirst().get().getValue()).divide(CalcUtil.BIG_DEC_10000));
                }).toList());
        contractNodes.setInvoiceTotal(total);
        contractNodes.setCompleteNodeInvoice(CalcUtil.isGreaterEqThan(total, contractNodes.getTaxNodeAmount()));
    }


    @Override
    public void updateProcessInstanceStatus(BDingProcessInstances instance) throws Exception {
        // 调用钉钉API获取最新状态
        var processDetail = DingDingUtil.dingUtil.getProcessInstance(instance.getProcessInstanceId());
        if (processDetail == null) {
            log.warn("获取流程实例 {} 详情失败", instance.getProcessInstanceId());
            return;
        }
        save(processDetail, instance);
    }

    @Override
    public Page<BDingProcessInstances> listPage(DingProcessDTO dingProcessDTO) {
        return dingProcessInstancesMapper.listPage(dingProcessDTO);
    }


}
