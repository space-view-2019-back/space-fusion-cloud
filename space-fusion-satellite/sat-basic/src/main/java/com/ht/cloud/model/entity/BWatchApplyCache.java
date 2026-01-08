package com.ht.cloud.model.entity;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.dto.InstructionApplyInfoDTO;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.OperateType;
import com.ht.cloud.model.enums.WatchDataType;
import com.ht.cloud.utils.CacheService;
import com.sf.core.utils.JacksonUtil;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2023-12-12
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("b_watch_apply_cache")
public class BWatchApplyCache implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 雪花算法
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 主规则ID
     */
    private Long ruleId;

    /**
     * 数据类型
     */
    private WatchDataType dataType;

    /**
     * 标题详细
     */
    private String titleInfo;

    /**
     * 实体详情
     */
    private String detailInfo;

    /**
     * 版本号
     */
    private Long versionId;

    /**
     * 卫星ID
     */
    @TableField(exist = false)
    private Long satelliteId;

    /**
     * 操作状态
     */
    private OperateType operateType;

    /**
     * 审批状态
     */
    private ApplyStatus applyStatus;

    /**
     * 校验信息
     */
    @JsonIgnore
    private String verifyInfo;

    /**
     * 审批信息
     */
    @JsonIgnore
    private String applyInfo;

    /**
     * 提交人
     */
    private Long commitUserId;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime updateTime;

    /*========================虚拟字段=======================*/
    @TableField(exist = false)
    private List<InstructionApplyInfoDTO> verifyList = new ArrayList<>();

    @TableField(exist = false)
    private List<InstructionApplyInfoDTO> applyList = new ArrayList<>();

    public SWatchRuleLog newLog(LocalDateTime now, Long curUserId) {
        SWatchRuleLog addLog = new SWatchRuleLog();
        addLog.setApplyStatus(getApplyStatus());
        addLog.setRuleId(getId());
        addLog.setOperateType(getOperateType());
        addLog.setCreateTime(now);
        addLog.setCreateUserId(curUserId);
        addLog.setVersionId(versionId);
        if (CollectionUtil.isNotEmpty(applyList)) {
            addLog.setApplyInfo(JacksonUtil.toJsonString(applyList));
        }
        if (CollectionUtil.isNotEmpty(verifyList)) {
            addLog.setVerifyInfo(JacksonUtil.toJsonString(verifyList));
        }

        if (StrUtil.isNotBlank(applyInfo) && StrUtil.isBlank(addLog.getApplyInfo())) {
            addLog.setApplyInfo(applyInfo);
        }
        if (StrUtil.isNotBlank(verifyInfo) && StrUtil.isBlank(addLog.getVerifyInfo())) {
            addLog.setVerifyInfo(verifyInfo);
        }
        return addLog;
    }

    public static BWatchApplyCache newApplyCache(BWatchRule watchRule) {
        BParam bParam = CacheService.getParamCache(watchRule.getTypeId().toString());
        String paramInfo = bParam.getParaCode() + "_" + bParam.getParaName();
        return new BWatchApplyCache(watchRule.transLogData(paramInfo, watchRule.getUnitInfo()), watchRule.transHistoryData(),
                watchRule.getVersionId(), watchRule.getCommitUserId());
    }

    public BWatchApplyCache transShowVo() {
        return new BWatchApplyCache(operateType, applyStatus, verifyList, applyList);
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

    public void resetApplyInfo() {
        initApplyInfo();
        if (CollectionUtil.isNotEmpty(applyList)) {
            applyList.forEach(item -> {
                item.reset(ApplyStatus.APPLY);
            });
        }
        if (CollectionUtil.isNotEmpty(verifyList)) {
            verifyList.forEach(item -> {
                item.reset(ApplyStatus.VERIFY);
            });
        }
    }

    public void resetVersion() {
        this.versionId = IdUtil.getSnowflakeNextId();
        this.id = IdUtil.getSnowflakeNextId();
        resetApplyInfo();
    }

    public void resetVersion(LocalDateTime now) {
        resetVersion();
        this.createTime = now;
        this.updateTime = now;
    }


    public BWatchApplyCache(String titleInfo, String detailInfo, Long versionId, Long commitUserId) {
        this.titleInfo = titleInfo;
        this.detailInfo = detailInfo;
        this.versionId = versionId;
        this.commitUserId = commitUserId;
    }

    public BWatchApplyCache(OperateType operateType, ApplyStatus applyStatus, List<InstructionApplyInfoDTO> verifyList, List<InstructionApplyInfoDTO> applyList) {
        this.operateType = operateType;
        this.applyStatus = applyStatus;
        this.verifyList = verifyList;
        this.applyList = applyList;
    }
}
