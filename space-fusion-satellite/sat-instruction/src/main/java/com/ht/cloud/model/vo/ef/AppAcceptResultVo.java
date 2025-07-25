package com.ht.cloud.model.vo.ef;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BInstructionApplication;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class AppAcceptResultVo {

    /**
     * 申请ID，8511 填写,用于回调申请结果通知给8511
     */
    private Long applicationId;

    /**
     * 上注任务接受情况
     * true 接受| false 拒绝
     */
    private Boolean accept;

    /**
     * 结果描述
     */
    private String description;

    public AppAcceptResultVo(Long applicationId, Boolean accept, String description) {
        this.applicationId = applicationId;
        this.accept = accept;
        this.description = description;
        if (ObjectUtil.isNull(accept)) {
            this.description = "正在处理";
        }
    }

    public static AppAcceptResultVo makeResult(List<BInstructionApplication> instructionApplicationList) {
        long falseCount = instructionApplicationList.stream().filter(item -> Boolean.FALSE.equals(item.getAcceptStatus())).count();
        long nullCount = instructionApplicationList.stream().filter(item -> ObjectUtil.isNull(item.getAcceptStatus())).count();
        BInstructionApplication instructionApplication = instructionApplicationList.get(0);
        Boolean curAccept = Boolean.TRUE;
        if (falseCount > 0) {
            curAccept = Boolean.FALSE;
        }
        if (nullCount > 0) {
            curAccept = null;
        }
        return new AppAcceptResultVo(instructionApplication.getApplicationId(), curAccept, instructionApplication.getAcceptDesc());
    }
}