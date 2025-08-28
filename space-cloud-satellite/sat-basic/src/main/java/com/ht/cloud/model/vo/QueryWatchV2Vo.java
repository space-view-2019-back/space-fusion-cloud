package com.ht.cloud.model.vo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BError;
import com.ht.cloud.model.entity.BWatchApplyCache;
import com.ht.cloud.model.entity.BWatchRule;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.ParamTypeEnum;
import com.ht.cloud.model.enums.WatchTargetEnum;
import com.ht.cloud.model.vo.param.AnomalyResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QueryWatchV2Vo {

    /**
     * 审批信息
     */
    private BWatchApplyCache applyCache;

    /**
     * 规则信息
     */
    private BWatchRule watchRule;

}
