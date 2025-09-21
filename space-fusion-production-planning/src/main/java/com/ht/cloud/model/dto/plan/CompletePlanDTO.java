package com.ht.cloud.model.dto.plan;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.enums.PlanDelayType;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.utils.StrUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.poi.util.StringUtil;

import java.time.LocalDate;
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

    /**
     * 实际开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate startTime;

    /**
     * 实际完成时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate endTime;

    /**
     * 推迟原因分类
     */
    private PlanDelayType delayType;

    /**
     * 未完成原因描述
     */
    private String delayDesc;
    /**
     * 审批节点信息
     */
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;

    public String overdueReason() {
        if(ObjectUtil.isNotNull(delayType)){
            //            if(StringUtil.isNotBlank(delayDesc)){
//                overdueReason.append("<br />").append("描述：").append(delayDesc).append("<br />");
//            }
            return "延迟原因：" + delayType.getDesc()
                    ;
        }
        return StrUtil.EMPTY;
    }

    public void initDescription() {
        nodeVos.getFirst().setDescription(overdueReason());
    }
}
