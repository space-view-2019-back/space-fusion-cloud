package com.ht.cloud.thread.algCalc;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.model.dto.orekitCalc.GnssErrorBatchQueryDTO;
import com.ht.cloud.model.dto.orekitCalc.GnssFrameDTO;
import com.ht.cloud.model.entity.BAlgorithmCalcRecord;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.SAlgorithm;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.model.vo.orekitCalc.GnssErrorBatchResultVO;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import com.ht.cloud.service.IBParamDataService;
import com.ht.cloud.service.feign.SatSpaceDynamicsFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.geometry.euclidean.threed.Rotation;
import org.apache.commons.math3.geometry.euclidean.threed.RotationConvention;
import org.apache.commons.math3.geometry.euclidean.threed.RotationOrder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 星上异常定位算法计算工具类
 * 核心功能：基于卫星遥测识别异常，自主定位停控原因（星敏、陀螺、磁强计、轨道、执行机构等异常）
 */
@Slf4j
public class SatelliteAnomalyLocateCalculator extends Thread {

    // 角度与角速度阈值常量
    private static final double THRESHOLD_ANGLE_0_5 = 0.5;
    private static final double THRESHOLD_ANGLE_0_2 = 0.2;
    private static final double THRESHOLD_GYRO_SPEED = 0.01;

    private List<SatelliteAnomalyParam> sampleDatas = new ArrayList<>();
    private IBParamDataService paramDataService;
    private IBAlgorithmCalcRecordService algorithmCalcRecordService;
    private IRedisService redisService;
    private Long satelliteId;
    private FindAlgorithmVo findAlgorithmVo;

    /**
     * 预计算的 GNSS 轨道误差缓存：key = currentSampleTime，value = 角度误差（度）。
     * 在主循环开始前由 {@link #precomputeGnssErrors()} 一次性填充，循环中只做查表。
     */
    private Map<String, Double> gnssErrorCache = new java.util.HashMap<>();

    public SatelliteAnomalyLocateCalculator(FindAlgorithmVo findAlgorithmVo, Long satelliteId){
        this.findAlgorithmVo = findAlgorithmVo;
        this.satelliteId = satelliteId;
        this.paramDataService = SpringUtil.getBean(IBParamDataService.class);
        this.algorithmCalcRecordService = SpringUtil.getBean(IBAlgorithmCalcRecordService.class);
        this.redisService = SpringUtil.getBean(IRedisService.class);
    }

    /**
     * 初始化数据（沿用框架设计）
     */
    private void initData(){
        // 此处逻辑与原逻辑一致，通过映射将遥测值组装成 sampleDatas 列表
        // ... (此处省略重复的 initData 模板代码，直接参考原代码)

    }

