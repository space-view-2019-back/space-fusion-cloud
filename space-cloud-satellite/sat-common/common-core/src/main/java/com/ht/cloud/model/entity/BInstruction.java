package com.ht.cloud.model.entity;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.dto.InstructionApplyInfoDTO;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.enums.OperateType;
import com.sf.core.utils.JacksonUtil;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-25
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BInstruction implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * id 雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 参数code
     */
    private String code;

    /**
     * 星上代号
     */
    private String fileCode;

    /**
     * 参数name
     */
    private String name;

    /**
     * 指令类型 1-直接指令 2-间接指令 3-程控指令块 4-程控数据块 ,参考：InstructionTypeEnum
     */
    private InstructionTypeEnum type;

    /**
     * 指令内容
     */
    private String content;

    /**
     * 指令包装内容
     */
    @TableField(exist = false)
    private String contentBlock;

    /**
     * 是否可以发送该指令  t-不可以  f - 可以
     */
    @Builder.Default
    private Boolean isDisable = false;

    /**
     * satellite表id
     */
    private Long satelliteId;

    /**
     * 指令类型
     */
    private String category;


    /**
     * 分组ID
     */
    private Long groupId;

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
     * 审批发起人
     */
    private Long commitUserId;

    private Long versionId;

    private Long verifyId;

    /**
     * 指令当前状态
     */
    private ApplyStatus status;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * 操作类型（会记录最后一个类型）
     */
    private OperateType operateType;

    @TableField(exist = false)
    private String groupInfo;

    @TableField(exist = false)
    private SInstructionUpdateLog updateLog;

    @TableField(exist = false)
    private String satelliteName;

    @TableField(exist = false)
    private String statusDesc;

    @TableField(exist = false)
    private String typeDesc;

    @TableField(exist = false)
    private List<InstructionApplyInfoDTO> verifyInfoList;

    @TableField(exist = false)
    private List<InstructionApplyInfoDTO> applyInfoList;

    public SInstructionUpdateLog newLog(LocalDateTime now, Long curUserId, boolean complete) {
        SInstructionUpdateLog addLog = new SInstructionUpdateLog();
        addLog.setInsStatus(getStatus());
        addLog.setInsId(getId());
        addLog.setOperateType(getOperateType());
        addLog.setCreateTime(now);
        addLog.setCreateUserId(curUserId);
        addLog.setCommitUserId(getCommitUserId());
        addLog.setComplete(complete);
        addLog.setVersionId(versionId);
        addLog.setSatelliteId(satelliteId);
        if (CollectionUtil.isNotEmpty(applyInfoList)) {
            addLog.setApplyInfo(JacksonUtil.toJsonString(applyInfoList));
        }
        if (CollectionUtil.isNotEmpty(verifyInfoList)) {
            addLog.setVerifyInfo(JacksonUtil.toJsonString(verifyInfoList));
        }

        if (StrUtil.isNotBlank(applyInfo) && StrUtil.isBlank(addLog.getApplyInfo())) {
            addLog.setApplyInfo(applyInfo);
        }
        if (StrUtil.isNotBlank(verifyInfo) && StrUtil.isBlank(addLog.getVerifyInfo())) {
            addLog.setVerifyInfo(verifyInfo);
        }
        return addLog;
    }

    public void initApplyInfo() {
        if (StrUtil.isNotEmpty(applyInfo)) {
            this.applyInfoList = JacksonUtil.jsonToList(applyInfo, InstructionApplyInfoDTO.class);
        }
        if (StrUtil.isNotEmpty(verifyInfo)) {
            this.verifyInfoList = JacksonUtil.jsonToList(verifyInfo, InstructionApplyInfoDTO.class);
        }
    }

    public void resetVersion() {
        this.versionId = IdUtil.getSnowflakeNextId();
    }

    public String showCode() {
        return code + "_" + name;
    }

}
