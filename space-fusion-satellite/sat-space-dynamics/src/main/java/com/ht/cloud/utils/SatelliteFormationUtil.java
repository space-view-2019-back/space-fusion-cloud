package com.ht.cloud.utils;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.poi.excel.ExcelUtil;
import cn.hutool.poi.excel.ExcelWriter;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.OrbitalElements;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.formation.OrbitListenExcelData;
import com.ht.cloud.model.bo.geo.StationVisibilityResult;
import com.ht.cloud.model.dto.formation.*;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.enums.DeployStageEnum;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.exception.MarkDataException;
import com.sf.core.utils.SpringUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.DefaultIndexedColorMap;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.ode.nonstiff.DormandPrince853Integrator;
import org.orekit.attitudes.AttitudeProvider;
import org.orekit.attitudes.FrameAlignedProvider;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.Transform;
import org.orekit.orbits.CartesianOrbit;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.Orbit;
import org.orekit.orbits.PositionAngleType;
import org.orekit.propagation.PropagationType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.semianalytical.dsst.DSSTPropagator;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTForceModel;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTTesseral;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTThirdBody;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTZonal;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.PVCoordinates;
import org.orekit.utils.TimeStampedPVCoordinates;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;


@Slf4j
public class SatelliteFormationUtil {

    public static final double MU = OrbitUtil.EARTH_MU;
    public static final double J2 = OrbitUtil.J2;
    public static final double RE_M = OrbitUtil.RE * 1000;

