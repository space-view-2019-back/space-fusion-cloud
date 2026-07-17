package com.ht.cloud.thread.algCalc;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.algCalc.FillResult;
import com.ht.cloud.model.bo.algCalc.ParamMappingReflectUtil;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.dto.orekitCalc.GnssOrbitPropagateDTO;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.orekitCalc.GnssOrbitPropagateVO;
import com.sf.api.feign.SatSpaceDynamicsFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.SpringUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.geometry.euclidean.threed.Rotation;
import org.apache.commons.math3.geometry.euclidean.threed.RotationConvention;
import org.apache.commons.math3.geometry.euclidean.threed.RotationOrder;
import org.apache.commons.math3.geometry.euclidean.threed.Vector3D;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 星上异常定位算法
 * <p>
 * 当停控原因为 1（偏差角超差）、2（偏差角速度超差）或 3（指向角超差）时触发，
 * 对以下五个模块 <b>全部执行</b> 诊断（不因首个异常而中止），
 * 各模块结果通过位运算叠加，支持同时展示多类异常：
 * <ol>
 *   <li>星敏异常（bit 0 = 1）：通过误差四元数比对两台星敏及相邻时刻变化量</li>
 *   <li>陀螺异常（bit 1 = 2）：通过安装矩阵修正后比较两路陀螺输出，交叉星敏差分验证</li>
 *   <li>磁强计输出异常（bit 2 = 4）：坐标系变换后比较两路磁场矢量及与惯性系夹角</li>
 *   <li>轨道数据异常（bit 3 = 8）：通过 GNSS 递推比对误差欧拉角</li>
 *   <li>执行机构异常（bit 4 = 16）：判断动量轮转速是否正常</li>
 * </ol>
 * </p>
 * <p>
 * <b>结果编码（位运算，各位独立）：</b><br>
 * bit 0 (1)  = 星敏异常 &nbsp;&nbsp; bit 1 (2) = 陀螺异常 &nbsp;&nbsp;
 * bit 2 (4)  = 磁强计异常 &nbsp; bit 3 (8) = 轨道数据异常 &nbsp;&nbsp;
 * bit 4 (16) = 动量轮异常<br><br>
 * <b>数据库 algorithmResultDesc 穷举配置（32种有效组合 + 99）：</b><br>
 * {@code 0-正常|1-星敏异常|2-陀螺异常|3-星敏异常+陀螺异常|4-磁强计异常|}
 * {@code 5-星敏异常+磁强计异常|6-陀螺异常+磁强计异常|7-星敏异常+陀螺异常+磁强计异常|}
 * {@code 8-轨道数据异常|9-星敏异常+轨道数据异常|10-陀螺异常+轨道数据异常|}
 * {@code 11-星敏异常+陀螺异常+轨道数据异常|12-磁强计异常+轨道数据异常|}
 * {@code 13-星敏异常+磁强计异常+轨道数据异常|14-陀螺异常+磁强计异常+轨道数据异常|}
 * {@code 15-星敏异常+陀螺异常+磁强计异常+轨道数据异常|16-动量轮异常|}
 * {@code 17-星敏异常+动量轮异常|18-陀螺异常+动量轮异常|19-星敏异常+陀螺异常+动量轮异常|}
 * {@code 20-磁强计异常+动量轮异常|21-星敏异常+磁强计异常+动量轮异常|}
 * {@code 22-陀螺异常+磁强计异常+动量轮异常|23-星敏异常+陀螺异常+磁强计异常+动量轮异常|}
 * {@code 24-轨道数据异常+动量轮异常|25-星敏异常+轨道数据异常+动量轮异常|}
 * {@code 26-陀螺异常+轨道数据异常+动量轮异常|27-星敏异常+陀螺异常+轨道数据异常+动量轮异常|}
 * {@code 28-磁强计异常+轨道数据异常+动量轮异常|29-星敏异常+磁强计异常+轨道数据异常+动量轮异常|}
 * {@code 30-陀螺异常+磁强计异常+轨道数据异常+动量轮异常|}
 * {@code 31-星敏异常+陀螺异常+磁强计异常+轨道数据异常+动量轮异常|99-遥测不匹配}
 * </p>
 * <p>
 * 各模块内部诊断子类型（详见过程日志 calcProcessData）：
 * 星敏：A输出异常 / B输出异常 / 需人工介入；
 * 陀螺：A输出异常 / B输出异常 / 综合异常需人工介入；
 * 磁强计：A输出异常 / B输出异常。
 * </p>
 */
@Slf4j
public class SatelliteAnomalyLocateCalculator extends ArgCalcBase {

    // ======================= 模块结果位标志 =======================
    /** bit 0：星敏异常 */
    static final int FLAG_STAR_SENSOR = 1;
    /** bit 1：陀螺异常 */
    static final int FLAG_GYRO        = 1 << 1;
    /** bit 2：磁强计异常 */
    static final int FLAG_MAG         = 1 << 2;
    /** bit 3：轨道数据异常 */
    static final int FLAG_ORBIT       = 1 << 3;
    /** bit 4：动量轮异常 */
    static final int FLAG_ACTUATOR    = 1 << 4;

    // ======================= 批量调用参数 =======================
    /** 每批向远程服务发送的 GNSS 递推请求数量上限，防止单次请求体过大压垮远程服务 */
    private static final int GNSS_BATCH_SIZE = 50;

    // ======================= 阈值常量 =======================
    /** 星敏数据粗异常判定阈值（dEul3 / dEul4 比较） */
    private static final double THR_STAR_COARSE_DEG = 0.5;
    /** 星敏单台异常精细判定阈值（dEul1 / dEul2 比较） */
    private static final double THR_STAR_FINE_DEG   = 0.2;
    /** 陀螺角速度差异阈值 (°/s) */
    private static final double THR_GYRO_SPEED_DPS  = 0.02;
    /** 陀螺交叉诊断积分角度阈值 (°) */
    private static final double THR_GYRO_ANGLE_DEG  = 0.08;
    /** 磁强计夹角异常阈值 (°) */
    private static final double THR_MAG_ANGLE_DEG   = 15.0;
    /** 轨道数据异常欧拉角阈值 (°) */
    private static final double THR_ORBIT_ANGLE_DEG = 0.2;
    /** 陀螺交叉诊断积分窗口长度（帧数，约对应8s内的采样） */
    private static final int    GYRO_INTEG_FRAMES   = 8;

