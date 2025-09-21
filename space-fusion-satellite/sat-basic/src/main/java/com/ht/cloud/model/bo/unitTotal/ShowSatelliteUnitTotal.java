package com.ht.cloud.model.bo.unitTotal;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;


@Data
public class ShowSatelliteUnitTotal implements Serializable {

    /**
     * 标题内容
     */
    private List<String> titleList = new ArrayList<>();

    /**
     * 数据内容
     */
    private List<List<Object>> dataList = new ArrayList<>();


}
