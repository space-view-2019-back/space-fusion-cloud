package com.ht.cloud.model.bo.watch;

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
public class AiWatchRuleNotifyConfig  {

    /**
     * 通知人列表
     */
    private List<Long> personList;

    /**
     * 默认校验人
     */
    private Long verifyUserId;


    /**
     * 默认审批人
     */
    private Long applyUserId;

}
