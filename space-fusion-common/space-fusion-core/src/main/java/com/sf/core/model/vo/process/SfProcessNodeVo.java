package com.sf.core.model.vo.process;

import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.enums.SfNodeInputEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class SfProcessNodeVo {

    /**
     * 节点ID
     */
    @NotNull
    protected Long id;

    /**
     * 模板ID
     */
    @NotNull
    protected Long templateId;

    /**
     * 节点名称
     */
    @NotBlank
    protected String nodeName;

    /**
     * 节点输入类型
     */
    @NotNull
    protected SfNodeInputEnum nodeType;

    /**
     * 审批类型：0-会签 1-或签
     */
    protected SfNodeApplyEnum applyType;

    /**
     * 序号
     */
    @NotNull
    protected Integer sequence;

    /**
     * 是否必填
     */
    protected boolean required;


    /**
     * 用户审批来源
     */
    protected String applyKey;

    /**
     * 自动审批
     */
    protected Boolean autoApply;


    /**
     * 节点提交描述
     */
    protected String description;

    /**
     * 分组KEY(目前只支持单个条件)
     */
    protected Integer groupKey;

    /**
     * 处理人信息
     */
    protected List<UserBasicInfoVo> handleInfos = new ArrayList<>();


}
