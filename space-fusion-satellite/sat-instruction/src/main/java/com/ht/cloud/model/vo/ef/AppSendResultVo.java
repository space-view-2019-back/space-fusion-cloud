package com.ht.cloud.model.vo.ef;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.enums.InstructionStatusEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
public class AppSendResultVo {

    /**
     * 申请ID，8511 填写,用于回调申请结果通知给8511
     */
    private Long applicationId;

    /**
     * 发送详情
     */

    private AppSendResultDetailVo sendDetail;

    public AppSendResultVo(Long applicationId) {
        this.applicationId = applicationId;
    }

    public static AppSendResultVo makeResult(Long applicationId, List<RTelemetryPlanInstruction> planInstructionList) {
        AppSendResultVo resultVo = new AppSendResultVo(applicationId);
        if (CollectionUtil.isNotEmpty(planInstructionList)) {
            int successStatus = InstructionStatusEnum.HANDLE_SUCCESS.getStatus();
            List<RTelemetryPlanInstruction> errorInstructionList = planInstructionList.stream().filter(item -> !item.getSendStatus().equals(successStatus))
                    .sorted(Comparator.comparing(RTelemetryPlanInstruction::getUpdateTime)).collect(Collectors.toList());
            RTelemetryPlanInstruction telemetryPlanInstruction = null;
            if (errorInstructionList.size() > 0
                    || errorInstructionList.size() == planInstructionList.size()) {
                telemetryPlanInstruction = errorInstructionList.get(0);
            } else {
                telemetryPlanInstruction = planInstructionList.stream().filter(item -> item.getSendStatus().equals(successStatus)).sorted(Comparator.comparing(RTelemetryPlanInstruction::getUpdateTime)).findFirst().get();
            }
            resultVo.setSendDetail(AppSendResultDetailVo.makeResult(telemetryPlanInstruction));
        }
        return resultVo;
    }
}