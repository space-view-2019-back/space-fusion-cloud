package com.ht.cloud.model.vo.ins;


import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.dto.InstructionApplyInfoDTO;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.OperateType;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class InstructionApplyLog {

    /**
     * 指令ID
     */
    @JsonIgnore
    private Long insId;

    private Long satelliteId;

    /**
     * 指令状态
     */
    private ApplyStatus insStatus;

    /**
     * 操作状态
     */
    private OperateType operateType;

    /**
     * 之前值
     */
    @JsonIgnore
    private String beforeInsInfo;

    /**
     * 之后值
     */
    @JsonIgnore
    private String afterInsInfo;


    private Long versionId;

    /**
     * 审核人
     */
    @JsonIgnore
    private String applyInfo;

    /**
     * 审核人
     */
    @JsonIgnore
    private String verifyInfo;


    private List<InstructionApplyInfoDTO> applyList;

    private List<InstructionApplyInfoDTO> verifyList;

    private String satelliteName;

    private String groupInfo;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime createTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;


    private InstructionCoreDataVo insData;

    private InstructionCoreDataVo changeData;


    public void initCoreData() {
        switch (operateType) {
            case ADD -> {
                this.insData = JacksonUtil.parseObject(afterInsInfo, InstructionCoreDataVo.class);
            }
            case UPDATE -> {
                this.insData = JacksonUtil.parseObject(beforeInsInfo, InstructionCoreDataVo.class);
                this.changeData = JacksonUtil.parseObject(afterInsInfo, InstructionCoreDataVo.class);
            }
            default -> {
                this.insData = JacksonUtil.parseObject(beforeInsInfo, InstructionCoreDataVo.class);
            }
        }
    }

    public void initHistoryData(InstructionApplyLog mainLog) {
        mainLog.setInsStatus(insStatus);
        if (StrUtil.isNotEmpty(applyInfo)) {
            mainLog.setApplyList(JacksonUtil.jsonToList(applyInfo, InstructionApplyInfoDTO.class));
        }
        if (StrUtil.isNotEmpty(verifyInfo)) {
            mainLog.setVerifyList(JacksonUtil.jsonToList(verifyInfo, InstructionApplyInfoDTO.class));
        }
        mainLog.setEndTime(createTime);
    }

}
