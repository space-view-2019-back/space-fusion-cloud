package com.sf.schedule.model.vo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WaveProcessDataVO{

    /**
     * 主键id
     */
    private Long id;

    /**
     * 流程状态
     * 0-待处理, 1-进行中, 2-已完成, 3-已取消
     */
    private SfProcessStatusEnum processStatus;
}