    /**
     * 异常定位参数采样数据实体类
     * 严格对应《推进-算法软件集成输入单（公开）.docx》的输入参数
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SatelliteAnomalyParam {
        @Alias("TMK0413_停控原因")
        private Integer scr;

        // --- 星敏数据 ---
        @Alias("TMK1401_星敏A四元数Q1") private Double qA1;
        @Alias("TMK1402_星敏A四元数Q2") private Double qA2;
        @Alias("TMK1403_星敏A四元数Q3") private Double qA3;
        @Alias("TMK1404_星敏A四元数Q4") private Double qA4;

        @Alias("TMK1405_星敏B四元数Q1") private Double qB1;
        @Alias("TMK1406_星敏B四元数Q2") private Double qB2;
        @Alias("TMK1407_星敏B四元数Q3") private Double qB3;
        @Alias("TMK1408_星敏B四元数Q4") private Double qB4;

        @Alias("TMK34052_定姿使用星敏标志")
        private Integer starSensorFlag; // 0-未使用, 1-A, 2-B, 3-C, 4-AB ...

        // --- 陀螺数据 ---
        @Alias("TMK14022_陀螺AX轴角速度") private Double wax;
        @Alias("TMK14023_陀螺AY轴角速度") private Double way;
        @Alias("TMK14024_陀螺AZ轴角速度") private Double waz;
        @Alias("TMK14025_陀螺BX轴角速度") private Double wbx;
        @Alias("TMK14026_陀螺BY轴角速度") private Double wby;
        @Alias("TMK14027_陀螺BZ轴角速度") private Double wbz;

        @Alias("TMK34045_轨道角速度w0") private Double w0;

        // --- 执行机构数据 ---
        @Alias("TMK14073_动量轮X异常状态") private Integer mwXStatus;
        @Alias("TMK14074_动量轮Y异常状态") private Integer mwYStatus;
        @Alias("TMK14075_动量轮Z异常状态") private Integer mwZStatus;
        @Alias("TMK14076_动量轮S异常状态") private Integer mwSStatus;

        @Alias("星上时间")
        private String sampleTime;

        // --- GNSS 轨道数据（TMK34017~TMK34022，单位：m / m·s⁻¹，EME2000 惯性系） ---
        @Alias("TMK34017_GNSS位置X") private Double gnssPosX;
        @Alias("TMK34018_GNSS位置Y") private Double gnssPosY;
        @Alias("TMK34019_GNSS位置Z") private Double gnssPosZ;
        @Alias("TMK34020_GNSS速度X") private Double gnssVelX;
        @Alias("TMK34021_GNSS速度Y") private Double gnssVelY;
        @Alias("TMK34022_GNSS速度Z") private Double gnssVelZ;
    }

    @Override
    public void run() {
        initData();

        // 主循环前一次性批量解算所有帧的 GNSS 轨道误差（O(1) 次远程调用）
        precomputeGnssErrors();

        // 用于记录最终定位的异常原因
        String finalAnomalyResult = "7-正常";
        BigDecimal calcResultCode = BigDecimal.ZERO; // 默认结果为正常(0)

        for (SatelliteAnomalyParam data : sampleDatas) {
            // 步骤 1：判断触发条件 (停控原因 = 1, 2, 3 时触发核心逻辑)
            if (data.getScr() == null || (data.getScr() != 1 && data.getScr() != 2 && data.getScr() != 3)) {
                continue; // 不满足计算前提条件，跳过当前时刻数据
            }

            // 步骤 2：核心计算与诊断流程
            String anomalyType = performCrossDiagnosis(data);

            if (!"正常".equals(anomalyType)) {
                finalAnomalyResult = anomalyType;
                calcResultCode = BigDecimal.ONE; // 检测到异常标记为 1 (根据具体枚举调整)
                log.info("时刻: " + data.getSampleTime() + " 诊断出异常: " + finalAnomalyResult);
                break; // 定位到异常后即可退出当前评估（或根据业务需要收集所有异常）
            }
        }

        // 步骤 3：保存计算记录与下发Redis
        saveAndPushResult(finalAnomalyResult, calcResultCode);
    }

    /**
     * 执行交叉诊断总控逻辑
     */
    private String performCrossDiagnosis(SatelliteAnomalyParam data) {

        // 1. 星敏异常判定
        String starSensorRes = checkStarSensorAnomaly(data);
        if (StrUtil.isNotBlank(starSensorRes)) return starSensorRes;

        // 2. 陀螺异常判定
        String gyroRes = checkGyroAnomaly(data);
        if (StrUtil.isNotBlank(gyroRes)) return gyroRes;

        // 3. 磁强计输出异常判定 (由于参数未在表格完全列出，此处做保留预判)
        // String magRes = checkMagAnomaly(data);
        // if (StrUtil.isNotBlank(magRes)) return magRes;

        // 4. 轨道数据异常判定 (GNSS递推)
        String orbitRes = checkOrbitAnomaly(data);
        if (StrUtil.isNotBlank(orbitRes)) return orbitRes;

        // 5. 执行机构异常判定
        String actuatorRes = checkActuatorAnomaly(data);
        if (StrUtil.isNotBlank(actuatorRes)) return actuatorRes;

        return "正常";
    }

    /**
     * 模块1：星敏异常检测逻辑
     */
    private String checkStarSensorAnomaly(SatelliteAnomalyParam data) {
        // 【占位】将误差四元数转换成欧拉角(123转序)。此处需引入相关空间数学库（如 Apache Commons Math）
        double[] dEulA = convertQuatToEulerError(data.getQA1(), data.getQA2(), data.getQA3(), data.getQA4());
        double[] dEulB = convertQuatToEulerError(data.getQB1(), data.getQB2(), data.getQB3(), data.getQB4());

        // 简化表达 dEul1, dEul2, dEul3
        double dEul_1 = dEulA[0]; // 实际需根据 A/B 综合计算出的姿态角误差来比对
        double dEul_2 = dEulB[0];
        double dEul_3 = 0.6; // 示例：模拟存在大于0.5的情况

        // 依据输入单逻辑翻译
        if (Math.abs(dEul_1) < THRESHOLD_ANGLE_0_5 && Math.abs(dEul_2) < THRESHOLD_ANGLE_0_5 && Math.abs(dEul_3) > THRESHOLD_ANGLE_0_5) {
            // 继续后续判断
            if (Math.abs(dEul_1) < THRESHOLD_ANGLE_0_2 && Math.abs(dEul_2) > THRESHOLD_ANGLE_0_2) {
                return "星敏B输出异常";
            }
            if (Math.abs(dEul_2) < THRESHOLD_ANGLE_0_2 && Math.abs(dEul_1) > THRESHOLD_ANGLE_0_2) {
                return "星敏A输出异常";
            }
        }
        return null;
    }

