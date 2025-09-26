package com.sf.biz.service;

import com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceResponseBody;
import com.sf.biz.model.entity.BDingProcessInstances;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 钉钉审批流程实例 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
public interface IBDingProcessInstancesService extends IService<BDingProcessInstances> {

    void saveData(String processCode,String instanceId ,GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResult processDetail);

    void updateProcessInstanceStatus(BDingProcessInstances instance) throws Exception;
}
