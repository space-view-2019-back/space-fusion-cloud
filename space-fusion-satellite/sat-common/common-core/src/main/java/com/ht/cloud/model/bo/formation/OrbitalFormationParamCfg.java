package com.ht.cloud.model.bo.formation;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
public class OrbitalFormationParamCfg {

    // 遥测包
    private String packageCode;

    //圈次间隔时长（分钟）
    private Integer planInvMinute;

    //最低GNSS数量
    private Integer minGnssSize;

    //GNSS 数据数间隔（秒）
    private Integer gnssInvSec;

    // 遥测参数取值映射
    private Map<String,String> pramsMap;


    /*==============虚拟配置===================*/

    //是否手动计算
    private boolean manualCalc;

    //创建人
    private String createBy = "系统";

}