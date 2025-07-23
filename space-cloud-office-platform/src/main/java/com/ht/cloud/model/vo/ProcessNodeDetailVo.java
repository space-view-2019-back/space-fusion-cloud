package com.ht.cloud.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.enums.NodeApplyEnum;
import com.ht.cloud.enums.NodeInputEnum;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.model.entity.RProcessNode;
import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class ProcessNodeDetailVo {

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
    private ProcessStatusEnum nodeStatus;

    /**
     * 审批类型：0-会签 1-或签
     */
    @JsonIgnore
    private SfNodeApplyEnum applyType;

    /**
     * 节点确认信息[Json]
     */
    private String confirmInfo;

    /**
     * 处理人信息
     */
    @NotEmpty
    private List<UserInfoVo> handleInfos = new ArrayList<>();


    public ProcessNodeDetailVo(Long id, String nodeName, ProcessStatusEnum nodeStatus) {
        this.id = id;
        this.nodeName = nodeName;
        this.nodeStatus = nodeStatus;
    }

    public static ProcessNodeDetailVo generateVO(RProcessNode processNode) {
        ProcessNodeDetailVo processNodeDetailVo = new ProcessNodeDetailVo(processNode.getId(), processNode.getNodeName(), processNode.getNodeStatus());
        processNodeDetailVo.setApplyType(processNode.getApplyType());
        processNodeDetailVo.setConfirmInfo(processNode.getConfirmInfo());
        return  processNodeDetailVo;
    }


}
