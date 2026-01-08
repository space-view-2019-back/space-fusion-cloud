package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.google.common.util.concurrent.AtomicDouble;
import com.ht.cloud.model.bo.OrbitalCtlParamCfg;
import com.ht.cloud.model.dto.OrbitalCtlAutoCalcParamDTO;
import com.ht.cloud.model.dto.OrbitalCtlManualCalcParamDTO;
import com.ht.cloud.model.dto.OrbitalCtlParamDTO;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.OrbitCtlPlanVO;
import com.ht.cloud.service.IBAlnesOrbitCtlService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.ht.cloud.service.ITDBPackageDataService;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Slf4j
public class AlnesOrbitControlThread extends Thread {

    // 1. 地球参考半径 (m)
    private static final double EARTH_RADIUS = 6378137.0;

    // 2. 地球引力常数 (m^3/s^2)
    private static final double GRAVITATIONAL_CONSTANT = 3.986005e14;

    // 3. 地球重力加速度 (m/s^2)
    private static final double GRAVITY_ACCELERATION = 9.8;

    // 4. 地球J2带谐系数
    private static final double J2_COEFFICIENT = 1.08263e-3;

    // 5. 参考时间起点 (UTC) 使用LocalDateTime
    public static final LocalDateTime REFERENCE_TIME_UTC = LocalDateTime.of(2017, 1, 1, 0, 0);

    // 6. 参考时间起点 (北京时间) 使用LocalDateTime
    public static final LocalDateTime REFERENCE_TIME_BEIJING = REFERENCE_TIME_UTC.plusHours(8);




    /*===================实体参数====================*/
    /**
     * 遥测圈次
     */
    private BTelemetryPlan telemetryPlan;

    /**
     * 卫星信息
     */
    private BSatellite satellite;

    /**
     * 配置信息
     */
    private OrbitalCtlParamCfg paramCfgBO;


    /**
     * 规划输入参数
     */
    private final OrbitalCtlAutoCalcParamDTO autoCalcParamDTO;

    public AlnesOrbitControlThread(BTelemetryPlan telemetryPlan, BSatellite satellite, OrbitalCtlParamCfg paramCfgBO) {
        super("【自动】轨控计划判定#" + satellite.getCnName());
        this.satellite = satellite;
        this.telemetryPlan = telemetryPlan;
        this.paramCfgBO = paramCfgBO;
        this.autoCalcParamDTO = paramCfgBO.getAutoCalcParam();
        paramCfgBO.setManualCalc(false);
        this.telemetryPlan.setActualStartTime(telemetryPlan.getActualStartTime().minusMinutes(5));
        this.telemetryPlan.setActualEndTime(telemetryPlan.getActualEndTime().plusMinutes(5));

    }

    public AlnesOrbitControlThread(BSatellite satellite, OrbitalCtlParamCfg paramCfgBO) {
        super("【手动】轨控计划判定#" + satellite.getCnName());
        this.satellite = satellite;
        this.autoCalcParamDTO = paramCfgBO.getAutoCalcParam();
        OrbitalCtlManualCalcParamDTO manualCalcParamDTO = (OrbitalCtlManualCalcParamDTO) autoCalcParamDTO;
        this.telemetryPlan = new BTelemetryPlan(satellite.getId(), manualCalcParamDTO.getStartTime(), manualCalcParamDTO.getEndTime());
        this.paramCfgBO = paramCfgBO;
        paramCfgBO.setManualCalc(true);
    }


