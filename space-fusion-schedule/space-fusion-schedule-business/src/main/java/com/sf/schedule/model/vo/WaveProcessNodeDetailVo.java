package com.sf.schedule.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.schedule.model.entity.BWaveProcessNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class WaveProcessNodeDetailVo {

    /**
     * 节点ID
     */
    @NotNull
    private Long id;

    /**
     * 模板ID
     */
    @NotNull
    private Long templateId;

    /**
     * 节点名称
     */
    @NotBlank
    private String nodeName;

    /**
     * 节点状态：	1-流程中	2-拒绝	3-完成';
     */
    private SfProcessStatusEnum approvalStatus;

    /**
     * 审批类型：0-会签 1-或签
     */
    @JsonIgnore
    private SfNodeApplyEnum applyType;

/*    *//**
     * 节点确认信息[Json]
     *//*
    private String confirmInfo;*/

    /**
     * 处理人信息
     */
    @NotEmpty
    private List<WaveUserInfoVo> handleInfos = new ArrayList<>();


    public WaveProcessNodeDetailVo(Long id, String nodeName, SfProcessStatusEnum nodeStatus) {
        this.id = id;
        this.nodeName = nodeName;
        this.approvalStatus = nodeStatus;
    }

    public static WaveProcessNodeDetailVo generateVO(BWaveProcessNode processNode) {
        WaveProcessNodeDetailVo processNodeDetailVo = new WaveProcessNodeDetailVo(processNode.getId(), processNode.getNodeName(), processNode.getApprovalStatus());
        processNodeDetailVo.setApplyType(processNode.getApplyType());
        return  processNodeDetailVo;
    }


}
