package com.ht.cloud.model.vo.websocket;

import com.ht.cloud.model.vo.redis.AitParamVO;
import lombok.Data;
import lombok.NoArgsConstructor;
/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2023-08-15
 */
@Data
@NoArgsConstructor
public class PushParamDataVo {

    /**
     * 星上时间，TS
     */
    private String satelliteTime;

    /**
     * b_param表id
     */
    private String paramId;

    /**
     * 源码值
     */
    private String rawValue;

    /**
     * 工程值
     */
    private String paramValue;


    public PushParamDataVo(AitParamVO paramData) {
        this.paramId = paramData.paramId();
        this.rawValue = paramData.getRawValue();
        this.paramValue = paramData.getValueDesc();
    }

}
