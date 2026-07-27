package com.ht.cloud.thread.algCalc;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.algCalc.FillResult;
import com.ht.cloud.model.bo.algCalc.ParamMappingReflectUtil;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.vo.orekitCalc.SunVectorJ2000VO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 太敏数据诊断算法
 * <p>
 * 根据算法类型（algorithmType）执行对应的单路诊断：
 * <ul>
 *   <li>{@code SUN_SENSOR_CROSS_DIAGNOSIS(21)}：太敏 A、B 交叉诊断 —— 比较两台太敏测量矢量夹角 Ang_AB</li>
 *   <li>{@code SUN_SENSOR_A_DIAGNOSIS(22)}：太敏 A 单独诊断 —— 比较太敏A测量矢量与惯性系太阳矢量夹角 Ang_Ai</li>
 *   <li>{@code SUN_SENSOR_B_DIAGNOSIS(23)}：太敏 B 单独诊断 —— 比较太敏B测量矢量与惯性系太阳矢量夹角 Ang_Bi</li>
 * </ul>
 * </p>
 * <p>
 * <b>结果含义：</b><br>
 * {@code 0} — 正常（所有帧均未超差）；非零值 — 首次超差帧对应的夹角（°，BigDecimal 精度）
 * </p>
 */
@Slf4j
public class SunSensorCrossDiagnosisCalculator extends ArgCalcBase {

    // ======================= 阈值常量 =======================
    /** 太阳矢量夹角异常阈值（°），暂定 15° */
    private static final double THR_ANGLE_DEG = 15.0;

    // ======================= 安装矩阵 =======================
    /**
     * 当前卫星(型号)对应的太敏安装矩阵。
     * 由 RAlgorithmSatelliteServiceImpl 批量查询卫星扩展表(b_satellite_ext, type=SUN_SENSOR_MATRIX)
     * 后通过 AlgorithmCalcDTO.sunSensorMatrix 注入，构造时从 DTO 取出。
     * <p>DTO 未提供(数据库未配置该卫星)时为 null：
     * <ul>
     *   <li>QUERY_BATCH(回调/定时)：在 RAlgorithmSatelliteServiceImpl.executeAlgorithmTasksWithResult
     *       调用算法前已校验并抛出 InvalidParamException，不会走到此处。</li>
     *   <li>NORMAL(页面调用)：由 {@link #runCalc()} 拦截，写入过程数据"安装矩阵不存在"并记结果 99。</li>
     * </ul>
     * </p>
     */
    private final double[][] cSensor;

    private List<SunSensorParam> sampleList = new ArrayList<>();

    public SunSensorCrossDiagnosisCalculator(AlgorithmCalcDTO calcDTO) {
        super(calcDTO);
        double[][] matrix = calcDTO.getSunSensorMatrix();
        this.cSensor = (matrix != null && matrix.length == 3) ? matrix : null;
    }

    /**
     * 重写入口：安装矩阵不存在时不进入实际计算（仅 NORMAL 页面调用路径会到达，记结果 99 并把"安装矩阵不存在"写入数据库表过程数据字段）。
     * QUERY_BATCH 路径在调用算法前已校验并抛 InvalidParamException，不会走到这里。
     */
    @Override
    public List<BParamData> runCalc() {
        if (cSensor == null) {
            addProcessBuilder("安装矩阵不存在");
            setCalcResult(BigDecimal.valueOf(99));
            return saveRecordAndPush();
        }
        return super.runCalc();
    }

    /**
     * QUERY_BATCH 模式下不记录过程数据（多帧场景过程日志会爆炸）。
     */
    @Override
    protected void addProcessBuilder(String calcInfo) {
        if (AlgorithmCalcTypeEnum.QUERY_BATCH.equals(getAlgorithmCalcType())) {
            return;
        }
        super.addProcessBuilder(calcInfo);
    }

