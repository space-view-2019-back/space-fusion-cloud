package com.sf.biz.service;

import com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceResponseBody;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ding.DingProcessDTO;
import com.sf.biz.model.entity.BDingProcessInstances;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import jakarta.validation.Valid;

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

    void calcContractNodeData(String processCode, RContractsSubjectNodes contractNodes);

    void updateProcessInstanceStatus(BDingProcessInstances instance) throws Exception;

    Page<BDingProcessInstances> listPage(@Valid DingProcessDTO dingProcessDTO);
}
