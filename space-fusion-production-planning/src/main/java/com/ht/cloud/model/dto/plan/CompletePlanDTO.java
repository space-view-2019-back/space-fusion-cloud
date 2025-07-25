package com.ht.cloud.model.dto.plan;

import com.ht.cloud.model.enums.PlanDelayType;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.poi.util.StringUtil;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompletePlanDTO {

    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;

    private PlanDelayType delayType;

    private String delayDesc;
    /**
     * 审批节点信息
     */
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;

    public String overdueReason() {
        StringBuilder overdueReason = new StringBuilder();
        overdueReason.append("延迟原因：").append(delayType.getDesc()).append("\n");
        if(StringUtil.isNotBlank(delayDesc)){
            overdueReason.append("\n").append("具体描述：").append(delayDesc).append("\n");
        }
        return overdueReason.toString();
    }
}