    /**
     * 核心生成方法
     * * @param creationDate 生成时间
     * @param objectId     目标ID
     * @param dataList     状态向量数据集合
     * @param outputPath   输出的文件路径
     */
    public static void generateOrbitTxt(
            String creationDate,
            String objectId,
            List<SatelliteGnssData> dataList,
            String outputPath) {
        FileUtil.del(outputPath);
        //预报星历txt
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(outputPath))) {

            String startTime = dataList.getFirst().getTimeFmt(), stopTime = dataList.getLast().getTimeFmt();
            // 1. 写入固定的系统声明与元数据模块
            bw.write("VERSION = 1.0\n");
            bw.write("CREATION_DATE = " + creationDate + "\n");
            bw.write("ORIGINATOR = 北京未来导航科技有限公司\n");
            bw.write("COMMENT 星历预报文件\n");
            bw.write("META_DATA = 1\n\n");

            bw.write("META_START\n");
            bw.write("OBJECT_NAME = " + "微厘空间组网卫星"+ objectId + "\n");
            bw.write("OBJECT_ID = " + objectId+ "U\n");
            bw.write("CENTER_NAME = EARTH\n");
            bw.write("REF_FRAME = J2000\n");
            bw.write("TIME_SYSTEM = BJT\n");
            bw.write("UNIT_SYSTEM = KG_M_S_DEG\n");
            bw.write("START_TIME = " + startTime + "\n");
            bw.write("STOP_TIME = " + stopTime + "\n");
            // 动态计算数据的真实行数
            bw.write("DATA_NUM = " + dataList.size() + "\n");
            bw.write("META_STOP\n\n");

            // 2. 写入数据区及表头声明
            bw.write("DATA_START\n");
            // 3. 遍历写入具体数据列
            dataList.forEach(vector -> {
                try {
                    bw.write(vector.toCustomFormat() + "\n");
                } catch (IOException e) {
                    throw new InvalidParamException("星历预报文件写入异常", e);
                }
            });

            // 4. 写入结束符
            bw.write("DATA_STOP\n");
            System.out.println("文件生成成功！输出路径: " + outputPath);
        } catch (Exception e) {
            System.err.println("生成文件时发生异常: " + e.getMessage());
            e.printStackTrace();
        }
    }


    public static void generateOrbitListenExcel(String outputPath, List<OrbitListenExcelData> dataList) {
        //微厘空间组网卫星轨道控制活动监管记录表文件xlsx
        FileUtil.del(outputPath);
        ExcelWriter writer = ExcelUtil.getWriter(outputPath);

        // 航天表单标准：限制在31个字符以内
        writer.renameSheet(dataList.getFirst().getNoradId());

        // --- 1. 构建前两行的复杂合并标题 ---
        // 第一行 (Row 0): 主标题
        writer.merge(0, 0, 0, 16, "微厘空间组网卫星轨道控制活动监管记录表", true);

        // 第二行 (Row 1): 分组子标题
        writer.merge(1, 1, 0, 12, "轨道控制计划", true);
        writer.merge(1, 1, 13, 16, "轨道控制效果评估", true);

        // --- 2. 配置 DTO 属性到 Excel 中文表头的映射关系 ---
        // 这一步告诉 Hutool，写入 DTO 列表时表头该怎么叫，且会严格按照这里添加的顺序生成列
        writer.addHeaderAlias("seq", "序号");
        writer.addHeaderAlias("noradId", "norad编号");
        writer.addHeaderAlias("spacecraftName", "航天器名称");
        writer.addHeaderAlias("controlType", "控制类型");
        writer.addHeaderAlias("controlLevel", "控制等级");
        writer.addHeaderAlias("ignitionTime", "点火时刻（BJT）");
        writer.addHeaderAlias("flameoutTime", "熄火时刻（BJT）");
        writer.addHeaderAlias("accumulatedIgnitions", "累计点火次数");
        writer.addHeaderAlias("accumulatedDuration", "累计点火时长（s）");
        writer.addHeaderAlias("controlTarget", "轨控指标");
        writer.addHeaderAlias("preControlOrbitTime", "控前定轨时刻T1");
        writer.addHeaderAlias("theoreticalControlAmount", "理论控制量（M）");
        writer.addHeaderAlias("theoreticalFuelConsumptionValue", "理论燃料消耗（kg）");

        writer.addHeaderAlias("actualControlAmount", "实际控制量");
        writer.addHeaderAlias("actualFuelConsumption", "实际燃料消耗（kg）");
        writer.addHeaderAlias("postControlOrbitTime", "控后定轨时刻T2");
        writer.addHeaderAlias("precisionEvaluation", "控后24小时星历精度评估\n" +
                "（控后定轨时刻T2预报至熄火点后24小时与控前定轨时刻T1预报至熄火点后24小时的精度误差）");

        // 防止未配置 alias 的 DTO 字段被偷偷写入
        writer.setOnlyAlias(true);

        // --- 4. 执行写入 ---
        // 关键：将游标移动到第 3 行（索引为 2），确保 DTO 的表头刚好写在分组标题的下方
        writer.setCurrentRow(2);
        // 写入 DTO 列表，true 表示需要将刚才定义的 alias 表头一并写入
        writer.write(dataList, true);

        // --- 5. 表头分区上色与换行处理 ---
        Workbook workbook = writer.getWorkbook();

        // --- 0. 清除 Hutool 默认的表头底色 ---
        CellStyle defaultHeadStyle = writer.getStyleSet().getHeadCellStyle();
        defaultHeadStyle.setFillForegroundColor(IndexedColors.WHITE.getIndex());
        defaultHeadStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // 5.1 轨道控制计划区样式 (例如使用柔和的浅绿色 #E2EFDA)
        XSSFCellStyle planStyle = (XSSFCellStyle) workbook.createCellStyle();
        planStyle.cloneStyleFrom(defaultHeadStyle);
        planStyle.setFillForegroundColor(getHexColor("#92d050"));
        planStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // 5.2 轨道控制效果评估区样式 (例如使用柔和的浅黄色 #FFF2CC)
        XSSFCellStyle evalStyle = (XSSFCellStyle) workbook.createCellStyle();
        evalStyle.cloneStyleFrom(defaultHeadStyle);
        evalStyle.setFillForegroundColor(getHexColor("#ffff00"));
        evalStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        for (int col = 0; col <= 12; col++) {
            writer.setStyle(planStyle, col, 1);
        }
        for (int col = 13; col <= 16; col++) {
            writer.setStyle(evalStyle, col, 1);
        }

        // 5.2 【新增】针对“精度评估”长表头的换行与居中样式
        CellStyle wrapHeaderStyle = workbook.createCellStyle();
        wrapHeaderStyle.cloneStyleFrom(defaultHeadStyle); // 继承白底黑字与边框
        wrapHeaderStyle.setWrapText(true); // 开启自动换行
        wrapHeaderStyle.setAlignment(HorizontalAlignment.CENTER); // 水平居中
        wrapHeaderStyle.setVerticalAlignment(VerticalAlignment.CENTER); // 垂直居中

        // 将换行样式赋给第3行（索引2）、第17列（索引16）
        writer.setStyle(wrapHeaderStyle, 16, 2);

        for (int i = 0; i < dataList.size(); i++) {
            writer.setStyle(wrapHeaderStyle, 5, 3 + i);
            writer.setStyle(wrapHeaderStyle, 6, 3 + i);
        }

        // 【新增】单独撑大第3行（表头行）的高度，确保换行后的括号内容完全可见
        writer.setRowHeight(2, 60);

        // --- 7. 绝对定制列宽矩阵 ---
        // --- 7. 【核心调整】：更新后的绝对列宽矩阵 (+15) ---
        int[] columnWidths = {
                5,  // 0: 序号 (保持不变)
                10, // 1: norad编号 (保持不变)
                20, // 2: 航天器名称 (原15 + 15)
                18, // 3: 控制类型 (原14 + 15)
                10, // 4: 控制等级 (保持不变)
                37, // 5: 点火时刻（BJT） (原42 + 15)
                37, // 6: 熄火时刻（BJT） (原42 + 15)
                18, // 7: 累计点火次数 (原10 + 15)
                18, // 8: 累计点火时长（s） (原20)
                15, // 9: 轨控指标 (原10 + 15)
                33, // 10: 控前定轨时刻T1 (原20)
                20, // 11: 理论控制量（M） (原14 + 15)
                20, // 12: 理论燃料消耗（kg） (原14 + 15)
                10, // 13: 实际控制量 (保持不变)
                20, // 14: 实际燃料消耗（kg） (原16 + 15)
                20, // 15: 控后定轨时刻T2 (保持不变)
                35  // 16: 控后24小时星历精度评估 (保持不变)
        };

        for (int i = 0; i < columnWidths.length; i++) {
            writer.setColumnWidth(i, columnWidths[i]);
        }
        // 关闭并输出
        writer.close();
    }

    /**
     * 辅助方法：将 "#RRGGBB" 格式的 16进制颜色字符串转换为 POI 支持的 XSSFColor
     */
    private static XSSFColor getHexColor(String hexCode) {
        java.awt.Color awtColor = java.awt.Color.decode(hexCode);
        // 针对 POI 5.2.x 版本的标准写法
        return new XSSFColor(awtColor, new DefaultIndexedColorMap());
    }

    /**
     * 算法计算结果数据结构 (对应表 13 输出部分)
     */
    @Data
    public static class CalculationResult {
        private LocalDateTime satelliteAt;     // 本星标称轨道平根-历元 (Ept_r)
        private BAlnesMeanOrbit elements;  // 本星标称轨道平根 (O_TODref)

        private double lambdaTODref;     // 本星标称轨道纬度幅角 (λ_TODref)

        private double deltaA;           // 本星当前轨道-对标称轨道半长轴差 (Δa)
        private double deltaRAAN;        // 本星当前轨道-对标称轨道升交点赤经差 (ΔΩ)
        private double deltaArgOfLat;      // 本星当前轨道-对标称轨道相位差 (Δλ)
    }


    public static void calcOrbitControlPlan( OrbitControllerConditionDTO orbitControllerConditionDTO ,boolean calcStartFlag,Integer autoPlanDur,double calcTarAm) {
        BAlnesMeanOrbit localOrbit = orbitControllerConditionDTO.getLocalOrbit(), basicOrbit = orbitControllerConditionDTO.getBasicOrbit();
        double deltaRAANRef = orbitControllerConditionDTO.getCtlDeployDTO().getDeltaRAANRef()
                , deltaArgOfLatRef = orbitControllerConditionDTO.getCtlDeployDTO().getDeltaArgOfLatRef();
        OrbitControlPlanConfig planConfig = orbitControllerConditionDTO.getCtlDeployDTO().getPlanControlConfig();
        // —— 前文步骤 1~2：标称轨道计算 ——
        // 将当前时刻轨道平根与标称平根统一到 TOD 意义下的输出（见 calculateNominalOrbit）
        CalculationResult calcResult = calculateNominalOrbit(localOrbit, basicOrbit, deltaRAANRef, deltaArgOfLatRef);
        orbitControllerConditionDTO.setCalculationResult(calcResult);

        // —— 步骤 1~2：标称轨道与总待升轨半长轴量 Δā_m（m）——
        BAlnesMeanOrbit refOrbital = calcResult.getElements();

        // 【单位转换】轨道根数半长轴从 km 转换为 m
        double aM = localOrbit.getSemiMajorAxisM();                         // km -> m：当前轨道半长轴
        double aRefM = refOrbital.getSemiMajorAxisM();                     // km -> m：标称轨道半长轴
        double tgtSmaBiasM = planConfig.getTgtSmaBiasM();                           // m：升轨目标对标称半长轴的附加偏置 Δā_b
        // 式(16) 待升轨量：Δā_m = ā_TODref + Δā_b - ā_TOD
        double deltaBarAmM = aRefM + tgtSmaBiasM - aM - calcTarAm;                              // m：待升轨量
        if(deltaBarAmM < 0){
            deltaBarAmM = calcTarAm;
        }
        if (calcStartFlag) {
            boolean  useRaanRule =  orbitControllerConditionDTO.getCtlDeployDTO().getPlanControlConfig().isUseRaanRule();
            // 升轨时机计算（内部使用 m 单位统一计算）
            FUREQ9_OrbitRaiseTimeResult fureq9_orbitRaiseTimeResult = calcAscWindow(localOrbit, calcResult, planConfig, deltaBarAmM,useRaanRule);
            if (planConfig.getDepStage().isAscent()){
                if (!fureq9_orbitRaiseTimeResult.isAscensionStartFlag()) {
                    //不启动
                    throw new MarkDataException(String.format("【%s】不启动，预估启动时间为：%s",planConfig.getDepStage().getDesc(),
                            LocalDateTimeUtil.formatNormal(fureq9_orbitRaiseTimeResult.getManeuverStartTime())));
                }
            }else{
                //不启动
                if (!fureq9_orbitRaiseTimeResult.isAscensionStartFlag()) {
                    //不启动
                    throw new MarkDataException(String.format("【%s】不启动",planConfig.getDepStage().getDesc()));
                }
                calcFUREQ13(orbitControllerConditionDTO, autoPlanDur, localOrbit, planConfig, deltaBarAmM, refOrbital,fureq9_orbitRaiseTimeResult);
            }
        }
        if (planConfig.getDepStage().isAscent()) {
            calcFUREQ13(orbitControllerConditionDTO, autoPlanDur, localOrbit, planConfig, deltaBarAmM, refOrbital,new FUREQ9_OrbitRaiseTimeResult());
        }
    }

    private static void calcFUREQ13(OrbitControllerConditionDTO orbitControllerConditionDTO
            , Integer autoPlanDur, BAlnesMeanOrbit localOrbit, OrbitControlPlanConfig planConfig
            , double deltaBarAmM, BAlnesMeanOrbit refOrbital,FUREQ9_OrbitRaiseTimeResult fureq9_orbitRaiseTimeResult) {
        BStation station = SpringUtil.getBean(IBTelemetryPlanService.class).getStation(orbitControllerConditionDTO.getCtlDeployDTO().getStationId());
        orbitControllerConditionDTO.getCtlDeployDTO().setFactoryParameters(SpringUtil.getBean(IBSatelliteService.class).getSatelliteExpInfo(localOrbit.getSatelliteId()).getFactoryParameters());
        LocalDateTime now = localOrbit.getSatelliteAt(), endTime = now.plusDays(autoPlanDur);
        List<StationVisibilityResult> stationVisibilityResults =
                new MeanOrbitStationVisibilityAnalysisUtil().analysisStationByMeanOrbit(localOrbit, station
                        , now, endTime);
        stationVisibilityResults.forEach(StationVisibilityResult::printMsg);
        StationVisibilityResult firstResult = stationVisibilityResults.getFirst();
        LocalDateTime cmdUploadTime = firstResult.getEndTime();

        FUREQ13_InputDTO fureq13InputDTO =
                new FUREQ13_InputDTO(localOrbit, planConfig, orbitControllerConditionDTO.getCtlDeployDTO().getOrbitControlConfig(),
                        orbitControllerConditionDTO.getCtlDeployDTO().getFactoryParameters(), now, cmdUploadTime);
        fureq13InputDTO.setFureq9_orbitRaiseTimeResult(fureq9_orbitRaiseTimeResult);
        fureq13InputDTO.setDeltaAm(deltaBarAmM);
        fureq13InputDTO.setRefOrbit(refOrbital);
        FUREQ13_OrbitControlResultDTO resultDTO = OrbitControlIgnitionCalculator.calculate(fureq13InputDTO);
        orbitControllerConditionDTO.setFureq13OrbitControlResult(resultDTO);
    }



    private static double cosDeg(double val) {
        return Math.cos(Math.toRadians(val));
    }

    public static LocalDateTime maxTime(LocalDateTime t1, LocalDateTime t2) {
        return t1.isAfter(t2) ? t1 : t2     ;
    }

    public static double dot_lambda(double a, double inc, double T) {
        return 360 / T * (1 + 1.5 * OrbitUtil.J2 * Math.pow(RE_M / a, 2) * (4 * Math.pow(cosDeg(inc), 2) - 1));
    }


    /**
     * 计算升轨时机窗口（FUREQ9：式(17)~(25) 及步骤 12~14 升轨开始时刻估计）。
     * <p>
     * 【单位约定】所有半长轴参数统一使用米（m），与文档表14单位一致。
     * </p>
     *
     * @param localOrbit          当前星平均根数（TOD）
     * @param calcResult          卫星标称轨道计算结果
     * @param deltaBarAmM          升轨量
     * @param planConfig          轨控配置
     * @return 窗口与机动时刻等中间量
     */
    public static FUREQ9_OrbitRaiseTimeResult calcAscWindow(
            BAlnesMeanOrbit localOrbit,
            CalculationResult calcResult, OrbitControlPlanConfig planConfig,
            double deltaBarAmM,boolean  useRaanRule
    ) {
        // 【统一单位为米 m】与文档表14单位一致
        double dRAAN0 = calcResult.getDeltaRAAN();                 // deg：允许的最大升交点经度到达偏差 ΔΩ̄_err_max

        // —— 步骤 1~2：标称轨道与总待升轨半长轴量 Δā_m（m）——
        BAlnesMeanOrbit refOrbital = calcResult.getElements();
        FUREQ9_OrbitRaiseTimeResult out = new FUREQ9_OrbitRaiseTimeResult();
        out.setDeltaBarAmM(deltaBarAmM);

        double aRef = refOrbital.getSemiMajorAxisM();
        double eRef = refOrbital.getEccentricity();
        double incRef = refOrbital.getInclination();
        log.info("  a_ref = {}, e_ref = {}, inc_ref = {}", aRef, eRef, incRef);
        double TRef = calculateOrbitPeriodM(aRef);

        double a0 = localOrbit.getSemiMajorAxisM();
        double e0 = localOrbit.getEccentricity();
        double inc0 = localOrbit.getInclination();
        log.info("  a = {}, e = {}, inc = {}", a0, e0, inc0);
        double T0 = calculateOrbitPeriodM(a0);
        double da = deltaBarAmM;
        double daOc = planConfig.getBatPlanRaiseM();    // m：单批控制周期内计划升轨半长轴增量 Δā_oc
        double TOc = planConfig.getBatRaiseCycD();
        double tm = da / daOc * TOc; // s：单批升轨控制周期 T_oc


        LocalDateTime ts = localOrbit.getSatelliteAt();
        LocalDateTime tm0 =null;
        LocalDateTime tmf = null;
        if( DeployStageEnum.ASCENT.equals(planConfig.getDepStage())){
            double dotRAAN0 = -1.5 * 360.0 * J2 / T0 * Math.pow(RE_M / a0, 2) * Math.cos(Math.toRadians(inc0));
            double dotRAANRef = -1.5 * 360.0 * J2 / TRef * Math.pow(RE_M / aRef, 2) * Math.cos(Math.toRadians(incRef));
            double ddotRAAN = dotRAAN0 - dotRAANRef;
            double B = -1.5 * J2 * RE_M * RE_M;
            log.info("  B = {}", B);
            double term1 = -0.4 * B * Math.cos(Math.toRadians(inc0)) / Math.pow(1 - e0 * e0, 2)
                    * tm / (aRef - a0)
                    * (Math.sqrt(MU / Math.pow(aRef, 5)) - Math.sqrt(MU / Math.pow(a0, 5)));
            double term2 = -B * Math.cos(Math.toRadians(incRef)) / Math.pow(1 - eRef * eRef, 2)
                    * Math.sqrt(MU / Math.pow(aRef, 7)) * tm;
            double dRAANRad = term1 + term2;
            double dRAAN = dRAANRad / Math.PI * 180.0;
            double dRAANErr = ((dRAAN0 + dRAAN) % 360.0 + 360.0) % 360.0;
            out.setDeltaOmegaErrDeg(dRAANErr);
            double RAANerrMax = planConfig.getRelRaanTolDeg();
            boolean flag = useRaanRule ? dRAANErr < RAANerrMax :true;
            if (flag) {
                out.setAscensionStartFlag(true);
                tm0 = ts;
                tmf = plusSecondsLocalDateTime(ts, tm);
            } else {
                double dt = (RAANerrMax - dRAAN0 - dRAAN) / ddotRAAN;
                tm0 = plusSecondsLocalDateTime(ts, dt);
                tmf = plusSecondsLocalDateTime(tm0, tm);
            }
        }else{
            double A = 1.5 * J2 * RE_M * RE_M;
            double dum_rad =
                    -2 * tm / (aRef - a0) * (Math.sqrt(MU / aRef) - Math.sqrt(MU / a0))
                            -0.4 * A * tm / (aRef - a0) * (Math.sqrt(MU / Math.pow(aRef, 5)) - Math.sqrt(MU / Math.pow(a0, 5)))
                            * (4 * Math.pow(cosDeg(inc0), 2) - 1)
                            -Math.sqrt(MU / Math.pow(aRef, 3))
                            * (1 + A / Math.pow(aRef, 2) * (4 * Math.pow(cosDeg(incRef), 2) - 1))
                            * tm;
            double dum = dum_rad / Math.PI * 180;
            //相位精控
            // 计算当前相对相位
            double duRaw = localOrbit.getArgOfLat() - refOrbital.getArgOfLat();
            double dub = planConfig.getRaiseTgtPhBiasDeg();
            // 归一化到 (-360, 0]（与 MATLAB mod(du0-dub,360)-360 保持一致）
            double du = OrbitUtil.normalDeg(duRaw - dub) - 360.0;
            // du_err 使用归一化后的 du + dum，与 MATLAB sec_4_1_14 保持一致
            // MATLAB: du_err = du + dum，其中 du 已归一化到 (-360,0]
            double du_err = du + dum;
            out.setDeltaLambdaErrDeg(du_err);
            // 计算相对相位变化率
            double dot_u0 = dot_lambda(a0, inc0, T0);     // deg/s
            double dot_uref = dot_lambda(aRef, incRef, TRef);
            double ddot_u = dot_u0 - dot_uref;
            double tpc = du / (-ddot_u) - tm / 2;
            double tpcDay = tpc / 24/60/60;
            log.info("  [相位精控] u_local={}, u_ref={}, du_raw={}, dub={}, du={}, dot_u0={}, dot_uref={}, ddot_u={}, tm={}s, tpc={}s, tpcDay={}",
                    localOrbit.getArgOfLat(), refOrbital.getArgOfLat(),
                    duRaw, dub, du, dot_u0, dot_uref, ddot_u, tm, tpc, tpcDay);
            if (tpcDay > 0 && tpcDay < 2) {
                // 自然收敛：相位将在 0~2 天内归零，按 tpc 时刻启动
                out.setAscensionStartFlag(true);
                tm0 = plusSecondsLocalDateTime(ts, tpc);
                tmf = plusSecondsLocalDateTime(tm0, tm);
            } else if (duRaw * ddot_u >= 0 && Math.abs(ddot_u) > 1e-12) {
                // 相位发散（du_raw 与 ddot_u 同号）：自然漂移使相位远离目标
                // 升轨后半长轴增大，漂移率反转，相位将收敛
                // 计算升轨后漂移率，评估收敛可行性
                double aAfter = a0 + deltaBarAmM;
                double TAfter = calculateOrbitPeriodM(aAfter);
                double dot_u_after = dot_lambda(aAfter, inc0, TAfter);
                double ddot_u_after = dot_u_after - dot_uref;
                double tpcAfter = Math.abs(duRaw) / Math.max(Math.abs(ddot_u_after), 1e-12);
                double tpcAfterDay = tpcAfter / 86400.0;
                log.info("  [相位精控-发散] aAfter={}, dot_u_after={}, ddot_u_after={}, tpcAfter={}s, tpcAfterDay={}",
                        aAfter, dot_u_after, ddot_u_after, tpcAfter, tpcAfterDay);
                if (tpcAfterDay < 2) {
                    out.setDivergenceStart(true);
                    log.info("  [相位精控-发散] divergenceStart=true, du_raw={}, du(归一化)={}, dum={}, du_err(归一化+dum)={}", duRaw, du, dum, du_err);
                    out.setAscensionStartFlag(true);
                    tm0 = ts;
                    tmf = plusSecondsLocalDateTime(ts, tm);
                }
            }
        }
        out.setManeuverStartTime(tm0);
        out.setManeuverEndTime(tmf);
        return out;
    }

    /**
     * 根据半长轴（米）计算轨道周期
     * 公式: T = 2π * sqrt(a³ / μ)
     *
     * @param semiMajorAxisM 半长轴，单位 m
     * @return 轨道周期，单位 s
     */
    public static double calculateOrbitPeriodM(double semiMajorAxisM) {
        return 2.0 * Math.PI * Math.sqrt(Math.pow(semiMajorAxisM, 3) / OrbitUtil.EARTH_MU);
    }

    /**
     * 在当前 {@link LocalDateTime} 上增加秒（支持小数秒）。
     */
    private static LocalDateTime plusSecondsLocalDateTime(LocalDateTime base, double seconds) {
        return base.plusSeconds((long) seconds);
    }


    /**
     * 卫星标称轨道计算  deltaRAANRef和deltaLambdaRef 从配置里面读取
     */
    public static CalculationResult calculateNominalOrbit(
            BAlnesMeanOrbit localOrbit,
            BAlnesMeanOrbit basicOrbit,
            double deltaRAANRef,
            double deltaArgOfLatRef) {
        OrbitalElements orbitalElements = SatelliteFormationUtil.todPropagator(basicOrbit, AbsoluteDateUtil.utc8ToAbsoluteDate(localOrbit.getSatelliteAt()));
        log.info("{} 基准星外推 至 【{}】", CacheManager.getSatellite(basicOrbit.getSatelliteId()).getCnName(), localOrbit.getSatelliteAt());
        BAlnesMeanOrbit propagatorBasicOrbit = orbitalElements.transEty();
        return calculateNominalOrbitIng(localOrbit, propagatorBasicOrbit, deltaRAANRef, deltaArgOfLatRef);
    }


    /**
     * 卫星标称轨道计算  deltaRAANRef和deltaLambdaRef 从配置里面读取
     */
    public static CalculationResult calculateNominalOrbitIng(
            BAlnesMeanOrbit localOrbit,
            BAlnesMeanOrbit basicOrbit,
            double deltaRAANRef,
            double deltaArgOfLatRef) {
        CalculationResult result = new CalculationResult();
        BAlnesMeanOrbit calcOrbital = new BAlnesMeanOrbit();
        result.setElements(calcOrbital);

        // 输出序号7: 历元保持一致
        result.setSatelliteAt(localOrbit.getSatelliteAt());

        // 1) 轨道半长轴
        // 公式 (3): a_TODref = a_TODst
        calcOrbital.setSemiMajorAxis(basicOrbit.getSemiMajorAxis());
        // 公式 (4): Δa = a_TOD - a_TODref
        result.setDeltaA(localOrbit.getSemiMajorAxisM() - calcOrbital.getSemiMajorAxisM());

        // 2) 轨道偏心率
        // 公式 (5): e_TODref = min(0.005, e_TODst, e_TOD)
        calcOrbital.setEccentricity(Math.min(0.005, Math.min(basicOrbit.getEccentricity(), localOrbit.getEccentricity())));

        // 3) 轨道倾角
        // 公式 (6): i_TODref = i_TOD
        calcOrbital.setInclination(localOrbit.getInclination());

        // 4) 升交点赤经
        // 公式 (7): Ω_TODref = mod(Ω_TODst + ΔΩ_ref, 2π)

        calcOrbital.setRightAscensionOfAscendingNode(OrbitUtil.modDeg(basicOrbit.getRightAscensionOfAscendingNode() + deltaRAANRef));

        // 公式 (8): ΔΩ = Ω_TOD - Ω_TODref
        result.setDeltaRAAN(localOrbit.getRightAscensionOfAscendingNode() - calcOrbital.getRightAscensionOfAscendingNode());

        // 5) 纬度幅角
        // 公式 (9): λ_TODref = mod(λ_TODst + Δλ_ref, 2π)
        calcOrbital.setArgOfLat(OrbitUtil.modDeg(basicOrbit.getArgOfLat() + deltaArgOfLatRef));

        // 公式 (10): Δλ = λ_TOD - λ_TODref
        result.setDeltaArgOfLat(localOrbit.getArgOfLat() - calcOrbital.getArgOfLat());

        result.setLambdaTODref(calcOrbital.getArgOfLat());

        // 6) 近地点幅角
        // 公式 (11): ω_TODref = ω_TODst
        calcOrbital.setArgumentOfPerigee(basicOrbit.getArgumentOfPerigee());

        // 7) 平近点角
        // 公式 (12): M_TODref = mod(λ_TODref - ω_TODref, 2π)
        calcOrbital.setMeanAnomaly(OrbitUtil.normalDeg(calcOrbital.getArgOfLat() - calcOrbital.getArgumentOfPerigee()));
        return result;
    }


    /**
     * TOD平根数 → J2000平根数
     * 将TOD平根数转为瞬时PV → 坐标变换到J2000 → 再提取平根
     *
     * @param todElements TOD坐标系下布劳威尔平根数
     * @param date 历元UTC时间字符串
     * @return J2000坐标系下平根数
     */
    public static OrbitalElements todToJ2000(OrbitalElements todElements, AbsoluteDate date) {

        Frame tod = FramesFactory.getTOD(IERSConventions.IERS_2010, true);
        Frame eme2000 = FramesFactory.getEME2000();

        // TOD平根 → TOD下开普勒瞬时轨道位置速度
        KeplerianOrbit todOrbit = new KeplerianOrbit(
                todElements.getSemiMajorAxis() * 1000,
                todElements.getEccentricity(),
                Math.toRadians(todElements.getInclination()),
                Math.toRadians(todElements.getArgumentOfPerigee()),
                Math.toRadians(todElements.getRightAscensionOfAscendingNode()),
                Math.toRadians(todElements.getMeanAnomaly()),
                PositionAngleType.MEAN,
                tod, date, Constants.IERS2010_EARTH_MU
        );
        PVCoordinates pvTod = todOrbit.getPVCoordinates();
        // TOD → J2000
        Transform transform = tod.getTransformTo(eme2000, date);
        TimeStampedPVCoordinates pvJ2000 = transform.transformPVCoordinates(
                new TimeStampedPVCoordinates(date, pvTod));

        // J2000下提取开普勒根数
        KeplerianOrbit j2000Orbit = new KeplerianOrbit(
                pvJ2000, eme2000, date, Constants.IERS2010_EARTH_MU);

        return OrbitUtil.transOrbitElements(j2000Orbit);
    }


    /**
     * 根据半长轴计算轨道周期
     * 公式: T = 2 * pi * sqrt(a^3 / mu)
     *
     * @param semiMajorAxisKm 半长轴，单位 km
     * @return 轨道周期，单位 s
     */
    public static double calculateOrbitPeriod(double semiMajorAxisKm) {
        // km 转 m
        double aMeters = semiMajorAxisKm * 1000.0;
        // 开普勒第三定律
        return calculateOrbitPeriodM(aMeters);
    }


    /**
     * GNSS数据转 Brouwer-Lyddane Mean Short 六根数
     *
     *  gnssData UTC时间字符串，格式 "yyyy-MM-dd HH:mm:ss"
     *  x     ECEF X位置 (m)
     *  y     ECEF Y位置 (m)
     *  z     ECEF Z位置 (m)
     *  vx    ECEF X速度 (m/s)
     *  vy    ECEF Y速度 (m/s)
     *  vz    ECEF Z速度 (m/s)
     * @return 六根数数组: [a(km), e, i(deg), RAAN(deg), omega(deg), M(deg)]
     */
    public static OrbitalElements gnssToMeanElements(SatelliteGnssData gnssData) {
        AbsoluteDate date = AbsoluteDateUtil.utc8ToAbsoluteDate(gnssData.getTime());

        // 1) 参考系：ITRF -> EME2000（更贴近STK的J2000）
        Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        Frame tod = FramesFactory.getTOD(IERSConventions.IERS_2010, true);

        // 2) 构造ECEF下PV
        PVCoordinates pvItrf = new PVCoordinates(
                new Vector3D(gnssData.getRx(), gnssData.getRy(), gnssData.getRz()),
                new Vector3D(gnssData.getVx(), gnssData.getVy(), gnssData.getVz())
        );

        // 3) 转到EME2000惯性系
        Transform transform = itrf.getTransformTo(tod, date);
        TimeStampedPVCoordinates pvEme2000 = transform.transformPVCoordinates(
                new TimeStampedPVCoordinates(date, pvItrf)
        );

        // 4) 构造瞬时轨道
        CartesianOrbit oscOrbit = new CartesianOrbit(
                pvEme2000,
                tod,
                date,
                Constants.WGS84_EARTH_MU
        );
        // 5) 瞬时状态
        double mass = 1000.0;
        SpacecraftState oscState = new SpacecraftState(oscOrbit, mass);

        // 6) DSST 力模型（和你的Python一致，只加 zonal 到 2,0）
        UnnormalizedSphericalHarmonicsProvider provider =
                GravityFieldFactory.getUnnormalizedProvider(2, 0);

        List<DSSTForceModel> forces = new ArrayList<>();
        forces.add(new DSSTZonal(provider));

        // 7) 计算 mean state
        SpacecraftState meanState = DSSTPropagator.computeMeanState(
                oscState,
                new FrameAlignedProvider(tod),
                forces
        );
        // 8) 转为 Keplerian 六根数
        KeplerianOrbit meanKep = new KeplerianOrbit(meanState.getOrbit());
        return OrbitUtil.transOrbitElements(meanKep);
    }


    /**
     *
     * @param gnssDataList
     * @return
     */
    public static OrbitalElements getMeanElements(List<SatelliteGnssData> gnssDataList) {
        List<OrbitalElements> orbitalElementsList = gnssDataList.stream().map(SatelliteFormationUtil::gnssToMeanElements).toList();
        OrbitalElements avgOrbitalElements = new OrbitalElements();
        if (orbitalElementsList.isEmpty()) {
            return avgOrbitalElements;
        }
        double sumSemiMajorAxis = 0.0;
        double sumEccentricity = 0.0;
        double sumInclination = 0.0;
//        double sumArgumentOfPerigee = 0.0;
        for (OrbitalElements orbitalElements : orbitalElementsList) {
            sumSemiMajorAxis += orbitalElements.getSemiMajorAxis();
            sumEccentricity += orbitalElements.getEccentricity();
            sumInclination += orbitalElements.getInclination();
//            sumArgumentOfPerigee += orbitalElements.getArgumentOfPerigee();
        }
        int size = orbitalElementsList.size();
        avgOrbitalElements.setSemiMajorAxis(sumSemiMajorAxis / size);
        avgOrbitalElements.setEccentricity(sumEccentricity / size);
        avgOrbitalElements.setInclination(sumInclination / size);
//        avgOrbitalElements.setArgumentOfPerigee(sumArgumentOfPerigee / size);
        avgOrbitalElements.setArgumentOfPerigee(orbitalElementsList.getLast().getArgumentOfPerigee());
        avgOrbitalElements.setMeanAnomaly(orbitalElementsList.getLast().getMeanAnomaly());
        avgOrbitalElements.setRightAscensionOfAscendingNode(orbitalElementsList.getLast().getRightAscensionOfAscendingNode())
        ;
        return avgOrbitalElements;
    }


    public static OrbitalElements todPropagator(BAlnesMeanOrbit alnesOrbitParam, AbsoluteDate targetDate) {

        double a = alnesOrbitParam.getSemiMajorAxis() * 1000;
        double e = alnesOrbitParam.getEccentricity();
        double i = Math.toRadians(alnesOrbitParam.getInclination());
        double raan = Math.toRadians(alnesOrbitParam.getRightAscensionOfAscendingNode());
        double aop = Math.toRadians(alnesOrbitParam.getArgumentOfPerigee());
        double M = Math.toRadians(alnesOrbitParam.getMeanAnomaly());

        AbsoluteDate initialDate = AbsoluteDateUtil.utc8ToAbsoluteDate(alnesOrbitParam.getSatelliteAt());
        double mu = Constants.IERS2010_EARTH_MU;

        // ===== 3. 参考系: TOD =====
        Frame tod = FramesFactory.getTOD(IERSConventions.IERS_2010, true);
        AttitudeProvider attitudeProvider = new FrameAlignedProvider(tod);

        // ===== 4. 构造初始轨道 =====
        Orbit initialOrbit = new KeplerianOrbit(
                a, e, i, aop, raan, M,
                PositionAngleType.MEAN,
                tod,
                initialDate,
                mu
        );

        // ===== 5. 创建 DSST 传播器 =====
        // PropagationType.MEAN: 输入/输出都是平根
        DormandPrince853Integrator integrator =
                new DormandPrince853Integrator(1e-3, 1000.0, 1e-10, 1e-10);

        DSSTPropagator propagator =
                new DSSTPropagator(integrator, PropagationType.MEAN, attitudeProvider);

        // ===== 6. 添加摄动力模型（关键！没有这些就是纯二体外推） =====
        // 地球非球形引力 — 带谐项 (J2, J3, J4...)
        UnnormalizedSphericalHarmonicsProvider gravityProvider =
                GravityFieldFactory.getUnnormalizedProvider(8, 8);

        // DSSTZonal: maxDegreeJ2Squared=4, maxDegreeJ2=8, maxEccPow=4
        propagator.addForceModel(new DSSTZonal(gravityProvider, 4, 3, 4));

        // 地球非球形引力 — 田谐项 (对短弧影响较小，可选)
        Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        propagator.addForceModel(new DSSTTesseral(
                itrf,
                Constants.WGS84_EARTH_ANGULAR_VELOCITY,
                gravityProvider,
                8, 8,    // maxDegreeTesseral, maxOrderTesseral
                4, 8,    // maxEccPowTesseral, maxFrequencyShort
                8, 8,    // maxDegreeMdailyTesseral, maxOrderMdailyTesseral
                4        // maxEccPowMdailyTesseral
        ));

        // 第三体引力 — 太阳、月球
        propagator.addForceModel(new DSSTThirdBody(CelestialBodyFactory.getSun(), mu));
        propagator.addForceModel(new DSSTThirdBody(CelestialBodyFactory.getMoon(), mu));

        // ===== 7. 设置初始状态 =====
        // 关键: 第二个参数 PropagationType.MEAN 表示输入的是平根数
        SpacecraftState initialState = new SpacecraftState(initialOrbit);
        propagator.setInitialState(initialState, PropagationType.MEAN);

        // ===== 8. 执行外推 =====
        SpacecraftState finalState = propagator.propagate(targetDate);
        KeplerianOrbit finalOrbit = new KeplerianOrbit(finalState.getOrbit());
        return OrbitUtil.transOrbitElements(finalOrbit);
    }


    public static void main(String[] args) {
//        // --- 4. 生成数据并写入 ---
//        List<OrbitListenExcelData> dtoList = new ArrayList<>();
//        for (int i = 1; i <= 5; i++) {
//            OrbitListenExcelData dto = new OrbitListenExcelData();
//            // 填充计划部分 (Mock 数据)
//            dto.setSeq(i);
//            dto.setNoradId("62584");
//            dto.setSpacecraftName("微厘空间组网卫星");
//            dto.setControlType("低轨工作轨道维持");
//            dto.setControlLevel("一般");
//            dto.setIgnitionTime(String.format("2026年01月13日03时0%d分19.000秒;\n2026年01月13日04时48分29.000秒", i));
//            dto.setFlameoutTime(String.format("2026年01月13日03时4%d分19.000秒;\n2026年01月13日05时28分29.000秒", i));
//            dto.setAccumulatedIgnitions(70 + i);
//            dto.setAccumulatedDuration(168000 + (i * 120));
//            dto.setControlTarget("半长轴");
//            dto.setPreControlOrbitTime("2026年01月11日22时58分41.000秒");
//            dto.setTheoreticalControlAmount(String.format("%.2f", 15935.04 + i * 5));
//            dto.setTheoreticalFuelConsumption(String.format("%.4f", 0.1339 + i * 0.01));
//
//            // 评估部分留空
//            dto.setActualControlAmount("");
//            dto.setActualFuelConsumption("");
//            dto.setPostControlOrbitTime("");
//            dtoList.add(dto);
//        }
//        orbitListenExcel("微厘空间组网卫星轨道控制活动监管记录表_修复版.xlsx", dtoList);

        SatelliteGnssData gnssData = new SatelliteGnssData();
        gnssData.setRx(-2606235.076);
        gnssData.setRy(3651009.14);
        gnssData.setRz(5394618.771);

        gnssData.setVx(-6730.824654);
        gnssData.setVy(-1656.762715);
        gnssData.setVz(-2108.77704);

//        gnssData.setRx(-5221149);
//        gnssData.setRy(4446437.5000);
//        gnssData.setRz(2630276.7500);
//
//        gnssData.setVx(-4196.3799);
//        gnssData.setVy(-1713.5299);
//        gnssData.setVz(-5425.3999);

//        gnssData.setTime(LocalDateTimeUtil.parse("2026-04-09 08:08:09", DatePattern.NORM_DATETIME_PATTERN));
        gnssData.setTime(LocalDateTimeUtil.parse("2026-04-22 11:24:01", DatePattern.NORM_DATETIME_PATTERN));
        LocalDateTime startTime = LocalDateTimeUtil.parse("2026-04-09 11:24:01", DatePattern.NORM_DATETIME_PATTERN);
        LocalDateTime endTime = LocalDateTimeUtil.parse("2026-04-10 21:24:01", DatePattern.NORM_DATETIME_PATTERN);

        System.out.println("当前轨道时间：" + gnssData.getTime());
        log.info("计算时间 %s ~ %s%n", startTime, endTime);

        OrekitUtil.init();
        OrbitalElements alnesOrbitParam = gnssToMeanElements(gnssData);
        alnesOrbitParam.printElements();


        MeanOrbitStationVisibilityAnalysisUtil analysisUtil = new MeanOrbitStationVisibilityAnalysisUtil();

        BAlnesMeanOrbit alnesMeanOrbit = alnesOrbitParam.transEty();
        alnesMeanOrbit.setSatelliteAt(gnssData.getTime());
        BStation station = new BStation();
        station.setId(1L);
        station.setName("未来导航济南");
        station.setMinElevation(3.0);
        station.setMaxElevation(90.0);
        station.setLatitude(36.62);
        station.setLongitude(117.33);
        station.setAltitude(290.0);

//        List<StationVisibilityResult> stationVisibilityResults =   analysisUtil.analysisStationByMeanOrbit(alnesMeanOrbit,station,startTime,endTime);
//        stationVisibilityResults.forEach(item->{
//            System.out.println(item.toString());
//        });

        List<OrbitControlIgnitionCalculator.EclipseCycle> eclipseCycles = OrbitControlIgnitionCalculator.calculateEclipseCyclesFromOrbit(alnesMeanOrbit, AbsoluteDateUtil.utc8ToAbsoluteDate(startTime), AbsoluteDateUtil.utc8ToAbsoluteDate(endTime));
        for (OrbitControlIgnitionCalculator.EclipseCycle eclipseCycle : eclipseCycles) {
            System.out.println(eclipseCycle.toString());
        }

//         // 2. 时间设置 (将 BJT 减去 8 小时转为 UTC)
//        TimeScale utc = TimeScalesFactory.getUTC();
//        AbsoluteDate initialDate = AbsoluteDateUtil.utc8ToAbsoluteDate(gnssData.getTime());
//        AbsoluteDate targetDate =  AbsoluteDateUtil.utc8ToAbsoluteDate(dateTime);
//
//        // 4. 初始平根 (Mean Elements) - 从截图中读取
//        double a = alnesOrbitParam.getSemiMajorAxis() * 1000;
//        double e = alnesOrbitParam.getEccentricity();
//        double i = FastMath.toRadians(alnesOrbitParam.getInclination());
//        double raan = FastMath.toRadians(alnesOrbitParam.getRightAscensionOfAscendingNode());
//        double aop = FastMath.toRadians(alnesOrbitParam.getArgumentOfPerigee());
//        double M = FastMath.toRadians(alnesOrbitParam.getMeanAnomaly());
//        double mu = Constants.IERS2010_EARTH_MU;
//
//
//        // ===== 3. 参考系: TOD =====
//        Frame tod = FramesFactory.getTOD(IERSConventions.IERS_2010, true);
//        AttitudeProvider attitudeProvider = new FrameAlignedProvider(tod);
//
//        // ===== 4. 构造初始轨道 =====
//        Orbit initialOrbit = new KeplerianOrbit(
//                a, e, i, aop, raan, M,
//                PositionAngleType.MEAN,
//                tod,
//                initialDate,
//                mu
//        );
//
//        // ===== 5. 创建 DSST 传播器 =====
//        // PropagationType.MEAN: 输入/输出都是平根
//        DormandPrince853Integrator integrator =
//                new DormandPrince853Integrator(1e-3, 1000.0, 1e-10, 1e-10);
//
//        DSSTPropagator propagator =
//                new DSSTPropagator(integrator, PropagationType.MEAN, attitudeProvider);
//
//        // ===== 6. 添加摄动力模型（关键！没有这些就是纯二体外推） =====
//        // 地球非球形引力 — 带谐项 (J2, J3, J4...)
//        UnnormalizedSphericalHarmonicsProvider gravityProvider =
//                GravityFieldFactory.getUnnormalizedProvider(8, 8);
//
//        // DSSTZonal: maxDegreeJ2Squared=4, maxDegreeJ2=8, maxEccPow=4
//        propagator.addForceModel(new DSSTZonal(gravityProvider, 4, 3, 4));
//
//        // 地球非球形引力 — 田谐项 (对短弧影响较小，可选)
//        Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
//        propagator.addForceModel(new DSSTTesseral(
//                itrf,
//                Constants.WGS84_EARTH_ANGULAR_VELOCITY,
//                gravityProvider,
//                8, 8,    // maxDegreeTesseral, maxOrderTesseral
//                4, 8,    // maxEccPowTesseral, maxFrequencyShort
//                8, 8,    // maxDegreeMdailyTesseral, maxOrderMdailyTesseral
//                4        // maxEccPowMdailyTesseral
//        ));
//
//        // 第三体引力 — 太阳、月球
//        propagator.addForceModel(new DSSTThirdBody(CelestialBodyFactory.getSun(), mu));
//        propagator.addForceModel(new DSSTThirdBody(CelestialBodyFactory.getMoon(), mu));
//
//        // ===== 7. 设置初始状态 =====
//        // 关键: 第二个参数 PropagationType.MEAN 表示输入的是平根数
//        SpacecraftState initialState = new SpacecraftState(initialOrbit);
//        propagator.setInitialState(initialState, PropagationType.MEAN);
//
//        // ===== 8. 执行外推 =====
//        SpacecraftState finalState = propagator.propagate(targetDate);
//        KeplerianOrbit finalOrbit = new KeplerianOrbit(finalState.getOrbit());
//
//        // ===== 9. 输出结果 =====
//        System.out.println("================ DSST 平根外推结果 ================");
//        log.info("初始时刻 (UTC): %s%n", initialDate.toString(TimeScalesFactory.getUTC()));
//        log.info("目标时刻 (UTC): %s%n", targetDate.toString(TimeScalesFactory.getUTC()));
//        System.out.println();
//        log.info("半长轴 a:       %.6f km%n", finalOrbit.getA() / 1000.0);
//        log.info("偏心率 e:       {}", finalOrbit.getE());
//        log.info("倾角 i:         %.6f deg%n", FastMath.toDegrees(finalOrbit.getI()));
//        log.info("升交点经度 Ω:   %.6f deg%n", (FastMath.toDegrees(
//                finalOrbit.getRightAscensionOfAscendingNode())));
//        log.info("近地点幅角 ω:   %.6f deg%n", (FastMath.toDegrees(
//                finalOrbit.getPerigeeArgument())));
//        log.info("平近点角 M:     %.6f deg%n", (FastMath.toDegrees(
//                finalOrbit.getMeanAnomaly())));
//
//        System.out.println();
//        System.out.println("================ STK 参考结果 ================");
//        log.info("半长轴 a:       7339.573775 km%n");
//        log.info("偏心率 e:       0.000418%n");
//        log.info("倾角 i:         54.987000 deg%n");
//        log.info("升交点经度 Ω:   198.471000 deg%n");
//        log.info("近地点幅角 ω:   332.420000 deg%n");
//        log.info("平近点角 M:     253.606000 deg%n");

    }


    /**
     * 轨道交点周期 (考虑J2)
     * T_nodal = 2π / (n + dω/dt + dM_sec/dt) = 2π / du_dt
     */
    public static double nodalPeriod(BAlnesMeanOrbit meanOrbit) {

        double t = calculateOrbitPeriod(meanOrbit.getSemiMajorAxis());

        //a.计算轨道交点周期
        double T_dTOD = calculateCorrectedTemperature(t, meanOrbit.getEccentricity(), meanOrbit.getSemiMajorAxis(), meanOrbit.getInclination());

        //b.计算轨道纬度幅角变化率
        double lTod = 360 / T_dTOD;

        //c.计算轨道远地点纬度幅角
        double v0 = OrbitUtil.normalDeg(meanOrbit.getArgOfLat() + 180);


        //d.计算首次过站后首个远地点时刻相对量

//        return PhysicalConstants.TWO_PI / latArgRate(a, e, i);

        return 0;
    }


    /**
     * 计算轨道交点周期 (T_dTOD)
     *
     * @param t_TOD 原始平均温度 (T_TOD)
     * @param e     平均轨道偏心率 (e)
     * @param a_TOD 平均轨道半长轴 (a_TOD)
     * @param i_TOD 平均轨道倾角 (i_TOD)，注意：单位必须为弧度 (Radians)
     * @return 修正后的平均温度 (T_dTOD)
     */
    public static double calculateCorrectedTemperature(
            double t_TOD, double e, double a_TOD, double i_TOD) {

        // 1. 计算公式的分数部分的分子: 3 * J2 * Re^2
        double numerator = 3 * OrbitUtil.J2 * Math.pow(OrbitUtil.RE, 2);

        // 2. 计算公式的分数部分的分母: 2 * (1 - e^2)^2 * a_TOD^2
        double denominator = 2 * Math.pow(1 - Math.pow(e, 2), 2) * Math.pow(a_TOD, 2);

        // 分数结果
        double fraction = numerator / denominator;

        // 3. 计算右侧括号内的倾角因子: (3 - 2.5 * sin^2(i_TOD))
        double sinSq = Math.pow(Math.sin(i_TOD), 2);
        double inclinationFactor = 3 - 2.5 * sinSq;

        // 4. 组合最终公式: T_TOD * [1 - fraction * inclinationFactor]
        double t_dTOD = t_TOD * (1 - fraction * inclinationFactor);

        return t_dTOD;
    }

    /**
     * 计算地影规避偏置
     * 判断点火弧段与地影弧段是否重叠，若重叠超过许用时长则偏移
     */
    private double computeEclipseOffset(double fireStart, double fireEnd,
                                        List<double[]> eclipses, double eclipseAllowedSec) {
        for (double[] ecl : eclipses) {
            double eclStart = ecl[0];
            double eclEnd = ecl[1];

            // 计算重叠
            double overlapStart = Math.max(fireStart, eclStart);
            double overlapEnd = Math.min(fireEnd, eclEnd);

            if (overlapEnd > overlapStart) {
                double overlapDuration = overlapEnd - overlapStart;
                double eclipseDuration = eclEnd - eclStart;

                if (overlapDuration > eclipseAllowedSec) {
                    // 需要规避: 将点火弧段偏移到地影结束之后
                    double offset = eclEnd - fireStart + 60.0; // 预留1分钟
                    return offset;
                }
            }
        }
        return 0;
    }


}
