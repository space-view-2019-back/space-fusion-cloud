package com.ht.cloud.model.bo.formation;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.formation.FUREQ13_OrbitControlResultDTO;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;


@Data
@NoArgsConstructor
public class OrbitListenExcelData {

    // === 轨道控制计划部分 ===
    private Integer seq;                        // 序号
    private String noradId;                     // norad编号
    private String spacecraftName ="微厘空间组网卫星";              // 航天器名称
    private String controlType="低轨工作轨道维持";                 // 控制类型
    private String controlLevel="一般";                // 控制等级
    private String ignitionTime ="";                // 点火时刻（BJT）
    private String flameoutTime="";                // 熄火时刻（BJT）
    private Integer accumulatedIgnitions = 0;       // 累计点火次数
    private Long accumulatedDuration = 0L;        // 累计点火时长（s）
    private String controlTarget = "半长轴";               // 轨控指标
    private String preControlOrbitTime;         // 控前定轨时刻T1
    private Double theoreticalControlAmount = 0.0;    // 理论控制量（M）
    private BigDecimal theoreticalFuelConsumption =BigDecimal.ZERO;  // 理论燃料消耗（kg）
    private String theoreticalFuelConsumptionValue;  // 理论燃料消耗（kg）

    // === 轨道控制效果评估部分 (待填报留空) ===
    private String actualControlAmount;         // 实际控制量
    private String actualFuelConsumption;       // 实际燃料消耗（kg）
    private String postControlOrbitTime;        // 控后定轨时刻T2
    private String precisionEvaluation = "持续变轨中";         // 控后24小时星历精度评估


    public  void  addResult(BAlnesMeanOrbit localOrbit, FUREQ13_OrbitControlResultDTO fureq13OrbitControlResult){
        StringBuilder ignitionTimeBuild = new StringBuilder(),flameoutTimeBuild = new StringBuilder();
        fureq13OrbitControlResult.getIgnitionTimings().forEach(item->{
            ignitionTimeBuild.append(LocalDateTimeUtil.format(item.getIgnitionStartTime(),"yyyy年MM月dd日HH时mm分ss秒")).append(".000秒;").append("\n");
        });

        fureq13OrbitControlResult.getIgnitionTimings().forEach(item->{
            flameoutTimeBuild.append(LocalDateTimeUtil.format(item.getIgnitionEndTime(),"yyyy年MM月dd日HH时mm分ss秒")).append(".000秒;").append("\n");
        });
        ignitionTime += ignitionTimeBuild.toString();
        flameoutTime += flameoutTimeBuild.toString();
        accumulatedIgnitions += fureq13OrbitControlResult.getIgnitionCount();
        accumulatedDuration += fureq13OrbitControlResult.getIgnitionSecTotal();

        if(ObjectUtil.isNotNull(localOrbit)){
            preControlOrbitTime = LocalDateTimeUtil.format(localOrbit.getSatelliteAt(),"yyyy年MM月dd日HH时mm分ss秒")+(".000秒");
        }
        theoreticalControlAmount += fureq13OrbitControlResult.getPlannedDeltaA();
        theoreticalFuelConsumption = theoreticalFuelConsumption.add(new BigDecimal(fureq13OrbitControlResult.getEstimatedFuelConsumption()/1000).setScale(3, RoundingMode.HALF_UP));
    }

}
