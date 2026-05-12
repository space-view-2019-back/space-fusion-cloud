package com.ht.cloud.model.bo.formation;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class OrbitalFormationParamCfg {

    // 遥测包代号
    private String packageCode;
    // 遥测标识
    private String packageFlag;

    //圈次间隔时长（分钟）
    private Integer planInvMinute;

    //同圈间隔时长（分钟）
    private Integer syncPlanMinute;

    //最低GNSS数量
    private Integer minGnssSize;

    //GNSS 数据数间隔（秒）
    private Integer gnssInvSec;

    //规划最大的时间间隔秒值
    private Long planInvSec;

    //使用模板指令2的卫星
    private List<Long> insTmpSatelliteIds;

    // 遥测参数取值映射
    private Map<String,String> pramsMap;

    // 地面站ID
    private Long  stationId;

    /*==============虚拟配置===================*/

    //创建人
    private String createBy = "系统";

}