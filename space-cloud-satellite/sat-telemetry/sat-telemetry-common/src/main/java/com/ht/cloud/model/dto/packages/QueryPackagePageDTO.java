package com.ht.cloud.model.dto.packages;

import com.ht.cloud.model.dto.TdPageDTO;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.frame.ShowFrameVo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data

public class QueryPackagePageDTO extends TdPageDTO<ShowFrameVo> {

    /**
     * 卫星ID
     */
    @NotEmpty
    private List<Long> packageIds;


    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    /**
     * 查询类型
     */
    private List<TelemetryTypeEnum> telemetryTypes;

}