    // ======================= 安装参数固定四元数 =======================
    /**
     * 星敏A固定安装四元数 QMA = [q0, q1, q2, q3]（标量在前）
     * 来源：算法输入单固定参数
     */
    private static final double[] QMA = {
        0.779198191135229, -0.322761600956528, 0.496414679096447, 0.205632501549220
    };

    /**
     * 星敏B固定安装四元数 QMB = [q0, q1, q2, q3]（标量在前）
     */
    private static final double[] QMB = {
        0.322761600956528, -0.779198191135229, 0.205632501549220, 0.496414679096447
    };

    // ======================= 安装矩阵 =======================
    /**
     * 陀螺A安装矩阵 CMA（即其逆，因该矩阵为自逆正交阵）
     * GA = CMA * Wa → GA = [wax, -way, -waz]
     */
    private static final double[][] CMA_INV = {
        { 1,  0,  0},
        { 0, -1,  0},
        { 0,  0, -1}
    };

    /**
     * 陀螺B安装矩阵 CMB（即其逆，因该矩阵为自逆正交阵）
     * GB = CMB * Wb → GB = [wby, wbx, -wbz]
     */
    private static final double[][] CMB_INV = {
        {0, 1,  0},
        {1, 0,  0},
        {0, 0, -1}
    };

    /**
     * 磁强计A坐标系转换矩阵CTM_A的逆（即转置）
     * MA_b = CTM_A^-1 * TMa → [az, ay, -ax]
     */
    private static final double[][] CTM_A_INV = {
        { 0, 0,  1},
        { 0, 1,  0},
        {-1, 0,  0}
    };

    /**
     * 磁强计B坐标系转换矩阵CTM_B的逆（该矩阵对称，逆等于自身）
     * MB_b = CTM_B^-1 * TMb → [-bz, -by, -bx]
     */
    private static final double[][] CTM_B_INV = {
        { 0,  0, -1},
        { 0, -1,  0},
        {-1,  0,  0}
    };

    private List<AnomalyLocateParam> sampleList = new ArrayList<>();

    public SatelliteAnomalyLocateCalculator(AlgorithmCalcDTO calcDTO) {
        super(calcDTO);
    }

    // ========================= 遥测参数映射实体 =========================

    /**
     * 单帧遥测采样参数，严格对应算法输入单中的参数列表。
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public class AnomalyLocateParam {

        // B3~B1：停控原因，遥测工程值为带描述的字符串，如 "1-偏差角超差"
        @Alias("ZA015_停控原因")
        private String stopControlReason;

        // ---------- 星敏A四元数 ----------
        @Alias("ZC001_星敏A四元数Q1") private BigDecimal qA1;
        @Alias("ZC002_星敏A四元数Q2") private BigDecimal qA2;
        @Alias("ZC003_星敏A四元数Q3") private BigDecimal qA3;
        @Alias("ZC004_星敏A四元数Q4") private BigDecimal qA4;

        // ---------- 星敏B四元数 ----------
        @Alias("ZC042_星敏B四元数Q1") private BigDecimal qB1;
        @Alias("ZC043_星敏B四元数Q2") private BigDecimal qB2;
        @Alias("ZC044_星敏B四元数Q3") private BigDecimal qB3;
        @Alias("ZC045_星敏B四元数Q4") private BigDecimal qB4;

        // B1B0：单星敏定姿实际使用标志，遥测工程值为带描述的字符串，如 "1-星敏A"
        @Alias("ZC097_单星敏定姿使用标志")
        private String starSensorFlag;

        // ---------- 陀螺A轴角速度 (°/s) ----------
        @Alias("ZB005_陀螺AX轴角速度") private BigDecimal wax;
        @Alias("ZB006_陀螺AY轴角速度") private BigDecimal way;
        @Alias("ZB007_陀螺AZ轴角速度") private BigDecimal waz;

        // ---------- 陀螺B轴角速度 (°/s) ----------
        @Alias("ZB008_陀螺BX轴角速度") private BigDecimal wbx;
        @Alias("ZB009_陀螺BY轴角速度") private BigDecimal wby;
        @Alias("ZB010_陀螺BZ轴角速度") private BigDecimal wbz;

        // 轨道角速度 (°/s)
        @Alias("ZD064_轨道角速度")
        private BigDecimal w0;

        // ---------- GNSS 测量位置 (m，ECI惯性坐标系) ----------
        @Alias("ZD015_GNSS测量位置X") private BigDecimal gnssPosX;
        @Alias("ZD016_GNSS测量位置Y") private BigDecimal gnssPosY;
        @Alias("ZD017_GNSS测量位置Z") private BigDecimal gnssPosZ;

        // ---------- GNSS 测量速度 (m/s，ECI惯性坐标系) ----------
        @Alias("ZD018_GNSS测量速度X") private BigDecimal gnssVelX;
        @Alias("ZD019_GNSS测量速度Y") private BigDecimal gnssVelY;
        @Alias("ZD020_GNSS测量速度Z") private BigDecimal gnssVelZ;

        // GNSS 时间累积秒 (s)
        @Alias("ZD021_GNSS时间累积秒")
        private BigDecimal gnssTimeSec;

        // ---------- 动量轮转速 (rpm) ----------
        @Alias("ZB024_动量轮X转速") private BigDecimal mwXRpm;
        @Alias("ZB025_动量轮Y转速") private BigDecimal mwYRpm;
        @Alias("ZB026_动量轮Z转速") private BigDecimal mwZRpm;
        @Alias("ZB027_动量轮S转速") private BigDecimal mwSRpm;

        // ---------- 磁强计A磁场值 (nT) ----------
        @Alias("ZB014_磁强计A磁场值X") private BigDecimal magAx;
        @Alias("ZB015_磁强计A磁场值Y") private BigDecimal magAy;
        @Alias("ZB016_磁强计A磁场值Z") private BigDecimal magAz;

        // ---------- 磁强计B磁场值 (nT) ----------
        @Alias("ZB017_磁强计B磁场值X") private BigDecimal magBx;
        @Alias("ZB018_磁强计B磁场值Y") private BigDecimal magBy;
        @Alias("ZB019_磁强计B磁场值Z") private BigDecimal magBz;

        // ---------- 惯性系下计算磁场 ----------
        @Alias("ZB011_惯性系下计算磁场Bix") private BigDecimal magIx;
        @Alias("ZB012_惯性系下计算磁场Biy") private BigDecimal magIy;
        @Alias("ZB013_惯性系下计算磁场Biz") private BigDecimal magIz;

        /**
         * 星上时间
         */
        private LocalDateTime satelliteTime;
    }

    // ========================= 框架方法实现 =========================

    @Override
    protected void initData() {
        if (ObjectUtil.isEmpty(getParamStartTime())) {
            LocalDateTime endTime = LocalDateTime.now();
            setParamTime(endTime.minusDays(1), endTime);
        }

        getParamData(List.of(TelemetryTypeEnum.REALTIME))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    List<BParamData> paramDataList = entry.getValue();
                    AnomalyLocateParam param = new AnomalyLocateParam();
                    FillResult result = ParamMappingReflectUtil.fillParamObject(param, paramDataList, getParamMappingItemList());
                    if (!result.isEmpty()) {
                        param.setSatelliteTime(paramDataList.getFirst().getSatelliteTime().toLocalDateTime());
                        sampleList.add(param);
                    }
                });

