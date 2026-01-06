package com.ht.cloud.model.bo;

import com.ht.cloud.model.dto.OrbitalCtlAutoCalcParamDTO;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
public class OrbitalCtlParamCfg {

    // 遥测参数取值映射
    private Map<String,String> pramsMap;

    // 遥测包
    private Long packageId;

    // 电推工作信息
    private OrbitalCtlAutoCalcParamDTO autoCalcParam;

    // 卫星名称
    private String satName;

    // 地点幅角与均值偏差绝对值的偏差阈值
    private double absLatAngle;

    //电推点火延时时间
    private double tp;

    //目的地址
    private String tarAddr;

    /*==============虚拟配置===================*/

    //是否手动计算
    private boolean manualCalc;

    //创建人
    private String createBy = "系统";

}