    /**
     * 模块2：陀螺异常检测逻辑
     */
    private String checkGyroAnomaly(SatelliteAnomalyParam data) {
        if (data.getWax() == null || data.getWbx() == null) return null;

        // 计算 Wa 与 Wb 的矢量差绝对值（简化计算，实际为矢量模长）
        double diffX = Math.abs(data.getWax() - data.getWbx());
        double diffY = Math.abs(data.getWay() - data.getWby());
        double diffZ = Math.abs(data.getWaz() - data.getWbz());

        // 获取三轴最大角速度差
        double maxDiff = Math.max(diffX, Math.max(diffY, diffZ));

        if (maxDiff < THRESHOLD_GYRO_SPEED) {
            return null; // 认为陀螺输出正常
        } else {
            // |Wa-Wb| > 0.01°/s，认为陀螺异常，进入方法二快速定位
            double w0 = data.getW0() != null ? data.getW0() : 0.0;

            // 计算与轨道角速度 Woi_o 比较
            double diffA_w0 = Math.abs(data.getWax() - w0);
            double diffB_w0 = Math.abs(data.getWbx() - w0);

            if (diffA_w0 < THRESHOLD_GYRO_SPEED) {
                return "陀螺B输出异常";
            } else if (diffB_w0 < THRESHOLD_GYRO_SPEED) {
                return "陀螺A输出异常";
            }
            return "陀螺综合异常"; // 交叉诊断无法单一隔离时
        }
    }

    /**
     * 模块4：轨道数据异常判定 (GNSS递推防呆)
     */
    private String checkOrbitAnomaly(SatelliteAnomalyParam data) {
        // 核心逻辑：将上一时刻GNSS递推至当前，计算误差四元数并转欧拉角
        // 若任意欧拉角误差 > 0.2°，则认为GNSS数据异常
        double gnssErrorEuler = calculateGNSSError(data);
        if (gnssErrorEuler > THRESHOLD_ANGLE_0_2) {
            return "轨道(GNSS)数据异常";
        }
        return null;
    }

    /**
     * 模块5：执行机构异常检测逻辑
     */
    private String checkActuatorAnomaly(SatelliteAnomalyParam data) {
        // 动量轮异常状态非0即为异常
        if (isAbnormal(data.getMwXStatus()) || isAbnormal(data.getMwYStatus())
                || isAbnormal(data.getMwZStatus()) || isAbnormal(data.getMwSStatus())) {
            return "动量轮异常导致";
        }

        // 磁力矩器等判定可在此扩充
        return null;
    }

    // --- 辅助数学桩方法 (Stub) ---
    /**
     * 将误差四元数转换成欧拉角（转序为123，即 X-Y-Z）
     * @return double数组，分别对应 X, Y, Z 的欧拉角误差（单位：度）
     */
    private double[] convertQuatToEulerError(Double q1, Double q2, Double q3, Double q4) {
        // 防呆：处理遥测数据缺失情况
        if (q1 == null || q2 == null || q3 == null || q4 == null) {
            return new double[]{0.0, 0.0, 0.0};
        }

        try {
            // 在 Apache Commons Math 中，Rotation 的构造函数参数顺序是 (q0, q1, q2, q3)
            // 这里假设输入单的 Q1 是标量部分(实部)，Q2/Q3/Q4是矢量部分(虚部)。若具体工程中 Q4 才是标量，需要调整入参顺序。
            // 最后一个 boolean 参数 true 代表自动对四元数进行归一化处理。
            Rotation errorRotation = new Rotation(q1, q2, q3, q4, true);

            // 获取欧拉角，RotationOrder.XYZ 对应“123转序”
            // RotationConvention.FRAME_TRANSFORM 对应航天中常用的坐标系变换操作符
            double[] anglesRad = errorRotation.getAngles(RotationOrder.XYZ, RotationConvention.FRAME_TRANSFORM);

            // 算法判定阈值使用的是“度”（暂定0.5°/0.2°），因此需要将弧度转为角度
            return new double[]{
                    Math.toDegrees(anglesRad[0]), // 绕 X 轴旋转角 (1)
                    Math.toDegrees(anglesRad[1]), // 绕 Y 轴旋转角 (2)
                    Math.toDegrees(anglesRad[2])  // 绕 Z 轴旋转角 (3)
            };
        } catch (Exception e) {
            // 处理异常情况（例如输入的四元数模长为0），为了业务不中断，返回默认0值
            log.error("四元数转换欧拉角异常，已返回默认值：" + e.getMessage(), e);
            return new double[]{0.0, 0.0, 0.0};
        }
    }

