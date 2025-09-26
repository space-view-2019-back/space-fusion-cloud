package com.sf.biz.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceResponseBody;
import com.sf.biz.model.entity.BDingProcessInstances;
import com.sf.biz.dao.mapper.BDingProcessInstancesMapper;
import com.sf.biz.service.IBDingProcessInstancesService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.util.DingDingUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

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

    /**
     * 更新实例的其他字段（状态未变化时）
     *
     * @param instance 实例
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
        return LocalDateTimeUtil.parse(timeStr,"yyyy-MM-dd'T'HH:mm'Z'");
    }

    @Override
    public void saveData(String processCode,String instanceId,GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResult processDetail) {
        // 创建流程实例实体
        save(processCode,instanceId,processDetail, null);
    }

    public void save(String processCode,String instanceId,GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResult processDetail,Long id) {
        // 创建流程实例实体
        BDingProcessInstances entity = new BDingProcessInstances()
                .setProcessCode(processCode)
                .setId(id)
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
        if(ObjectUtil.isNull(id)){
            save(entity);
        }else {
            updateById(entity);
        }
    }

    @Override
    public void updateProcessInstanceStatus(BDingProcessInstances instance) throws Exception {
        // 调用钉钉API获取最新状态
        var processDetail = DingDingUtil.dingUtil.getProcessInstance(instance.getProcessInstanceId());
        if (processDetail == null) {
            log.warn("获取流程实例 {} 详情失败", instance.getProcessInstanceId());
            return;
        }
        save(instance.getProcessCode(),instance.getProcessInstanceId(),processDetail, instance.getId());
    }
}
