package com.sf.form.model.vo;

import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.form.model.entity.BWaveProcess;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WaveProcessDetailVO{

    /**
     * 流程信息
     */
    private Object obj;


    /**
     * 节点详情
     */

    private List<WaveProcessNodeDetailVo> processNodeList;

    /**
     * 当前节点ID
     */
    private Long nodeId;

    /**
     * 流程状态
     */
    private SfProcessStatusEnum processStatus;


    /**
     * 提交人
     */
    private UserBasicInfoVo submitUser;

    /**
     * 当前节点设计id
     */
    private String designNodeId;

    public WaveProcessDetailVO(Object obj) {
        this.obj = obj;
    }

}