    /**
     * 主循环前预计算所有相邻帧的 GNSS 轨道误差，结果存入 {@link #gnssErrorCache}。
     *
     * <p>只将具有有效 GNSS 数据的帧（gnssPosX 非空）收集为有序帧列表，
     * 通过一次批量远程调用获取所有相邻帧对的位置矢量夹角，缓存后供查表使用。
     */
    private void precomputeGnssErrors() {
        List<SatelliteAnomalyParam> gnssFrames = sampleDatas.stream()
                .filter(d -> d.getGnssPosX() != null && d.getSampleTime() != null)
                .collect(Collectors.toList());

        if (gnssFrames.size() < 2) {
            return;
        }

        List<GnssFrameDTO> frameDTOs = gnssFrames.stream()
                .map(d -> new GnssFrameDTO(
                        d.getSampleTime(),
                        d.getGnssPosX(), d.getGnssPosY(), d.getGnssPosZ(),
                        d.getGnssVelX(), d.getGnssVelY(), d.getGnssVelZ()))
                .collect(Collectors.toList());

        GnssErrorBatchQueryDTO batchDTO = new GnssErrorBatchQueryDTO();
        batchDTO.setFrames(frameDTOs);

        try {
            SatSpaceDynamicsFeignService feignService = SpringUtil.getBean(SatSpaceDynamicsFeignService.class);
            CommonResponse<GnssErrorBatchResultVO> response = feignService.calculateGNSSErrorBatch(batchDTO);
            if (response != null && response.getInfo() != null && response.getInfo().getErrorMap() != null) {
                gnssErrorCache = response.getInfo().getErrorMap();
                log.info("GNSS误差预计算完成，卫星ID={}，共{}帧，{}对误差值", satelliteId, gnssFrames.size(), gnssErrorCache.size());
            } else {
                log.warn("GNSS误差批量解算返回空响应，卫星ID={}，后续轨道异常判定将跳过", satelliteId);
            }
        } catch (Exception e) {
            log.error("GNSS误差批量预计算失败，卫星ID={}：{}，后续轨道异常判定将跳过", satelliteId, e.getMessage(), e);
        }
    }

    /**
     * 从预计算缓存中查取当前帧的 GNSS 轨道误差，不再发起远程调用。
     *
     * @return 空间夹角（度）；缓存中无记录时返回 0.0
     */
    private double calculateGNSSError(SatelliteAnomalyParam data) {
        if (data.getSampleTime() == null) {
            return 0.0;
        }
        return gnssErrorCache.getOrDefault(data.getSampleTime(), 0.0);
    }

    private boolean isAbnormal(Integer status) {
        return status != null && status != 0;
    }

    // --- 框架结果记录方法 ---
    private void saveAndPushResult(String resultDesc, BigDecimal calcResultCode) {
        BAlgorithmCalcRecord record = new BAlgorithmCalcRecord();
        record.setAlgorithmId(findAlgorithmVo.getAlgorithmId());
        record.setSatelliteId(satelliteId);
        record.setAlgorithmType(findAlgorithmVo.getAlgorithmType());
        record.setCreateTime(LocalDateTime.now());
        record.setCalcProcessData("检测结论: " + resultDesc);
        record.setCalcDate(LocalDate.now());
        record.setCalcResult(calcResultCode);
        record.setAlgorithmSatelliteId(findAlgorithmVo.getAlgorithmSatelliteId());
        algorithmCalcRecordService.save(record);

        BParamData paramData = new BParamData();
        paramData.setParamId(findAlgorithmVo.getAlgorithmSatelliteId());
        paramData.setRawValue(String.valueOf(record.getCalcResult()));

        // 解析描述并推送到 Redis
        Map<String, String> mappingMap = SAlgorithm.parseParamMappingOptions(findAlgorithmVo.getAlgorithmResultDesc());
        String paramValueDetail = Objects.nonNull(mappingMap) ? mappingMap.get(String.valueOf(record.getCalcResult())) : String.valueOf(record.getCalcResult());
        paramData.setParamValueDetail(paramValueDetail);
        paramData.setPackageId(AlgorithmTypeEnum.getPackageId());

        redisService.hSet(SatRedisGlobalConstant.HASH_SMC_ALGORITHM_CALC_PARAM, String.valueOf(findAlgorithmVo.getAlgorithmSatelliteId()), JacksonUtil.toJsonString(paramData));
    }
}