//        addProcessBuilder(String.format("数据加载完成，共 %d 帧", sampleList.size()));
    }

    @Override
    protected void runArgCalc() {
        if (sampleList.isEmpty()) {
            addProcessBuilder("无有效遥测数据，跳过计算");
            setCalcResult(BigDecimal.ZERO);
            return;
        }
        // sampleList从前到后顺序sort
        sampleList.sort(Comparator.comparing(AnomalyLocateParam::getSatelliteTime));

        // ZC参数（星敏四元数/定姿标志/停控原因）与其他遥测参数采样频率不一致，交替出现：
        // 即某行只有ZC数据而无其他参数，下一行只有其他参数而无ZC数据。
        // 处理逻辑：找到"ZC-only行"，将其ZC字段向后合并到紧随的无ZC行，直到遇到下一个ZC行为止，
        // 然后将ZC-only行从列表中删除（末尾的ZC-only行同样直接删除）。
        List<AnomalyLocateParam> mergedList = new ArrayList<>();
        for (int i = 0; i < sampleList.size(); i++) {
            AnomalyLocateParam curr = sampleList.get(i);
            if (isZcOnlyRow(curr)) {
                for (int j = i + 1; j < sampleList.size(); j++) {
                    AnomalyLocateParam next = sampleList.get(j);
                    if (isZcOnlyRow(next)) {
                        break;
                    }
                    mergeZcData(curr, next);
                }
                // ZC-only行本身不保留
            } else {
                mergedList.add(curr);
            }
        }
        sampleList = mergedList;
//        addProcessBuilder(String.format("ZC行合并完成，剩余 %d 帧", sampleList.size()));

        // ---- 阶段一：预收集所有触发帧的 GNSS 递推 DTO ----
        // key = 帧在 sampleList 中的 idx，value = 对应的远程请求参数
        // 使用 LinkedHashMap 保证插入顺序，以便后续按顺序拆批
        Map<Integer, GnssOrbitPropagateDTO> gnssIndexDtoMap = new LinkedHashMap<>();
        AnomalyLocateParam prevForPre = null;
        for (int idx = 0; idx < sampleList.size(); idx++) {
            AnomalyLocateParam curr = sampleList.get(idx);
            int scrCode = extractCode(curr.getStopControlReason());
            if (scrCode != 1 && scrCode != 2 && scrCode != 3) {
                prevForPre = curr;
                continue;
            }
/*             if((idx-1)>0){
                 prevForPre = sampleList.get(idx-1);
            }*/
            // 与 checkOrbitAnomaly 内部的校验逻辑完全一致，保证 prevSample 对位
            if (prevForPre != null && hasFullGnss(prevForPre) && hasFullGnss(curr)) {
                BigDecimal prevTime = prevForPre.getGnssTimeSec();
                BigDecimal currTime = curr.getGnssTimeSec();
                if (prevTime != null && currTime != null && currTime.compareTo(prevTime) > 0) {
                    double dt = currTime.subtract(prevTime).doubleValue();
                    gnssIndexDtoMap.put(idx, new GnssOrbitPropagateDTO(
                            prevForPre.getGnssPosX().doubleValue(), prevForPre.getGnssPosY().doubleValue(), prevForPre.getGnssPosZ().doubleValue(),
                            prevForPre.getGnssVelX().doubleValue(), prevForPre.getGnssVelY().doubleValue(), prevForPre.getGnssVelZ().doubleValue(),
                            curr.getGnssPosX().doubleValue(), curr.getGnssPosY().doubleValue(), curr.getGnssPosZ().doubleValue(),
                            curr.getGnssVelX().doubleValue(), curr.getGnssVelY().doubleValue(), curr.getGnssVelZ().doubleValue(),
                            dt));
                }
            }
            prevForPre = curr;
        }

        // ---- 阶段二：分批调用远程批量接口，结果缓存到 Map<idx, VO> ----
        Map<Integer, GnssOrbitPropagateVO> orbitCache = new HashMap<>();
        if (!gnssIndexDtoMap.isEmpty()) {
            List<Integer> idxList = new ArrayList<>(gnssIndexDtoMap.keySet());
            List<GnssOrbitPropagateDTO> dtoList = idxList.stream()
                    .map(gnssIndexDtoMap::get).collect(Collectors.toList());
            SatSpaceDynamicsFeignService feignService = SpringUtil.getBean(SatSpaceDynamicsFeignService.class);
            int total = dtoList.size();
//            addProcessBuilder(String.format("[模块四-预处理] 共 %d 帧需要 GNSS 递推，分批（每批 %d 条）调用远程服务", total, GNSS_BATCH_SIZE));
            for (int start = 0; start < total; start += GNSS_BATCH_SIZE) {
                int end = Math.min(start + GNSS_BATCH_SIZE, total);
                List<GnssOrbitPropagateDTO> chunk = dtoList.subList(start, end);
                List<Integer> chunkIdxList = idxList.subList(start, end);
                try {
                    CommonResponse<List<GnssOrbitPropagateVO>> resp = feignService.propagateGnssOrbitErrorBatch(chunk);
                    if (resp != null && resp.getInfo() != null) {
                        List<GnssOrbitPropagateVO> voList = resp.getInfo();
                        for (int j = 0; j < voList.size(); j++) {
                            if (voList.get(j) != null) {
                                orbitCache.put(chunkIdxList.get(j), voList.get(j));
                            }
                        }
                    }
                } catch (Exception e) {
                    log.error("[模块四-预处理] 第 {}-{} 批 GNSS 递推调用失败：{}", start, end - 1, e.getMessage(), e);
                    addProcessBuilder(String.format("[模块四-预处理] 第 %d-%d 批远程调用失败，该批次帧将跳过轨道诊断：%s",
                            start, end - 1, e.getMessage()));
                }
            }
//            addProcessBuilder(String.format("[模块四-预处理] 成功获取 %d / %d 条 GNSS 递推结果", orbitCache.size(), total));
        }

        // ---- 阶段三：主循环诊断，模块四直接查缓存，不再发远程请求 ----
        int combinedFlags = 0;
        AnomalyLocateParam prevSample = null;

        for (int idx = 0; idx < sampleList.size(); idx++) {
            AnomalyLocateParam curr = sampleList.get(idx);

            // 只在停控原因为 1/2/3 时触发诊断（字符串格式如 "1-偏差角超差"）
            String scr = curr.getStopControlReason();
            int scrCode = extractCode(scr);
            if (scrCode != 1 && scrCode != 2 && scrCode != 3) {
                prevSample = curr;
                continue;
            }
/*             if((idx-1)>0){
                prevSample = sampleList.get(idx-1);
            }*/

//            addProcessBuilder(String.format("=== 触发诊断（停控原因=%s，帧索引=%d）===", scr, idx));

            // 模块一：星敏异常（内部子类型写入过程日志，模块级结果置 bit 0）
            if (checkStarSensorAnomaly(prevSample, curr) > 0) {
                combinedFlags |= FLAG_STAR_SENSOR;
            }

            // 模块二：陀螺异常（bit 1）
            if (checkGyroAnomaly(curr, idx) > 0) {
                combinedFlags |= FLAG_GYRO;
            }

            // 模块三：磁强计输出异常（bit 2）
            if (checkMagnetometerAnomaly(curr) > 0) {
                combinedFlags |= FLAG_MAG;
            }

            // 模块四：轨道数据异常（bit 3，查预处理缓存，不发远程请求）
            if (checkOrbitAnomaly(orbitCache.get(idx)) > 0) {
                combinedFlags |= FLAG_ORBIT;
            }

            // 模块五：执行机构异常（bit 4）
            if (checkActuatorAnomaly(curr) > 0) {
                combinedFlags |= FLAG_ACTUATOR;
            }

            prevSample = curr;
        }

        addProcessBuilder("=== 诊断汇总 === 结果编码=" + combinedFlags
                + "，含义：" + expandFlagsDesc(combinedFlags));
        setCalcResult(BigDecimal.valueOf(combinedFlags));
    }

    /**
     * 将位标志展开为人可读的组合描述，与数据库 algorithmResultDesc 中的穷举配置保持一致。
     * 0 = 正常，非零按各 bit 分别列出异常模块。
     */
    private static String expandFlagsDesc(int flags) {
        if (flags == 0) {
            return "正常";
        }
        List<String> parts = new ArrayList<>();
        if ((flags & FLAG_STAR_SENSOR) != 0) parts.add("星敏异常");
        if ((flags & FLAG_GYRO)        != 0) parts.add("陀螺异常");
        if ((flags & FLAG_MAG)         != 0) parts.add("磁强计异常");
        if ((flags & FLAG_ORBIT)       != 0) parts.add("轨道数据异常");
        if ((flags & FLAG_ACTUATOR)    != 0) parts.add("动量轮异常");
        return String.join("+", parts);
    }

    // ========================= 模块一：星敏异常 =========================

    /**
     * 模块一：星敏异常判定
     * <p>
     * 算法逻辑：
     * 1. 计算误差四元数 Qe1~Qe4 并转换为欧拉角（123转序）；
     * 2. 若 dEul4 均小于粗阈值（0.5°）且 dEul3 存在分量大于粗阈值，则判定星敏数据可能异常，进入精细判别；
     * 3. 精细判别区分 星敏A/B 输出异常或需人工介入，并结合定姿使用标志确认影响。
     * </p>
     *
     * @return 0-正常/无法继续 | 1-星敏A异常 | 2-星敏B异常 | 3-需人工介入
     */
    private int checkStarSensorAnomaly(AnomalyLocateParam prev, AnomalyLocateParam curr) {
        // 需要相邻两帧数据
        if (prev == null
                || !hasFullQuatA(prev) || !hasFullQuatA(curr)
                || !hasFullQuatB(prev) || !hasFullQuatB(curr)) {
            addProcessBuilder("[模块一] 星敏四元数数据不完整，跳过");
            return 0;
        }

        Rotation qAk1 = buildRotation(prev.getQA1(), prev.getQA2(), prev.getQA3(), prev.getQA4());
        Rotation qAk  = buildRotation(curr.getQA1(), curr.getQA2(), curr.getQA3(), curr.getQA4());
        Rotation qBk1 = buildRotation(prev.getQB1(), prev.getQB2(), prev.getQB3(), prev.getQB4());
        Rotation qBk  = buildRotation(curr.getQB1(), curr.getQB2(), curr.getQB3(), curr.getQB4());
        Rotation qma  = buildRotation(QMA[0], QMA[1], QMA[2], QMA[3]);
        Rotation qmb  = buildRotation(QMB[0], QMB[1], QMB[2], QMB[3]);

        if (qAk1 == null || qAk == null || qBk1 == null || qBk == null) {
            addProcessBuilder("[模块一] 四元数构造失败，跳过");
            return 0;
        }

        // Qe1 = QA(k-1)* ⊗ QA(k)
        Rotation qe1 = qAk1.revert().compose(qAk, RotationConvention.VECTOR_OPERATOR);
        // Qe2 = QB(k-1)* ⊗ QB(k)
        Rotation qe2 = qBk1.revert().compose(qBk, RotationConvention.VECTOR_OPERATOR);
        // Qe3 = (QA(k)⊗QMA*)* ⊗ (QB(k)⊗QMB*)
        Rotation qe3 = qAk.compose(qma.revert(), RotationConvention.VECTOR_OPERATOR)
                          .revert()
                          .compose(qBk.compose(qmb.revert(), RotationConvention.VECTOR_OPERATOR),
                                   RotationConvention.VECTOR_OPERATOR);
        // Qe4 = (QA(k-1)⊗QMA*)* ⊗ (QB(k-1)⊗QMB*)
        Rotation qe4 = qAk1.compose(qma.revert(), RotationConvention.VECTOR_OPERATOR)
                           .revert()
                           .compose(qBk1.compose(qmb.revert(), RotationConvention.VECTOR_OPERATOR),
                                    RotationConvention.VECTOR_OPERATOR);

        double[] dEul1 = toEuler123Deg(qe1);
        double[] dEul2 = toEuler123Deg(qe2);
        double[] dEul3 = toEuler123Deg(qe3);
        double[] dEul4 = toEuler123Deg(qe4);

        addProcessBuilder(String.format("[模块一] dEul1=%s, dEul2=%s, dEul3=%s, dEul4=%s",
                fmt3(dEul1), fmt3(dEul2), fmt3(dEul3), fmt3(dEul4)));

        // 粗判：dEul4 均小于 0.5° 且 dEul3 存在大于 0.5° 的分量
        if (!allAbsBelow(dEul4, THR_STAR_COARSE_DEG)) {
            addProcessBuilder("[模块一] dEul4 存在超差，上一时刻AB星敏互差正常，星敏数据无异常，跳出模块一");
            return 0;
        }
        if (!anyAbsAbove(dEul3, THR_STAR_COARSE_DEG)) {
            addProcessBuilder("[模块一] dEul3 未见超差，当前时刻AB星敏互差正常，跳出模块一");
            return 0;
        }

        addProcessBuilder("[模块一] 检测到星敏数据可能异常，进行精细判别...");

        boolean dEul1Anomaly = anyAbsAbove(dEul1, THR_STAR_FINE_DEG);
        boolean dEul2Anomaly = anyAbsAbove(dEul2, THR_STAR_FINE_DEG);

        int anomalousSensor = 0; // 1=A异常, 2=B异常, 3=无法判别

        if (!dEul1Anomaly && dEul2Anomaly) {
            addProcessBuilder("[模块一] dEul1 正常，dEul2 超差 → 星敏B输出异常");
            anomalousSensor = 2;
        } else if (dEul1Anomaly && !dEul2Anomaly) {
            addProcessBuilder("[模块一] dEul2 正常，dEul1 超差 → 星敏A输出异常");
            anomalousSensor = 1;
        } else {
            addProcessBuilder("[模块一] dEul1/dEul2 均正常或均超差，无法单独隔离，需人工介入判断");
            anomalousSensor = 3;
        }

        // 判断异常星敏是否参与定姿
        if (anomalousSensor == 1 || anomalousSensor == 2) {
            String flag = curr.getStarSensorFlag();
            int flagCode = extractCode(flag);
            boolean usedForAtt = flagCode == anomalousSensor;
            addProcessBuilder(String.format("[模块一] 定姿使用星敏标志=%s，异常星敏=%s，%s",
                    flag,
                    anomalousSensor == 1 ? "A" : "B",
                    usedForAtt ? "确认参与定姿，该星敏输出异常是最大可能原因" : "未参与定姿，仅供参考"));
        }

        return anomalousSensor; // 1/2/3 均视为本模块有结论
    }

    // ========================= 模块二：陀螺异常 =========================

    /**
     * 模块二：陀螺异常判定
     * <p>
     * GA = CMA^-1 * Wa，GB = CMB^-1 * Wb，比较 |GA-GB| 是否超过 0.01°/s。
     * 若超差，进一步通过连续帧积分（星敏差分 vs 陀螺A vs 陀螺B）进行单台隔离。
     * </p>
     *
     * @return 0-正常 | 4-陀螺A异常 | 5-陀螺B异常 | 6-综合异常需人工介入
     */
    private int checkGyroAnomaly(AnomalyLocateParam curr, int currIdx) {
        if (!hasFullGyroA(curr) || !hasFullGyroB(curr)) {
            addProcessBuilder("[模块二] 陀螺数据不完整，跳过");
            return 0;
        }

        // GA = CMA * Wa
        double[] ga = matMul3x3(CMA_INV, new double[]{
                curr.getWax().doubleValue(), curr.getWay().doubleValue(), curr.getWaz().doubleValue()});
        // GB = CMB * Wb
        double[] gb = matMul3x3(CMB_INV, new double[]{
                curr.getWbx().doubleValue(), curr.getWby().doubleValue(), curr.getWbz().doubleValue()});

        double diffX = Math.abs(ga[0] - gb[0]);
        double diffY = Math.abs(ga[1] - gb[1]);
        double diffZ = Math.abs(ga[2] - gb[2]);

        addProcessBuilder(String.format("[模块二] GA=[%.4f,%.4f,%.4f] GB=[%.4f,%.4f,%.4f] |GA-GB|=[%.4f,%.4f,%.4f]",
                ga[0], ga[1], ga[2], gb[0], gb[1], gb[2], diffX, diffY, diffZ));

        if (diffX < THR_GYRO_SPEED_DPS && diffY < THR_GYRO_SPEED_DPS && diffZ < THR_GYRO_SPEED_DPS) {
            addProcessBuilder("[模块二] 陀螺输出差异在阈值内，认为陀螺正常");
            return 0;
        }

        addProcessBuilder("[模块二] 陀螺输出存在超差，进行星敏陀螺交叉诊断...");
        return crossDiagnoseGyro(currIdx);
    }

    /**
     * 星敏陀螺交叉诊断：将星敏差分角速度、陀螺A、陀螺B各自积分 GYRO_INTEG_FRAMES 帧，
     * 比较三者积分角度差值，判断哪路陀螺输出异常。
     */
    private int crossDiagnoseGyro(int startIdx) {
        int endIdx = Math.min(startIdx + GYRO_INTEG_FRAMES, sampleList.size());
        if (endIdx - startIdx < 2) {
            addProcessBuilder("[模块二] 可用帧数不足，无法进行积分交叉诊断，判定为综合异常");
            return 6;
        }

        // 仅取连续有效帧进行积分（dt 默认按 1s/帧，实际应根据遥测周期调整）
        final double DT_SEC = 1.0;
        double angST  = 0.0; // 星敏差分积分角度 (°)
        double angGA  = 0.0; // 陀螺A积分角度 (°)
        double angGB  = 0.0; // 陀螺B积分角度 (°)

        for (int i = startIdx; i < endIdx - 1; i++) {
            AnomalyLocateParam f0 = sampleList.get(i);
            AnomalyLocateParam f1 = sampleList.get(i + 1);

            // 星敏差分角速度：用相邻帧四元数差得到等效旋转轴角
            if (hasFullQuatA(f0) && hasFullQuatA(f1)) {
                Rotation qA0 = buildRotation(f0.getQA1(), f0.getQA2(), f0.getQA3(), f0.getQA4());
                Rotation qA1 = buildRotation(f1.getQA1(), f1.getQA2(), f1.getQA3(), f1.getQA4());
                if (qA0 != null && qA1 != null) {
                    Rotation dqA = qA0.revert().compose(qA1, RotationConvention.VECTOR_OPERATOR);
                    angST += Math.toDegrees(dqA.getAngle());
                }
            }

            // 陀螺A积分（模长）
            if (hasFullGyroA(f0)) {
                double[] ga = matMul3x3(CMA_INV, new double[]{
                        f0.getWax().doubleValue(), f0.getWay().doubleValue(), f0.getWaz().doubleValue()});
                angGA += Math.sqrt(ga[0] * ga[0] + ga[1] * ga[1] + ga[2] * ga[2]) * DT_SEC;
            }

            // 陀螺B积分（模长）
            if (hasFullGyroB(f0)) {
                double[] gb = matMul3x3(CMB_INV, new double[]{
                        f0.getWbx().doubleValue(), f0.getWby().doubleValue(), f0.getWbz().doubleValue()});
                angGB += Math.sqrt(gb[0] * gb[0] + gb[1] * gb[1] + gb[2] * gb[2]) * DT_SEC;
            }
        }

        addProcessBuilder(String.format("[模块二] 积分(%d帧): Ang_ST=%.4f°, Ang_GyroA=%.4f°, Ang_GyroB=%.4f°",
                endIdx - startIdx, angST, angGA, angGB));

        double diffA = Math.abs(angST - angGA);
        double diffB = Math.abs(angST - angGB);

        if (diffA > THR_GYRO_ANGLE_DEG && diffB <= THR_GYRO_ANGLE_DEG) {
            addProcessBuilder("[模块二] |Ang_ST-Ang_GyroA| 超差 → 陀螺A输出异常");
            return 4;
        } else if (diffB > THR_GYRO_ANGLE_DEG && diffA <= THR_GYRO_ANGLE_DEG) {
            addProcessBuilder("[模块二] |Ang_ST-Ang_GyroB| 超差 → 陀螺B输出异常");
            return 5;
        } else {
            addProcessBuilder("[模块二] 两路陀螺均与星敏差分不一致，无法单独隔离，需人工介入");
            return 6;
        }
    }

    // ========================= 模块三：磁强计异常 =========================

    /**
     * 模块三：磁强计输出异常判定
     * <p>
     * 将两路磁强计读数通过坐标系转换矩阵变换到本体系，
     * 与惯性系磁场（经姿态四元数旋转到本体系）进行夹角比较。
     * </p>
     *
     * @return 0-正常 | 7-磁强计B异常 | 8-磁强计A异常
     */
    private int checkMagnetometerAnomaly(AnomalyLocateParam curr) {
        if (!hasFullMagA(curr) || !hasFullMagB(curr) || !hasFullMagI(curr)) {
            addProcessBuilder("[模块三] 磁强计数据不完整，跳过");
            return 0;
        }

        // MA_b = CTM_A^-1 * TMa
        double[] mab = matMul3x3(CTM_A_INV, new double[]{
                curr.getMagAx().doubleValue(), curr.getMagAy().doubleValue(), curr.getMagAz().doubleValue()});
        // MB_b = CTM_B^-1 * TMb
        double[] mbb = matMul3x3(CTM_B_INV, new double[]{
                curr.getMagBx().doubleValue(), curr.getMagBy().doubleValue(), curr.getMagBz().doubleValue()});

        // 惯性系磁场旋转到本体系（使用当前有效星敏姿态四元数作为 Qbi）
        double[] tmi = {
                curr.getMagIx().doubleValue(), curr.getMagIy().doubleValue(), curr.getMagIz().doubleValue()};
        double[] tmiBody = rotateMagToBody(curr, tmi);

        if (tmiBody == null) {
            addProcessBuilder("[模块三] 无有效姿态四元数用于惯性系磁场变换，跳过");
            return 0;
        }

        double angAb = vectorAngleDeg(mab, mbb);
        double angAi = vectorAngleDeg(tmiBody, mab);
        double angBi = vectorAngleDeg(tmiBody, mbb);

        addProcessBuilder(String.format("[模块三] Ang_ab=%.2f°, Ang_ai=%.2f°, Ang_bi=%.2f°", angAb, angAi, angBi));

        // 逻辑：AB互差超阈 + A与惯性系一致 + B与惯性系不一致 → B异常
        if (angAb > THR_MAG_ANGLE_DEG && angAi < THR_MAG_ANGLE_DEG && angBi > THR_MAG_ANGLE_DEG) {
            addProcessBuilder("[模块三] 磁强计B输出异常（与惯性系夹角超差）");
            return 7;
        }
        // A与惯性系不一致 + B与惯性系一致 → A异常
        if (angAi > THR_MAG_ANGLE_DEG && angBi < THR_MAG_ANGLE_DEG) {
            addProcessBuilder("[模块三] 磁强计A输出异常（与惯性系夹角超差）");
            return 8;
        }

        addProcessBuilder("[模块三] 磁强计数据正常");
        return 0;
    }

    /**
     * 利用当前有效星敏姿态四元数将惯性系磁场矢量旋转到本体系。
     * 优先使用定姿使用标志选择星敏，其次回退到星敏A。
     */
    private double[] rotateMagToBody(AnomalyLocateParam curr, double[] tmiInertial) {
        Rotation attQ = null;
        // 优先使用定姿标志指定的星敏（2=星敏B），否则回退到星敏A
        if (extractCode(curr.getStarSensorFlag()) == 2 && hasFullQuatB(curr)) {
            attQ = buildRotation(curr.getQB1(), curr.getQB2(), curr.getQB3(), curr.getQB4());
        } else if (hasFullQuatA(curr)) {
            attQ = buildRotation(curr.getQA1(), curr.getQA2(), curr.getQA3(), curr.getQA4());
        }
        if (attQ == null) {
            return null;
        }
        // attQ 为本体到惯性的旋转，其逆（revert）可将惯性系矢量旋转至本体系
        Vector3D inertialVec = new Vector3D(tmiInertial[0], tmiInertial[1], tmiInertial[2]);
        Vector3D bodyVec3D = attQ.revert().applyTo(inertialVec);
        return new double[]{bodyVec3D.getX(), bodyVec3D.getY(), bodyVec3D.getZ()};
    }

    // ========================= 模块四：轨道数据异常 =========================

    /**
     * 模块四：轨道数据异常判定
     * <p>
     * 接收由 {@code runArgCalc} 阶段二批量预处理得到的 GNSS 开普勒递推误差结果，
     * 直接判断误差欧拉角（123转序）任意分量是否超过阈值（0.2°）。
     * 远程调用已统一在 runArgCalc 中分批完成，此处不再发起 Feign 请求。
     * </p>
     *
     * @param vo 预处理阶段从缓存取出的递推误差结果，为 null 表示数据不完整或调用失败
     * @return 0-正常/数据不足 | 9-轨道数据异常
     */
    private int checkOrbitAnomaly(GnssOrbitPropagateVO vo) {
        if (vo == null) {
            addProcessBuilder("[模块四] GNSS 数据不完整或预处理调用失败，跳过");
            return 0;
        }
        addProcessBuilder(String.format("[模块四] GNSS轨道误差欧拉角: X=%.4f°, Y=%.4f°, Z=%.4f°",
                vo.getEulerX(), vo.getEulerY(), vo.getEulerZ()));
        if (Math.abs(vo.getEulerX()) > THR_ORBIT_ANGLE_DEG
                || Math.abs(vo.getEulerY()) > THR_ORBIT_ANGLE_DEG
                || Math.abs(vo.getEulerZ()) > THR_ORBIT_ANGLE_DEG) {
            addProcessBuilder("[模块四] GNSS 轨道误差超差 → 当前 GNSS 数据异常");
            return 9;
        }
        addProcessBuilder("[模块四] GNSS 数据正常");
        return 0;
    }

    // ========================= 模块五：执行机构异常 =========================

    /**
     * 模块五：执行机构（动量轮）异常判定
     * <p>
     * 当前输入单仅提供动量轮转速（ZB024~ZB027），以转速数据是否可获取且合理为判断依据。
     * 注意：若后续输入单补充动量轮异常状态字，应优先使用状态字进行判断。
     * </p>
     *
     * @return 0-正常 | 10-动量轮异常
     */
    private int checkActuatorAnomaly(AnomalyLocateParam curr) {
        // 若四路动量轮转速均未上报（null），视为执行机构数据异常
        boolean allNull = curr.getMwXRpm() == null
                && curr.getMwYRpm() == null
                && curr.getMwZRpm() == null
                && curr.getMwSRpm() == null;

        if (allNull) {
            addProcessBuilder("[模块五] 四路动量轮转速数据均缺失，数据不完整，频率不一致的数据，直接跳过");
            return 0;
        }

        // 若任意轮转速为 0（已接通但停转），视为该轮异常
        boolean anyZero = isZeroRpm(curr.getMwXRpm())
                || isZeroRpm(curr.getMwYRpm())
                || isZeroRpm(curr.getMwZRpm())
                || isZeroRpm(curr.getMwSRpm());

        if (anyZero) {
            addProcessBuilder("[模块五] 存在动量轮转速为零，判定动量轮异常导致");
            return 10;
        }

        addProcessBuilder(String.format("[模块五] 动量轮转速 X=%s Y=%s Z=%s S=%s rpm，正常",
                fmtBd(curr.getMwXRpm()), fmtBd(curr.getMwYRpm()),
                fmtBd(curr.getMwZRpm()), fmtBd(curr.getMwSRpm())));
        return 0;
    }

    // ========================= 工具方法 =========================

    /**
     * 判断是否为"ZC-only行"：拥有ZC类参数（星敏四元数/定姿标志/停控原因）但不含其他遥测参数。
     * ZC参数与其余参数采样频率不一致，ZC-only行需合并后删除。
     */
    private static boolean isZcOnlyRow(AnomalyLocateParam p) {
        boolean hasZcData = p.getStopControlReason() != null
                || p.getQA1() != null || p.getQA2() != null || p.getQA3() != null || p.getQA4() != null
                || p.getQB1() != null || p.getQB2() != null || p.getQB3() != null || p.getQB4() != null
                || p.getStarSensorFlag() != null;
        boolean hasOtherData = p.getWax() != null || p.getWay() != null || p.getWaz() != null
                || p.getWbx() != null || p.getWby() != null || p.getWbz() != null
                || p.getGnssPosX() != null || p.getGnssPosY() != null || p.getGnssPosZ() != null
                || p.getGnssVelX() != null || p.getGnssVelY() != null || p.getGnssVelZ() != null
                || p.getGnssTimeSec() != null
                || p.getMwXRpm() != null || p.getMwYRpm() != null
                || p.getMwZRpm() != null || p.getMwSRpm() != null
                || p.getMagAx() != null || p.getMagAy() != null || p.getMagAz() != null
                || p.getMagBx() != null || p.getMagBy() != null || p.getMagBz() != null
                || p.getMagIx() != null || p.getMagIy() != null || p.getMagIz() != null
                || p.getW0() != null;
        return hasZcData && !hasOtherData;
    }

    /**
     * 将 source 中的ZC字段合并到 target，仅在 target 对应字段为 null 时才写入，不覆盖已有值。
     */
    private static void mergeZcData(AnomalyLocateParam source, AnomalyLocateParam target) {
        if (target.getStopControlReason() == null) target.setStopControlReason(source.getStopControlReason());
        if (target.getQA1() == null) target.setQA1(source.getQA1());
        if (target.getQA2() == null) target.setQA2(source.getQA2());
        if (target.getQA3() == null) target.setQA3(source.getQA3());
        if (target.getQA4() == null) target.setQA4(source.getQA4());
        if (target.getQB1() == null) target.setQB1(source.getQB1());
        if (target.getQB2() == null) target.setQB2(source.getQB2());
        if (target.getQB3() == null) target.setQB3(source.getQB3());
        if (target.getQB4() == null) target.setQB4(source.getQB4());
        if (target.getStarSensorFlag() == null) target.setStarSensorFlag(source.getStarSensorFlag());
    }

    /**
     * 从遥测翻译值中提取前缀数字编码。
     * <p>
     * 遥测参数经过数据库翻译后为 "编码-描述" 格式，例如 "1-偏差角超差"、"2-星敏B"。
     * 本方法提取破折号前的整数部分，无法解析时返回 -1。
     * </p>
     */
    private static int extractCode(String codedValue) {
        if (codedValue == null || codedValue.isBlank()) {
            return -1;
        }
        int dashIdx = codedValue.indexOf('-');
        String numPart = (dashIdx > 0 ? codedValue.substring(0, dashIdx) : codedValue).trim();
        try {
            return Integer.parseInt(numPart);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * 构造 Rotation（标量在前 q0, q1, q2, q3），BigDecimal 重载，自动归一化，失败返回 null。
     * 遥测数据以 BigDecimal 存储，传入前无需手动转换。
     */
    private static Rotation buildRotation(BigDecimal q0, BigDecimal q1, BigDecimal q2, BigDecimal q3) {
        if (q0 == null || q1 == null || q2 == null || q3 == null) {
            return null;
        }
        return buildRotation(q0.doubleValue(), q1.doubleValue(), q2.doubleValue(), q3.doubleValue());
    }

    /**
     * 构造 Rotation（标量在前 q0, q1, q2, q3），double 重载，用于固定安装参数常量。
     */
    private static Rotation buildRotation(double q0, double q1, double q2, double q3) {
        try {
            return new Rotation(q0, q1, q2, q3, true);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 将四元数对应的旋转转换为 123 转序（X→Y→Z）欧拉角，单位：°。
     */
    private static double[] toEuler123Deg(Rotation r) {
        try {
            double[] angles = r.getAngles(RotationOrder.XYZ, RotationConvention.VECTOR_OPERATOR);
            return new double[]{
                Math.toDegrees(angles[0]),
                Math.toDegrees(angles[1]),
                Math.toDegrees(angles[2])
            };
        } catch (Exception e) {
            return new double[]{0.0, 0.0, 0.0};
        }
    }

    /** 3x3 矩阵与三维向量相乘 */
    private static double[] matMul3x3(double[][] m, double[] v) {
        return new double[]{
            m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
            m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
            m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2]
        };
    }

    /** 计算两个三维向量间的夹角（°）。若任一为零向量则返回 0.0 */
    private static double vectorAngleDeg(double[] a, double[] b) {
        try {
            Vector3D va = new Vector3D(a[0], a[1], a[2]);
            Vector3D vb = new Vector3D(b[0], b[1], b[2]);
            if (va.getNorm() < 1e-12 || vb.getNorm() < 1e-12) {
                return 0.0;
            }
            return Math.toDegrees(Vector3D.angle(va, vb));
        } catch (Exception e) {
            return 0.0;
        }
    }

    /** 判断欧拉角数组是否所有分量绝对值均小于阈值 */
    private static boolean allAbsBelow(double[] eul, double threshold) {
        for (double v : eul) {
            if (Math.abs(v) >= threshold) return false;
        }
        return true;
    }

    /** 判断欧拉角数组是否存在某分量绝对值大于阈值 */
    private static boolean anyAbsAbove(double[] eul, double threshold) {
        for (double v : eul) {
            if (Math.abs(v) > threshold) return true;
        }
        return false;
    }

    private static boolean isZeroRpm(BigDecimal rpm) {
        return rpm != null && rpm.abs().compareTo(BigDecimal.ONE) < 0;
    }

    /** BigDecimal 格式化为一位小数字符串，null 时返回 "null" */
    private static String fmtBd(BigDecimal v) {
        return v == null ? "null" : String.format("%.1f", v.doubleValue());
    }

    private static String fmt3(double[] arr) {
        return String.format("[%.3f, %.3f, %.3f]°", arr[0], arr[1], arr[2]);
    }

    // ---------- 数据完整性检查 ----------

    private static boolean hasFullQuatA(AnomalyLocateParam p) {
        return p.getQA1() != null && p.getQA2() != null && p.getQA3() != null && p.getQA4() != null;
    }

    private static boolean hasFullQuatB(AnomalyLocateParam p) {
        return p.getQB1() != null && p.getQB2() != null && p.getQB3() != null && p.getQB4() != null;
    }

    private static boolean hasFullGyroA(AnomalyLocateParam p) {
        return p.getWax() != null && p.getWay() != null && p.getWaz() != null;
    }

    private static boolean hasFullGyroB(AnomalyLocateParam p) {
        return p.getWbx() != null && p.getWby() != null && p.getWbz() != null;
    }

    private static boolean hasFullMagA(AnomalyLocateParam p) {
        return p.getMagAx() != null && p.getMagAy() != null && p.getMagAz() != null;
    }

    private static boolean hasFullMagB(AnomalyLocateParam p) {
        return p.getMagBx() != null && p.getMagBy() != null && p.getMagBz() != null;
    }

    private static boolean hasFullMagI(AnomalyLocateParam p) {
        return p.getMagIx() != null && p.getMagIy() != null && p.getMagIz() != null;
    }

    private static boolean hasFullGnss(AnomalyLocateParam p) {
        return p.getGnssPosX() != null && p.getGnssPosY() != null && p.getGnssPosZ() != null
                && p.getGnssVelX() != null && p.getGnssVelY() != null && p.getGnssVelZ() != null
                && p.getGnssTimeSec() != null;
    }
}
