package com.ht.cloud.model.bo.param;

import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.enums.ConditionEnum;
import com.ht.cloud.model.enums.ReportTotalTypeEnum;
import com.ht.cloud.model.vo.report.ConditionalParamVO;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class ReportParamQueryBO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "统计类型必填")
    private ReportTotalTypeEnum totalType;

    @NotNull(message = "参数ID")
    private Long paramId;

    /**
     * 1-20 取值范围
     * 1,2,3 多个状态
     */
    @Pattern(regexp = "^[0-9,-.]{0,30}$", message = "关联参数，传参错误!! eg:1,2,3")
    private String validInfo;

    private List<ReportParamQueryBO> joinParamList = new ArrayList<>();

    /**
     * 保存时生成
     */
    private String paramDesc;

    public ConditionalParamVO transConditionalParam() {
        ConditionalParamVO conditionalParamVO = new ConditionalParamVO();
        conditionalParamVO.setParamId(paramId);
        if (StrUtil.isNotEmpty(validInfo)) {
            String[] validArray = validInfo.split(",");
            switch (totalType) {
                case RANG:
                    conditionalParamVO.setCondition(ConditionEnum.RANGE);
                    conditionalParamVO.setMaxValue(Double.valueOf(validArray[1]));
                    conditionalParamVO.setMinValue(Double.valueOf(validArray[0]));
                    break;
                case STATUS:
                    conditionalParamVO.setCondition(ConditionEnum.STATUS);
                    conditionalParamVO.setStatusSet(Arrays.stream(validArray).map(item -> Double.valueOf(item)).collect(Collectors.toSet()));
                    break;
            }
        }
        return conditionalParamVO;
    }

}
