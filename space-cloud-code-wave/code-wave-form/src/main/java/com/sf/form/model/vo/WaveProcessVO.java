package com.sf.form.model.vo;

import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.form.model.entity.BWaveProcess;
import lombok.Data;

import java.util.List;

@Data
public class WaveProcessVO  extends BWaveProcess {
    private UserBasicInfoVo submitUser;
    private List<CustomCardDataDTO> cardDataDTOS;

}
