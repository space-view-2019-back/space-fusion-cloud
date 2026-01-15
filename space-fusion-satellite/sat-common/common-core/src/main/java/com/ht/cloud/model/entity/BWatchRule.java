package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.dto.InstructionApplyInfoDTO;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.WatchTargetEnum;
import com.ht.cloud.model.enums.WatchTypeEnum;
import com.ht.cloud.model.vo.watch.WatchRuleLogVo;
import com.sf.core.utils.JacksonUtil;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2022-08-11
 */
@Data
@NoArgsConstructor
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BWatchRule implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 判读类型
     * 11 直接指令公共前判
     * 12 直接指令公共后判
     * 21 间接指令公共前判
     * 22 间接指令公共后判
     * 31 程控数据块公共前判
     * 32 程控数据块公共后判
     * 41 程控指令块公共前判
     * 42 程控指令块公共后判
     * 51 指令私有前判
     * 52 指令私有后判
     * 61 故障指令私有前判
     * 62 故障指令私有后判
     * 71 故障指令组私有前判
     * 72 故障指令组私有后判
     * 101 遥测参数判读规则
     * 102 自定义参数判读规则
     * 201 故障判读规则
     */
    private WatchTypeEnum type;

    /**
     * 判读关联数据id，如指令id、遥测参数id、自定义参数id、故障id
     */
    private Long typeId;

    /**
     * 判读公式
     */
    private String formula;
    /**
     * 判读公式(中文)
     */
    private String chineseFormula;

    /**
     * 判读通过执行措施
     */
    private String successHandleConfig;

    /**
     * 判读失败执行措施
     */
    private String failHandleConfig;

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 分组ID
     */
    private WatchTargetEnum target;


    /**
     * 描述
     */
    private String ruleDesc;

    /**
     * 规则标题
     */
    private String ruleTitle;


    /**
     * 版本号
     */
    private Long versionId;


    private boolean disable;

    private Boolean formulaResult;

    private Integer validCount;

    /**
     * 校对人
     */
    @JsonIgnore
    private String verifyInfo;

    /**
     * 审核人
     */
    @JsonIgnore
    private String applyInfo;

    /**
     * 来源  1-AI  和 0-人工
     */
    private Integer source = 0;

    /**
     * 异常结果
     */
    private String anomalyResult;

    /**
     * 异常结果推送时间
     */
    private LocalDateTime anomalyResultTime;


    private Long unitId;

    /**
     * 分析任务来源ID
     */
    private Long taskId;

    /**
     * 处理标记（0 未处理, 1 已处理，）
     */
    private Integer handleFlag = 1;

    /**
     * 审批状态
     */
    private ApplyStatus applyStatus;

    /*========================虚拟字段=======================*/

    @Builder.Default
    @TableField(exist = false)
    private List<InstructionApplyInfoDTO> verifyList = new ArrayList<>();

    @Builder.Default
    @TableField(exist = false)
    private List<InstructionApplyInfoDTO> applyList = new ArrayList<>();

    @TableField(exist = false)
    private String unitInfo;

    /**
     * 提交人
     */
    @TableField(exist = false)
    private Long commitUserId;

    @TableField(exist = false)
    private String commitUser;

    @TableField(exist = false)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String titleInfo;

    public BWatchRule(Long typeId, String ruleTitle) {
        this.typeId = typeId;
        this.ruleTitle = ruleTitle;
    }

    public void initApplyInfo() {
        if (StrUtil.isNotEmpty(applyInfo)) {
            this.applyList = JacksonUtil.jsonToList(applyInfo, InstructionApplyInfoDTO.class);
        }
        if (StrUtil.isNotEmpty(verifyInfo)) {
            this.verifyList = JacksonUtil.jsonToList(verifyInfo, InstructionApplyInfoDTO.class);
        }
    }

    public void applyInfoToJson() {
        this.applyInfo = JacksonUtil.toJsonString(applyList);
        this.verifyInfo = JacksonUtil.toJsonString(verifyList);
    }

    public BWatchRule(Long id, WatchTypeEnum type, Long satelliteId, String ruleDesc) {
        this.id = id;
        this.type = type;
        this.satelliteId = satelliteId;
        this.ruleDesc = ruleDesc;
    }

    public String transLogData(String paramInfo, String unitInfo) {
        return JacksonUtil.toJsonString(new WatchRuleLogVo(ruleTitle, paramInfo, unitInfo));
    }

    public String totalDesc() {
        return String.format("%s@%s", ruleTitle, id);
    }


    public String transHistoryData() {
        return JacksonUtil.toJsonString(Arrays.asList(this));
    }

}