    // ========================= 遥测参数映射实体 =========================

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public class SunSensorParam {

        // ---------- 太敏 A 测量角（原始字符串，格式如 "45.32度"） ----------
        @Alias("ZB001_太敏A测量的α") private String alphaAStr;
        @Alias("ZB002_太敏A测量的β") private String betaAStr;

        // ---------- 太敏 B 测量角（原始字符串，格式如 "45.32度"） ----------
        @Alias("ZB003_太敏B测量的α") private String alphaBStr;
        @Alias("ZB004_太敏B测量的β") private String betaBStr;

        // ---------- 去除"度"后解析的 BigDecimal，供算法使用 ----------
        private BigDecimal alphaA;
        private BigDecimal betaA;
        private BigDecimal alphaB;
        private BigDecimal betaB;

        /** 将带单位后缀的原始字符串解析并填充到对应 BigDecimal 字段 */
        public void parseDegreeFields() {
            this.alphaA          = parseUnit(alphaAStr,          "度");
            this.betaA           = parseUnit(betaAStr,           "度");
            this.alphaB          = parseUnit(alphaBStr,          "度");
            this.betaB           = parseUnit(betaBStr,           "度");
            this.satelliteTimeSec = parseUnit(satelliteTimeSecStr, "s");
        }

        private static BigDecimal parseUnit(String val, String unit) {
            if (val == null || val.isBlank()) {
                return null;
            }
            String cleaned = val.replace(unit, "").trim();
            try {
                return new BigDecimal(cleaned);
            } catch (NumberFormatException e) {
                return null;
            }
        }

        // B22：太敏A数据有效性（1-有效）
        @Alias("ZB048_B22：太敏A数据有效性") private String validA;
        // B21：太敏B数据有效性（1-有效）
        @Alias("ZB049_B21：太敏B数据有效性") private String validB;

        // ---------- 闭环控制使用的四元数（标量在前 q0,q1,q2,q3） ----------
        @Alias("ZA032_闭环控制使用的四元数q0") private BigDecimal q0;
        @Alias("ZA033_闭环控制使用的四元数q1") private BigDecimal q1;
        @Alias("ZA034_闭环控制使用的四元数q2") private BigDecimal q2;
        @Alias("ZA035_闭环控制使用的四元数q3") private BigDecimal q3;

        // B2-B0：定姿标志（2-星敏|3-双星敏|4-星敏滤波|5-双星敏滤波 才触发单独诊断）
        @Alias("ZA023_B2-B0：定姿标志") private String attitudeFlag;

        // 星上时间秒值（原始字符串，格式如 "123.45s"）
        @Alias("YY001_星上时间秒值") private String satelliteTimeSecStr;
        // 去除"s"后解析的 BigDecimal，供算法使用
        private BigDecimal satelliteTimeSec;

        /** 遥测包实际采样时刻（由 BParamData.satelliteTime 赋值，UTC+8） */
        private LocalDateTime satelliteTime;

        /** 原始 satelliteTime Timestamp，用于 QUERY_BATCH 帧结果直接复用，避免时区往返偏移 */
        private java.sql.Timestamp satelliteTimeTs;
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
                    SunSensorParam param = new SunSensorParam();
                    FillResult result = ParamMappingReflectUtil.fillParamObject(param, paramDataList, getParamMappingItemList());
                    if (!result.isEmpty()) {
                        java.sql.Timestamp rawTs = paramDataList.getFirst().getSatelliteTime();
                        param.setSatelliteTime(rawTs.toLocalDateTime());
                        param.setSatelliteTimeTs(rawTs);
                        sampleList.add(param);
                    }
                });
    }

    @Override
    protected void runArgCalc() {
        AlgorithmTypeEnum algorithmType = getAlgorithmVo().getAlgorithmType();
        addProcessBuilder("算法类型：" + algorithmType.getDesc());

        if (sampleList.isEmpty()) {
            addProcessBuilder("无有效遥测数据，跳过计算");
            setCalcResult(BigDecimal.ZERO);
            return;
        }

        sampleList.sort(Comparator.comparing(SunSensorParam::getSatelliteTime));

        // ---- 清洗：将带"度"后缀的原始字符串解析为 BigDecimal ----
        sampleList.forEach(SunSensorParam::parseDegreeFields);

        // ---- 频率对齐阶段1：将后一条有完整太敏数据的帧同步到前面缺少太敏数据的帧 ----
        List<SunSensorParam> pendingFill = new ArrayList<>();
        for (SunSensorParam param : sampleList) {
            if (hasFullSunSensorGroup(param)) {
                for (SunSensorParam p : pendingFill) {
                    p.setAlphaA(param.getAlphaA());
                    p.setBetaA(param.getBetaA());
                    p.setAlphaB(param.getAlphaB());
                    p.setBetaB(param.getBetaB());
                    p.setValidA(param.getValidA());
                    p.setValidB(param.getValidB());
                }
                if (!pendingFill.isEmpty()) {
                    addProcessBuilder(String.format("[频率对齐] 将 %s 的太敏数据同步到前 %d 帧",
                            param.getSatelliteTime(), pendingFill.size()));
                }
                pendingFill.clear();
            } else {
                pendingFill.add(param);
            }
        }

        // ---- 频率对齐阶段2：删除太敏数据或姿态数据全部缺失的无效帧 ----
        int beforeSize = sampleList.size();
        sampleList.removeIf(p -> missAllSunSensorGroup(p) || missAllAttitudeGroup(p));
        int removedCount = beforeSize - sampleList.size();
        if (removedCount > 0) {
            addProcessBuilder(String.format("[频率对齐] 删除 %d 条无效帧（太敏或姿态数据全部缺失）", removedCount));
        }
        if (sampleList.isEmpty()) {
            addProcessBuilder("[频率对齐] 对齐后无有效帧，跳过计算");
            setCalcResult(BigDecimal.ZERO);
            return;
        }

       /* sampleList.clear();
        SunSensorParam sunSensorParam = new SunSensorParam();
        sunSensorParam.setQ0(new BigDecimal(0.331668996));
        sunSensorParam.setQ1(new BigDecimal(-0.71436399));
        sunSensorParam.setQ2(new BigDecimal(0.327700996));
        sunSensorParam.setQ3(new BigDecimal(0.521760993));
        sunSensorParam.setAlphaA(new BigDecimal(2.23153107380494));
        sunSensorParam.setAlphaB(new BigDecimal(-1.193893539));
        sunSensorParam.setBetaA(new BigDecimal(11.7216418876778));
        sunSensorParam.setBetaB(new BigDecimal(1.14018053770997));
        sunSensorParam.setValidA("1-有效");
        sunSensorParam.setValidB("1-有效");
        sunSensorParam.setSatelliteTimeSec(new BigDecimal(297748801));
        sunSensorParam.setSatelliteTime(LocalDateTime.of(2026,6,9,4,0,1));
        sunSensorParam.setAttitudeFlag("2-星敏");
        sampleList.add(sunSensorParam);*/

        // ---- 阶段一：预处理 - 本地计算所有帧的 J2000 太阳矢量（太敏A/B单独诊断需要） ----
        // 原 Feign 远程调用 sat-space-dynamics 由 Orekit 计算太阳矢量，存在网络开销与 Orekit 大内存占用；
        // 改为本地 SunVectorJ2000Calculator（基于 J2000 平均轨道根数的简化开普勒传播，无第三方依赖），
        // 精度 ~0.01°~0.03°，远低于太敏诊断阈值 15°。
        Map<Integer, SunVectorJ2000VO> sunVectorCache = new HashMap<>();
        boolean needSunVector = AlgorithmTypeEnum.SUN_SENSOR_A_DIAGNOSIS.equals(algorithmType)
                || AlgorithmTypeEnum.SUN_SENSOR_B_DIAGNOSIS.equals(algorithmType);
        if (needSunVector) {
            int requested = 0;
            for (int i = 0; i < sampleList.size(); i++) {
                SunSensorParam p = sampleList.get(i);
                if (hasFullQuat(p) && p.getSatelliteTime() != null) {
                    requested++;
                    try {
                        SunVectorJ2000VO vo = SunVectorJ2000Calculator.calc(p.getSatelliteTime());
                        if (vo != null) {
                            sunVectorCache.put(i, vo);
                        }
                    } catch (Exception e) {
                        log.error("[太敏诊断-预处理] 第 {} 帧J2000太阳矢量本地计算失败：{}", i, e.getMessage(), e);
                    }
                }
            }
            addProcessBuilder(String.format("[预处理] 共 %d 帧本地计算J2000太阳矢量，成功 %d 条",
                    requested, sunVectorCache.size()));
        }

        // ---- 阶段二：主循环诊断，按 algorithmType 执行对应单路诊断 ----
        boolean isQueryBatch = AlgorithmCalcTypeEnum.QUERY_BATCH.equals(getAlgorithmCalcType());
        BigDecimal faultAngle = BigDecimal.ZERO;
        for (int i = 0; i < sampleList.size(); i++) {
            SunVectorJ2000VO sunVO = sunVectorCache.get(i);
            BigDecimal angle = diagnoseFrameByType(algorithmType, sampleList.get(i), sunVO);
            if (isQueryBatch) {
                // QUERY_BATCH：每帧都产一条结果，复用原始 Timestamp 避免时区偏移
                addFrameResult(sampleList.get(i).getSatelliteTimeTs(), angle);
            } else if (angle.compareTo(BigDecimal.ZERO) > 0) {
                // NORMAL：首超即停，保持实时推送语义
                faultAngle = angle;
                break;
            }
        }

        if (isQueryBatch) {
            // calcResult 取首个超差角度作为兜底
            faultAngle = frameResultList.stream()
                    .map(BParamData::getParamValue)
                    .filter(v -> v > 0)
                    .findFirst()
                    .map(BigDecimal::valueOf)
                    .orElse(BigDecimal.ZERO);
        }

        if (faultAngle.compareTo(BigDecimal.ZERO) == 0) {
            addProcessBuilder("=== 诊断汇总 === 结果=0，正常");
        } else {
            addProcessBuilder(String.format("=== 诊断汇总 === 异常，超差角度=%.4f°", faultAngle.doubleValue()));
        }
        setCalcResult(faultAngle);
    }

    // ========================= 核心诊断逻辑 =========================

    /**
     * 按 algorithmType 对单帧遥测数据执行对应的太敏诊断。
     * <ul>
     *   <li>{@code SUN_SENSOR_CROSS_DIAGNOSIS(21)}：计算太敏A/B夹角 Ang_AB</li>
     *   <li>{@code SUN_SENSOR_A_DIAGNOSIS(22)}：计算太敏A与惯性系夹角 Ang_Ai</li>
     *   <li>{@code SUN_SENSOR_B_DIAGNOSIS(23)}：计算太敏B与惯性系夹角 Ang_Bi</li>
     * </ul>
     *
     * @param algorithmType 算法类型枚举
     * @param param         当前帧遥测参数
     * @param sunVO         预处理阶段从缓存取出的 J2000 太阳矢量，null 表示不可用
     * @return 正常返回 {@code BigDecimal.ZERO}，超差返回对应夹角（°）
     */
    private BigDecimal diagnoseFrameByType(AlgorithmTypeEnum algorithmType, SunSensorParam param, SunVectorJ2000VO sunVO) {
        boolean validA = isValid(param.getValidA());
        boolean validB = isValid(param.getValidB());
        boolean starAttitude = isStarSensorAttitude(param.getAttitudeFlag());

        if (AlgorithmTypeEnum.SUN_SENSOR_CROSS_DIAGNOSIS.equals(algorithmType)) {
            // 太敏A/B交叉诊断
            double[] sbA = computeSensorBodyVector(param.getAlphaA(), param.getBetaA(), "太敏A");
            double[] sbB = computeSensorBodyVector(param.getAlphaB(), param.getBetaB(), "太敏B");
            if (validA && validB && sbA != null && sbB != null) {
                double angAB = acosDeg(dotProduct(sbA, sbB));
                addProcessBuilder(String.format("[交叉诊断] Ang_AB=%.4f°，阈值=%.1f°", angAB, THR_ANGLE_DEG));
                if (angAB > THR_ANGLE_DEG) {
                    addProcessBuilder("报警：太敏A,B交叉诊断异常，Ang_AB=" + String.format("%.4f°", angAB));
                    return BigDecimal.valueOf(angAB).setScale(SCALE, java.math.RoundingMode.HALF_UP);
                }
            } else {
                addProcessBuilder(String.format("[交叉诊断] 跳过（validA=%b sbA=%s validB=%b sbB=%s）",
                        validA, sbA != null ? "有效" : "空", validB, sbB != null ? "有效" : "空"));
            }

        } else if (AlgorithmTypeEnum.SUN_SENSOR_A_DIAGNOSIS.equals(algorithmType)) {
            // 太敏A单独诊断
            double[] sbA = computeSensorBodyVector(param.getAlphaA(), param.getBetaA(), "太敏A");
            double[] sbi = computeInertialSunInBody(param, sunVO);
            if (validA && starAttitude && sbA != null && sbi != null) {
                double angAi = acosDeg(dotProduct(sbA, sbi));
                addProcessBuilder(String.format("[太敏A诊断] Ang_Ai=%.4f°，阈值=%.1f°", angAi, THR_ANGLE_DEG));
                if (angAi > THR_ANGLE_DEG) {
                    addProcessBuilder("报警：太敏A诊断异常，Ang_Ai=" + String.format("%.4f°", angAi));
                    return BigDecimal.valueOf(angAi).setScale(SCALE, java.math.RoundingMode.HALF_UP);
                }
            } else {
                addProcessBuilder(String.format("[太敏A诊断] 跳过（validA=%b starAtt=%b sbA=%s sbi=%s）",
                        validA, starAttitude, sbA != null ? "有效" : "空", sbi != null ? "有效" : "空"));
            }

        } else if (AlgorithmTypeEnum.SUN_SENSOR_B_DIAGNOSIS.equals(algorithmType)) {
            // 太敏B单独诊断
            double[] sbB = computeSensorBodyVector(param.getAlphaB(), param.getBetaB(), "太敏B");
            double[] sbi = computeInertialSunInBody(param, sunVO);
            if (validB && starAttitude && sbB != null && sbi != null) {
                double angBi = acosDeg(dotProduct(sbB, sbi));
                addProcessBuilder(String.format("[太敏B诊断] Ang_Bi=%.4f°，阈值=%.1f°", angBi, THR_ANGLE_DEG));
                if (angBi > THR_ANGLE_DEG) {
                    addProcessBuilder("报警：太敏B诊断异常，Ang_Bi=" + String.format("%.4f°", angBi));
                    return BigDecimal.valueOf(angBi).setScale(SCALE, java.math.RoundingMode.HALF_UP);
                }
            } else {
                addProcessBuilder(String.format("[太敏B诊断] 跳过（validB=%b starAtt=%b sbB=%s sbi=%s）",
                        validB, starAttitude, sbB != null ? "有效" : "空", sbi != null ? "有效" : "空"));
            }
        } else {
            addProcessBuilder("未知算法类型：" + algorithmType);
        }

        return BigDecimal.ZERO;
    }

    // ========================= 计算工具方法 =========================

    /**
     * 由太敏测量角（alpha, beta，单位°）计算本体系太阳矢量 Sb = C^T * S。
     * <ol>
     *   <li>S = [tan(α), tan(β), 1]，然后归一化</li>
     *   <li>Sb = C^T * S</li>
     * </ol>
     * 任一角度为 null 时返回 null。
     */
    private double[] computeSensorBodyVector(BigDecimal alpha, BigDecimal beta, String label) {
        if (alpha == null || beta == null) {
            return null;
        }
        double alphaDeg = alpha.doubleValue();
        double betaDeg  = beta.doubleValue();

        double[] s = {
            Math.tan(Math.toRadians(alphaDeg)),
            Math.tan(Math.toRadians(betaDeg)),
            1.0
        };
        s = normalize(s);

        // Sb = C^T * s
        double[] sb = matMulTranspose3x3(cSensor, s);
        addProcessBuilder(String.format("[预处理] %s: alpha=%.4f° beta=%.4f° Sb=[%.6f, %.6f, %.6f]",
                label, alphaDeg, betaDeg, sb[0], sb[1], sb[2]));
        return sb;
    }

    /**
     * 使用预处理阶段缓存的 J2000 太阳矢量，通过姿态四元数旋转到本体系得到 Sbi。
     * <ol>
     *   <li>Si 已由 SunVectorJ2000Calculator 本地计算预取（归一化单位矢量）</li>
     *   <li>四元数约定：scalar-last [qx, qy, qz, qs]，表示 Qib（惯性系→本体系）</li>
     *   <li>Sbi = Qib* ⊗ Si ⊗ Qib（即 revert().applyTo()）</li>
     *   <li>对 Sbi 归一化</li>
     * </ol>
     * sunVO 为 null 或四元数不完整时返回 null。
     */
    private double[] computeInertialSunInBody(SunSensorParam param, SunVectorJ2000VO sunVO) {
        if (sunVO == null) {
            addProcessBuilder("[核心计算] J2000 太阳矢量缓存为空，跳过");
            return null;
        }
        if (!hasFullQuat(param)) {
            addProcessBuilder("[核心计算] 姿态四元数缺失，跳过");
            return null;
        }

        double[] si = { sunVO.getX(), sunVO.getY(), sunVO.getZ() };

        // 四元数约定：scalar-last [qx, qy, qz, qs]，表示 Qib（惯性系→本体系）
        // v_body = Qib* ⊗ v_inertial ⊗ Qib（手写实现，等价于 commons-math3 的 revert().applyTo()）
        double[] rotated = rotateVectorByQuaternionConjugate(si,
                param.getQ0().doubleValue(),  // qx
                param.getQ1().doubleValue(),  // qy
                param.getQ2().doubleValue(),  // qz
                param.getQ3().doubleValue()); // qs
        if (rotated == null) {
            addProcessBuilder("[核心计算] 四元数模长为零，跳过");
            return null;
        }
        double[] sbi = normalize(rotated);

        addProcessBuilder(String.format("[核心计算] Si=[%.6f,%.6f,%.6f]  Sbi=[%.6f,%.6f,%.6f]",
                si[0], si[1], si[2], sbi[0], sbi[1], sbi[2]));
        return sbi;
    }

    // ========================= 判断工具方法 =========================

    /**
     * 判断太敏数据有效性标志是否为有效（编码=1）。
     * 遥测翻译值格式为 "1-有效" 或直接为 "1"。
     */
    private static boolean isValid(String validFlag) {
        return extractCode(validFlag) == 1;
    }

    /**
     * 判断定姿标志是否为星敏参与定姿类型（编码 2/3/4/5）。
     * 2-星敏|3-双星敏|4-星敏滤波|5-双星敏滤波
     */
    private static boolean isStarSensorAttitude(String attFlag) {
        int code = extractCode(attFlag);
        return code == 2 || code == 3 || code == 4 || code == 5;
    }

    /**
     * 从遥测翻译值中提取前缀整数编码（格式为 "编码-描述"，如 "1-有效"）。
     * 无法解析时返回 -1。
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

    private static boolean hasFullQuat(SunSensorParam p) {
        return p.getQ0() != null && p.getQ1() != null && p.getQ2() != null && p.getQ3() != null;
    }

    /** 检查太敏数据组（频率A）是否完整（alphaA/betaA/alphaB/betaB/validA/validB 均非 null） */
    private static boolean hasFullSunSensorGroup(SunSensorParam p) {
        return p.getAlphaA() != null && p.getBetaA() != null
                && p.getAlphaB() != null && p.getBetaB() != null
                && p.getValidA() != null && p.getValidB() != null;
    }

    /** 检查太敏数据组（频率A）是否全部缺失 */
    private static boolean missAllSunSensorGroup(SunSensorParam p) {
        return p.getAlphaA() == null && p.getBetaA() == null
                && p.getAlphaB() == null && p.getBetaB() == null
                && p.getValidA() == null && p.getValidB() == null;
    }

    /** 检查姿态数据组（频率B）是否全部缺失（q0/q1/q2/q3/attitudeFlag 均为 null） */
    private static boolean missAllAttitudeGroup(SunSensorParam p) {
        return p.getQ0() == null && p.getQ1() == null
                && p.getQ2() == null && p.getQ3() == null
                && p.getAttitudeFlag() == null;
    }

    // ========================= 数学工具方法 =========================

    /**
     * 手写四元数-矢量旋转，等价于 Commons Math3 的
     * {@code new Rotation(qs, qx, qy, qz, true).revert().applyTo(v)}。
     * <p>四元数约定：scalar-last [qx, qy, qz, qs]。计算 v' = Q* ⊗ v ⊗ Q（Q 为单位四元数时 Q* = Q^(-1)）。</p>
     * <p>对单位四元数 q=(qv,qs)，公式展开为：
     * v' = v + 2·(qv × (qv × v)) − 2·qs·(qv × v)</p>
     *
     * @param v  待旋转的三维矢量（不会被修改）
     * @param qx 四元数 x 分量
     * @param qy 四元数 y 分量
     * @param qz 四元数 z 分量
     * @param qs 四元数标量分量（scalar-last 约定下为最后一项）
     * @return 旋转后的矢量；若四元数模长接近 0 则返回 null
     */
    private static double[] rotateVectorByQuaternionConjugate(double[] v,
                                                              double qx, double qy, double qz, double qs) {
        // 归一化四元数（与 Rotation 构造器 needsNormalization=true 行为一致）
        double qNorm = Math.sqrt(qx * qx + qy * qy + qz * qz + qs * qs);
        if (qNorm < 1e-12) {
            return null;
        }
        qx /= qNorm;
        qy /= qNorm;
        qz /= qNorm;
        qs /= qNorm;

        double vx = v[0], vy = v[1], vz = v[2];

        // c1 = qv × v
        double c1x = qy * vz - qz * vy;
        double c1y = qz * vx - qx * vz;
        double c1z = qx * vy - qy * vx;

        // c2 = qv × (qv × v)
        double c2x = qy * c1z - qz * c1y;
        double c2y = qz * c1x - qx * c1z;
        double c2z = qx * c1y - qy * c1x;

        // v' = v + 2·c2 − 2·qs·c1
        return new double[] {
            vx + 2.0 * (c2x - qs * c1x),
            vy + 2.0 * (c2y - qs * c1y),
            vz + 2.0 * (c2z - qs * c1z)
        };
    }

    /**
     * 将矢量 v 归一化为单位矢量。若模长接近零则原样返回（避免除零）。
     */
    private static double[] normalize(double[] v) {
        double norm = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (norm < 1e-12) {
            return v;
        }
        return new double[]{ v[0] / norm, v[1] / norm, v[2] / norm };
    }

    /** 3x3 矩阵转置后与三维列向量相乘：result[i] = Σ_j m[j][i] * v[j] */
    private static double[] matMulTranspose3x3(double[][] m, double[] v) {
        return new double[]{
            m[0][0] * v[0] + m[1][0] * v[1] + m[2][0] * v[2],
            m[0][1] * v[0] + m[1][1] * v[1] + m[2][1] * v[2],
            m[0][2] * v[0] + m[1][2] * v[1] + m[2][2] * v[2]
        };
    }

    /** 三维向量点积 */
    private static double dotProduct(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    /**
     * 计算两单位向量夹角（°）。
     * 对 dot 值做 clamp 防止浮点误差导致 acos 返回 NaN。
     */
    private static double acosDeg(double dot) {
        double clamped = Math.max(-1.0, Math.min(1.0, dot));
        return Math.toDegrees(Math.acos(clamped));
    }
}
