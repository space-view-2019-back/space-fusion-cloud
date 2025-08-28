package com.ht.cloud.model.vo.orekit;

import lombok.Data;

/**
 * @program: sat-manager-cloud
 * @description: DataType.h中ORBIT_ELEMENT_STRUCT
 * @author: JiachengLai
 * @create: 2022-02-07
 **/

@Data
public class OrbitElement {
    private Double dA;
    private Float fRAAN;
    private Float fOmg;
    private Float fLamda;
    private Float fI;
    private Float fe;
    private Float fF;
    private Float fM;
    private Float fE;
}
