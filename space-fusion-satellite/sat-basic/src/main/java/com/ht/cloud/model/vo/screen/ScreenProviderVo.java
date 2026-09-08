package com.ht.cloud.model.vo.screen;

import com.ht.cloud.model.entity.BStation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "大屏供应商信息")
public class ScreenProviderVo {


    /**
     * ID
     */
    @Schema(description = "供应商ID")
    private Long id;

    /**
     * 供应商中文名称
     */
    @Schema(description = "供应商中文名称")
    private String name;

    /**
     * 卫星列表，地面站列表
     */
    @Schema(description = "关联地面站列表")
    private List<BStation> stationList;

}
