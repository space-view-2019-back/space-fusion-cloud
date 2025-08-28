package com.ht.cloud.model.vo.screen;

import com.ht.cloud.model.vo.SatelliteScreenVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ScreenProviderStationVo {

    /**
     * 卫星列表，展示滑动
     */
    private List<SatelliteScreenVo> satelliteList;


    /**
     * ID
     */
    private Long id;

    /**
     * 供应商中文名称
     */
    private String name;

}
