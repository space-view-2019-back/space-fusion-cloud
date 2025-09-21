package com.wfms.vo.process;

import cn.hutool.core.util.StrUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessNodeNameVo {

    @ApiModelProperty("节点ID")
    private Long nodeId;

    @ApiModelProperty("节点名称")
    private String nodeName;

    @ApiModelProperty("流程名称")
    private String processName;

    @ApiModelProperty("型号ID")
    private Long styleId;

    @ApiModelProperty("流程信息")
    private String processInfo;

    // 目前只有填报查询用到
    private Long processId;     // 当前节点的流程id
    private Long parentProcessId;     // 当前节点的父节点的流程id
    private Long parentNodeId;     // 父节点ID
    private String parentNodeName; // 父节点名称
    private String parentProcessName; // 父节点流程名称

    public void splitProcessInfo() {
        if (StrUtil.isNotBlank(processInfo)) {
            String[] processInfos = processInfo.split("_");
            styleId = Long.valueOf(processInfos[0]);
            processName = processInfos[1];
        }
    }

    public String calcName() {
        return processName + StrUtil.SLASH + nodeName;
    }
}
