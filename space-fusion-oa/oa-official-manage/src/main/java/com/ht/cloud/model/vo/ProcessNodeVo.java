package com.ht.cloud.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.enums.NodeApplyEnum;
import com.ht.cloud.enums.NodeInputEnum;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.ht.cloud.model.entity.RProcessNode;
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
public class ProcessNodeVo {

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
     * 节点输入类型
     */
    @NotNull
    private NodeInputEnum nodeType;

    /**
     * 审批类型：0-会签 1-或签
     */
    private NodeApplyEnum applyType;

    /**
     * 序号
     */
    @NotNull
    private Integer sequence;

    /**
     * 是否必填
     */
    private boolean required;


    /**
     * 处理人
     */
    @JsonIgnore
    private String handleBy;

    /**
     * 节点确认信息[Json]
     */
    @JsonIgnore
    private String confirmInfo;

    /**
     * 用户审批来源
     */
    @JsonIgnore
    private String applyKey;

    /**
     * 处理人信息
     */
    @NotEmpty
    private List<UserBasicInfoVo> handleInfos = new ArrayList<>();


    public ProcessNodeVo(Long id, String nodeName, ProcessStatusEnum nodeStatus, NodeApplyEnum applyType,Integer sequence) {
        this.id = id;
        this.nodeName = nodeName;
        this.nodeStatus = nodeStatus;
        this.sequence = sequence;
    }

    public static ProcessNodeVo generateVO(RProcessNode processNode) {
        return new ProcessNodeVo(processNode.getId(), processNode.getNodeName(), processNode.getNodeStatus(),processNode.getApplyType(), processNode.getSequence());
    }

    public RProcessNode tranEty(Long processId, Long loginId) {
        RProcessNode processNode =  new RProcessNode(processId, nodeName,applyType, sequence, loginId);
        processNode.setSendCard(NodeInputEnum.CUSTOM_JOIN_APPLY_NOTIFY.equals(nodeType));
        processNode.setConfirmInfo(confirmInfo);
        return processNode;
    }

}
