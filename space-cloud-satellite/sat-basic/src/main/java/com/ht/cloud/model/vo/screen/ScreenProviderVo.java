package com.ht.cloud.model.vo.screen;

import com.ht.cloud.model.entity.BStation;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ScreenProviderVo {


    /**
     * ID
     */
    private Long id;

    /**
     * 供应商中文名称
     */
    private String name;

    /**
     * 卫星列表，地面站列表
     */
    private List<BStation> stationList;

}
