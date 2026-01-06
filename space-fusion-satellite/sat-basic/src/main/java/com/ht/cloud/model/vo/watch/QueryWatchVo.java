package com.ht.cloud.model.vo.watch;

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
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QueryWatchVo {

    /**
     * 数据ID
     */
    private Long dataId;

    /**
     * 规则iD
     */
    private Long watchRuleId;


    /**
     * 描述
     */
    private String desc;

    /**
     * 大类型
     */
    private WatchTargetEnum target;

    /**
     * 故障信息
     */
    private BError errorInfo;

    /**
     * 规则Map
     */
    private Map<Integer, BWatchRule> watchMap;

    /**
     * 操作人员
     */
    private String updateUser;

    /**
     * 审批信息
     */
    private BWatchApplyCache applyCache;


    private boolean disable;

    private Long unitId;

    @TableField(exist = false)
    private String commitUser;


    private String titleInfo;

    /**
     * 版本号
     */
    private Long versionId;

    /**
     * 更新时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * 卫星id
     */
    private Long satelliteId;

    private Boolean formulaResult;

    /**
     * 来源  1-AI  和 0-人工
     */
    private Integer source = 0;

    /**
     * 异常结果
     */
    private AnomalyResult anomalyResult;

    /**
     * 异常结果推送时间
     */
    private LocalDateTime anomalyResultTime;

    /**
     * 处理标记（0 未处理, 1 已处理，）
     */
    private Integer handleFlag = 1;

    /**
     * 参数类型
     */
    private ParamTypeEnum paramType;

    /**
     * 审批状态
     */
    private ApplyStatus applyStatus;

}
