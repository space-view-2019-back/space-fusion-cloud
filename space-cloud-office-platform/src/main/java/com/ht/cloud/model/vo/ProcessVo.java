package com.ht.cloud.model.vo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.enums.NodeInputEnum;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.ht.cloud.model.entity.RProcessNode;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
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

    public ProcessVo(Object obj, TemplateTypeEnum templateType) {
        this.obj = obj;
        this.templateType = templateType;
    }
}
