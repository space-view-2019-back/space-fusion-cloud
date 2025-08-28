package com.ht.cloud.model.dto.telemetry;

import com.ht.cloud.model.dto.TdPageDTO;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.frame.ShowFrameVo;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryFrameTdPageDTO extends TdPageDTO<ShowFrameVo> {

    private static final long serialVersionUID = 1L;

    /**
     * 卫星ID
     */
    @NotEmpty
    private List<String> satelliteIds;

    /**
     * 查询类型
     */
    private List<TelemetryTypeEnum> telemetryTypes;


    /**
     * 是否查询包数据
     */

    private boolean queryPkg = false;

    /**
     * 是否数据解扰
     */

    private boolean decryptData = false;

}