    @Override
    public void run() {
        log.info("{}，查询时间段【{}】~【{}】", getName(), LocalDateTimeUtil.formatNormal(telemetryPlan.getActualStartTime()), LocalDateTimeUtil.formatNormal(telemetryPlan.getActualEndTime()));
        BAlnesOrbitCtl alnesOrbitCtl = new BAlnesOrbitCtl(satellite.getId(), paramCfgBO.isManualCalc() ? 1 : 0, JacksonUtil.toJsonString(autoCalcParamDTO), telemetryPlan.getId(), paramCfgBO.getCreateBy(), telemetryPlan.getActualStartTime(), telemetryPlan.getActualEndTime());
        SpringUtil.getBean(IBAlnesOrbitCtlService.class).save(alnesOrbitCtl);
        /*
         *   自主规划:
         *  卫星测控弧段结束后20min，判断此次测控弧段结束时刻与上一次测控弧段时间间隔大于500min，则将此次测控弧段判为当天首圈，并进行轨道部署规划计算，否则不进行规划；
         */
        if (!paramCfgBO.isManualCalc()) {
            BTelemetryPlan lastPlan = SpringUtil.getBean(IBTelemetryPlanService.class).lambdaQuery()
                    .eq(BTelemetryPlan::getSatelliteId, telemetryPlan.getSatelliteId())
                    .lt(BTelemetryPlan::getActualStartTime, telemetryPlan.getActualStartTime())
                    .orderByDesc(BTelemetryPlan::getActualStartTime)
                    .last(SfCoreSystemGlobalConstant.LAST_ONE)
                    .one();
            if (LocalDateTimeUtil.between(lastPlan.getActualStartTime(), telemetryPlan.getActualStartTime(), ChronoUnit.MINUTES) < 500) {
                String msg = "判定【首圈】无效，终止规划";
                printCalcError(msg, alnesOrbitCtl);
                return;
            }
        }
        //关联的包ID
        Long[] pkgIds = new Long[]{paramCfgBO.getPackageId()};
        /* 先找出对应的包数据 */
        Set<BPackageData> packageDataSet = SpringUtil.getBean(ITDBPackageDataService.class)
                .query(pkgIds, TimeTypeEnum.SATELLITE_TIME, new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME},
                        Boolean.FALSE, telemetryPlan.getActualStartTime(), telemetryPlan.getActualEndTime());
        if (CollectionUtil.isEmpty(packageDataSet)) {
            String msg = String.format("【%s】~【%s】时间段无实时数据", telemetryPlan.getActualStartTime(), telemetryPlan.getActualEndTime());
            printCalcError(msg, alnesOrbitCtl);
            return;
        }

        List<OrbitalCtlParamDTO> ctlParamDTOS = OrbitalCtlParamDTO.makeData(packageDataSet, paramCfgBO, satellite.getId(),REFERENCE_TIME_BEIJING);
        /*
            启动规划后，查询用户指定卫星及时段内GNSS轨道包（50B4H）轨道平根遥测数据，计算近地点幅角均值
         */
        double avgLatitudeAngle = calcAvgLatitudeAngle(ctlParamDTOS);
        /*
            c)选取近地点幅角与近地点幅角均值最近的一组轨道平根遥测作为轨道初值；如果近地点幅角与均值偏差绝对值不大于10°，则判定初值有效，继续规划计算，否则终止规划；
         */
        OrbitalCtlParamDTO initDto = ctlParamDTOS.stream().peek(item -> item.calcAvgDiff(avgLatitudeAngle)).min(Comparator.comparing(OrbitalCtlParamDTO::getArgAvgDiff)).get();
        double calcAbsLatAngle = Math.abs(Math.toDegrees(avgLatitudeAngle - initDto.getArgAngle()));
        log.info("{} 近地点幅角均值{},近地点幅角{}，绝对值偏差{}，阈值配置{}", getName(), avgLatitudeAngle, initDto.getLatitudeAngle(), calcAbsLatAngle, paramCfgBO.getAbsLatAngle());
        if (calcAbsLatAngle > paramCfgBO.getAbsLatAngle()) {
            String msg = String.format("判定【初值】无效，终止规划！！初值为： %s, 偏差值 %s", paramCfgBO.getAbsLatAngle(), calcAbsLatAngle);
            printCalcError(msg, alnesOrbitCtl);
            return;
        }
        double PI2 = 2 * Math.PI;
        //利用轨道初值计算轨控时段
        //1)计算轨道半长轴
        double a0 = initDto.getSemiMajorAxis() + EARTH_RADIUS;
        //2)计算轨道角速度
        double n0 = Math.sqrt(GRAVITATIONAL_CONSTANT / Math.pow(a0, 3));
        //3)计算轨道周期
        double T0 = PI2 / n0;
        //4)计算轨道偏心率
//        double e0 = Math.sqrt(Math.pow(initDto.getEccentricityX(), 2) + Math.pow(initDto.getEccentricityY(), 2));
        //5)计算轨道近地点幅角
        double w0 = initDto.getArgAngle();
        //6)计算轨道远地点幅角
        double v0 = (w0 + Math.PI) % (PI2);
        //7)计算首圈远地点时刻相对量


