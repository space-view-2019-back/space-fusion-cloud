package com.ht.cloud.model.vo;

import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessVo {

    /**
     * 流程信息
     */
    private Object obj;

    /**
     * 模板类型
     */
    private TemplateTypeEnum templateType;

    private Integer subType;


    /**
     * 节点详情
     */

    private List<ProcessNodeDetailVo> processNodeList;

    /**
     * 当前节点ID
     */
    private Long nodeId;

    /**
     * 流程状态
     */
    private ProcessStatusEnum processStatus;


    /**
     * 提交人
     */
    private UserBasicInfoVo submitUser;

    /**
     * 流程id
     */
    private Long processId;

    public ProcessVo(Object obj, TemplateTypeEnum templateType) {
        this.obj = obj;
        this.templateType = templateType;
    }
}
