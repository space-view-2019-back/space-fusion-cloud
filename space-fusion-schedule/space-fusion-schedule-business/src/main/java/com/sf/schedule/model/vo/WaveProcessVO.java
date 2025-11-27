package com.sf.schedule.model.vo;

import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.schedule.model.entity.BWaveProcess;
import lombok.Data;

import java.util.List;

@Data
public class WaveProcessVO  extends BWaveProcess {

    /**
     * 节点ID
     */
    private Long nodeId;

    /**
     * 节点名称
     */
    private String handleNode;

    private UserBasicInfoVo submitUser;
    private List<CustomCardDataDTO> cardDataDTOS;

}