        double ta = 0.00,t0 = initDto.getEpochMoment();
        if (initDto.getLatitudeAngle() <= v0) {
            ta = (v0 - initDto.getLatitudeAngle()) / n0;
        } else {
            ta = (v0 + PI2 - initDto.getLatitudeAngle()) / n0;
        }


        int firstControlOrbitNumber = autoCalcParamDTO.getFirstControlOrbitNumber();


        List<OrbitCtlPlanVO> startVOList = new ArrayList<>();
        //8)计算各圈轨控时段
        for (int orbitIdx = 1; orbitIdx <= autoCalcParamDTO.getControlOrbitCount(); orbitIdx++) {

            double ct0 = t0 + ta + (orbitIdx + firstControlOrbitNumber - 2) * T0 ;

            //电推启动时刻
            double tsi = Math.floor(ct0 - 0.5 * autoCalcParamDTO.getElectricThrusterDuration() - paramCfgBO.getTp());

            //电推点火开始时刻
            double tpi = Math.floor(ct0 - 0.5 * autoCalcParamDTO.getElectricThrusterDuration());

            //电推点火结束时刻
            double tfi = Math.floor(ct0 + 0.5 * autoCalcParamDTO.getElectricThrusterDuration());
            startVOList.add(new OrbitCtlPlanVO(REFERENCE_TIME_BEIJING, tsi, tpi, tfi, paramCfgBO));
        }

        SpringUtil.getBean(IBAlnesOrbitCtlService.class).lambdaUpdate()
                .eq(BAlnesOrbitCtl::getId, alnesOrbitCtl.getId())
                .set(BAlnesOrbitCtl::getStatus, alnesOrbitCtl.successStatus())
                .set(BAlnesOrbitCtl::getPlanDetail, JacksonUtil.toJsonString(startVOList))
                .update();
    }

    private void printCalcError(String msg, BAlnesOrbitCtl alnesOrbitCtl) {
        log.error(msg);
        SpringUtil.getBean(IBAlnesOrbitCtlService.class).lambdaUpdate()
                .eq(BAlnesOrbitCtl::getId, alnesOrbitCtl.getId())
                .set(BAlnesOrbitCtl::getStatus, alnesOrbitCtl.failStatus())
                .set(BAlnesOrbitCtl::getDescription, msg)
                .update();
    }

    // 计算每组 e_i
    private static double calcEi(double ex, double ey) {
        return Math.sqrt(ex * ex + ey * ey);
    }

    // 计算每组 ω_i
    private static double calcLatitudeAngle(double ex, double ey) {
        double ei = calcEi(ex, ey);
        // 防止除以0
        if (ei == 0) return 0;
        double angle;
        if (Math.asin(-ey / ei) >= 0) {
            angle = Math.acos(ex / ei);
        } else {
            angle = 2 * Math.PI - Math.acos(ex / ei);
        }
        return angle;
    }

    // 计算均值 ω̄
    private static double calcAvgLatitudeAngle(List<OrbitalCtlParamDTO> paramDTOList) {
        AtomicDouble sum = new AtomicDouble();
        paramDTOList.forEach(item -> {
//            item.setArgAngle(Math.toDegrees(calcLatitudeAngle(item.getEccentricityX(), item.getEccentricityY())) );
            item.setArgAngle(calcLatitudeAngle(item.getEccentricityX(), item.getEccentricityY()));
            sum.addAndGet(item.getArgAngle());
        });
        return sum.get() / paramDTOList.size();
    }

}
