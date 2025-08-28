package com.ht.cloud.model.vo.unit;

import com.sf.core.model.vo.VueSelectVO;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class SatelliteUnitQueryVo {


    private List<String> unitGroupList;

    private List<VueSelectVO> unitGroupVoList;

    public SatelliteUnitQueryVo(List<VueSelectVO> unitGroupVoList) {
        this.unitGroupVoList = unitGroupVoList;
        this.unitGroupList = new ArrayList<>();
    }
}
