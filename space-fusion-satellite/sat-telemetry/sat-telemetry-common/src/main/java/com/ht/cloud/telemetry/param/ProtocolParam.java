package com.ht.cloud.telemetry.param;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.enums.ProcIdTypeEnum;
import com.ht.cloud.telemetry.ParamProcessCache;
import com.ht.cloud.utils.*;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.RadixEnum;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;
import lombok.*;
import lombok.extern.slf4j.Slf4j;

import java.sql.Timestamp;
import java.util.List;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud-custom-package
 * @description: 根据解析协议解析的遥测参数
 * @author: JiachengLai
 * @create: 2022-07-13
 **/
@Slf4j
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ProtocolParam {
    /**
     * 遥测参数
     */
    private BParam param;

    /**
     * 构建根据解析协议解析的遥测参数对象
     *
     * @param param 遥测参数
     */
    public static ProtocolParam make(BParam param) {
        return new ProtocolParam(param);
    }

    /**
     * 获取参数源码值（未与掩码值相与）
     *
     * @param param 遥测参数配置
     * @param data  遥测包数据（hex）
     * @return 未与掩码值相与的源码值（十六进制）
     */
    public static byte[] extractUnmaskedRawValue(BParam param, byte[] data) {
        return ByteUtil.subByLength(data, param.getParaOffset(), param.getParaLen());
    }

    /**
     * 获取掩码后rawValue
     */
    public static byte[] maskRawValue(BParam param, byte[] rawValueBytes) {
        /* 判断是否需要掩码 */
        if (!param.getNeedMask()) {
            // 无需掩码直接返回
            return rawValueBytes;
        }

        /* 进行掩码操作 */
        final byte[] maskBytes = param.getParaMaskBytes();
        // 为结果创建一个新的字节数组
        byte[] maskedBytes = new byte[rawValueBytes.length];

        // 应用掩码，直接按字节进行掩码处理
        for (int i = 0; i < rawValueBytes.length; i++) {
            maskedBytes[i] = (byte) (rawValueBytes[i] & maskBytes[i]);
        }

        // 右移操作
        return ByteUtil.shiftRight(maskedBytes, param.getMaskedRightShiftNum());
    }

    /**
     * 参数解析
     */
    public BParamData unpack(Long taskId, DelayFlagEnum delayFlag,
                             byte[] data,
                             Timestamp satelliteTime, Timestamp insertTime) throws Exception {
        return unpack(taskId, delayFlag, data, satelliteTime, insertTime, Boolean.TRUE);
    }

    /**
     * 源码值解析值根据协议转换为工程值
     */
    public static Double getParamValue(Long taskId, BParam param,
                                       byte[] rawValueBytes,
                                       ProcIdTypeEnum procIdType,
                                       DelayFlagEnum delayFlag) throws Exception {
        return switch (procIdType) {
            case UNSIGNED_INT, DESCRIPTION ->
                // 无符号整数
                    handleUnsignedInt(rawValueBytes);
            case COMPLEMENT ->
                // 补码
                    handleComplement(rawValueBytes);
            case FLOAT ->
                // 浮点数
                    handleFloat(rawValueBytes);
            case DOUBLE ->
                // 双精度
                    handleDouble(rawValueBytes);
            case CURVE ->
                // 曲线（源码值为无符号整型）
                    handleCurveType(param, handleUnsignedInt(rawValueBytes));
            case COMPLEMENT_CURVE ->
                // 补码曲线（源码值为补码）
                    handleCurveType(param, handleComplement(rawValueBytes));
            case TEMPERATURE ->
                // 温度
                    handleTemperature(taskId, param, handleUnsignedInt(rawValueBytes), delayFlag);
            case ASCII ->
                // 外挂处理
                    handleASCII(rawValueBytes);
            case FORMULA ->
                // 自定义公式
                    handleFormula(param, taskId);
            case FUNCTION ->
                // 自定义函数
                    handleFunction(param, taskId);
            case SOURCE_CODE ->
                // 源码类型
                    0.00;
            default ->throw new InvalidParamException(String.format("不存在的解析协议[%s]!", procIdType.getType()));
        };
    }

    private static Double handleFunction(BParam param, Long taskId) {
        return CacheManager.getCustomFunctionFactory(param).produceByFunction(taskId);
    }

    private static Double handleFormula(BParam param, Long taskId) {
        // TODO：等待适配
       throw new InvalidParamException(String.format("卫星[%s]参数[%s]解析异常！暂未适配公式解析！", param.getSatelliteId(), param.getParaCode()));
    }

    /**
     * 获取工程值详情（转描述或保留到小数点后四位）
     */
    public String getParamValueDetail(BParam param, Double paramValue) {
        ProcIdTypeEnum procId = param.getProcId();
        /* 根据描述值类型来进行处理 */
        if (procId == ProcIdTypeEnum.DESCRIPTION && StrUtil.isNotBlank(param.getProcDesc())) {
            return this.handleDescription(param, paramValue.longValue());
        }

        /* 格式化工程值 */
        return NumberFormatUtil.formatToFourDecimalWithUnit(paramValue, param.getParaUnit());
    }

    /**
     * 参数解析
     */
    public BParamData unpack(Long taskId, DelayFlagEnum delayFlag,
                             byte[] data,
                             Timestamp satelliteTime, Timestamp insertTime, boolean cacheData) throws Exception {
        try {
            /* 根据byteOffset与byteLen提取未掩码的源码 */
            byte[] unmaskedRawValue = ProtocolParam.extractUnmaskedRawValue(param, data);
            /* 先拿历史缓存 */
            Long paramId = this.param.getId();
            ParamProcessCache paramProcessCache = CacheManager.getParamProcessCache(paramId, unmaskedRawValue);
            if (paramProcessCache != null) {
                /* 如果存在解析缓存，直接读取解析缓存 */
                return new BParamData(
                        this.param, delayFlag.isDelayed(),
                        paramProcessCache.getRawValue(), paramProcessCache.getParamValue(), paramProcessCache.getParamValueDetail(),
                        satelliteTime, insertTime, taskId);
            }

            /* 不存在解析缓存，开始解析 */
            // log.info("参数[{}]未命中，解析方式为[{}]", this.param.getParaCode() + "_" + this.param.getParaName(), this.param.getProcId().getDesc());
            // 将源码值与掩码值相与
            byte[] maskedRawValue = maskRawValue(param, unmaskedRawValue);
            String rawValueHex = ByteUtil.toHex(maskedRawValue);
            // 源码值解析值根据协议转换为工程值
            Double paramValue = getParamValue(taskId, this.param, maskedRawValue, this.param.getProcId(), delayFlag);
            // 工程值格式化
            String paramValueDetail = getParamValueDetail(this.param, paramValue);
            if (cacheData && !this.param.getProcId().equals(ProcIdTypeEnum.SOURCE_CODE)) {
                // 将解析结果置入缓存
                CacheManager.putParamProcessCache(paramId, unmaskedRawValue, rawValueHex, paramValue, paramValueDetail);
            }
            /* 构建BParamData对象 */
            return new BParamData(
                    this.param, delayFlag == DelayFlagEnum.DELAYED,
                    rawValueHex, paramValue, paramValueDetail,
                    satelliteTime, insertTime, taskId);
        } catch (Exception e) {
            log.error("卫星[{}]参数[{}]解析异常！", this.param.getSatelliteId(), this.param.getParaCode());
//            e.printStackTrace();
            return null;
        }
    }

    /**
     * 处理无符号整型类型
     */
    private static double handleUnsignedInt(byte[] rawValueBytes) {
        return (double) ByteUtil.toLong(rawValueBytes);
    }

    /**
     * 处理补码，将源码值转化为对应的补码
     * 正数直接返回
     * 负数取反+1
     */
    public static double handleComplement(byte[] rawValueBytes) throws Exception {
        int length = rawValueBytes.length;
        int signBit = rawValueBytes[0] & 0x80; // Get the sign bit

        // Convert byte array to long value, taking into account the sign bit
        long result = ByteUtil.toLong(rawValueBytes);

        // If the sign bit is set, calculate the two's complement representation
        if (signBit != 0) {
            int signBitPosition = (length * 8) - 1;
            long mask = (1L << (signBitPosition + 1)) - 1;
            result = -((~result & mask) + 1);
        }

        return (double) result;
    }

    /**
     * 处理单精度浮点数
     */
    private static double handleFloat(byte[] rawValueBytes) {
        return ByteUtil.toFloat(rawValueBytes);
    }

    /**
     * 处理双精度浮点数
     */
    private static double handleDouble(byte[] rawValueBytes) {
        return ByteUtil.toDouble(rawValueBytes);
    }

    /**
     * 处理曲线
     */
    public static double handleCurveType(BParam param, Double val) throws Exception {
        String procDesc = param.getProcDesc();
        long satelliteId = param.getSatelliteId();
        /* 根据Code查找曲线表中对应项 */
        BCurve curve = CacheManager.getCurve(satelliteId, procDesc);
        if (curve == null) {
            // 曲线不存在直接返回
            log.error("[解析错误]参数[{}]对应曲线[{}]在曲线表中不存在！", param.getId(), procDesc);
            return val;
        }

        /* 计算曲线 */
        List<BCurvePoint> curvePoints = CacheManager.getCurvePoints(satelliteId, curve.getId());
        if (ObjectUtil.isNull(curvePoints)) {
            // 曲线存在但曲线点不存在直接返回
            log.error("[解析错误]参数[{}]对应曲线[{}]曲线点不存在！", param.getId(), procDesc);
            return val;
        }
        int curvePointSize = curvePoints.size();
        if (curvePointSize > 2) {// 不属于y=ax+b类型 通过在曲线点表中匹配点求平均值计算
            List<Double> bCurvePointXList = curvePoints.stream()
                    .map(BCurvePoint::getPointX)
                    .collect(Collectors.toList());
            int bCurvePointXIndex;
            /* 二分查找离给定值最近的点 */
            bCurvePointXIndex = CommonUtil.binarySearch(bCurvePointXList, val);
            BCurvePoint firstPoint;
            BCurvePoint secondPoint;
            if (bCurvePointXIndex == 0) {// 若匹配到的点为第一个点
                firstPoint = curvePoints.get(bCurvePointXIndex);
                secondPoint = curvePoints.get(bCurvePointXIndex + 1);
            } else {// 若匹配到的不是第一个点
                // 取相近点
                try {
                    BCurvePoint point = curvePoints.get(bCurvePointXIndex);
                    BCurvePoint point1 = curvePoints.get(bCurvePointXIndex - 1);
                    BCurvePoint point2 = curvePoints.get(bCurvePointXIndex + 1);
                    if (point.getPointX() - point1.getPointX() < point2.getPointX() - point.getPointX()) {
                        firstPoint = point1;
                        secondPoint = point;
                    } else {
                        firstPoint = point;
                        secondPoint = point2;
                    }
                } catch (Exception e) {
                    log.error("异常 {}", param.getParaCode());
                    throw e;
                }
            }
            double valueEachPear = (secondPoint.getPointY() - firstPoint.getPointY()) / (secondPoint.getPointX() - firstPoint.getPointX());
            double xDValue = val - firstPoint.getPointX();
            return firstPoint.getPointY() + xDValue * valueEachPear;
        } else if (curvePointSize == 2) {// 属于y=ax+b类型
            BCurvePoint bCurvePoint0 = curvePoints.get(0);
            BCurvePoint bCurvePoint1 = curvePoints.get(1);
            double[] constantsFromLinearEquation = CalculateUtil.getConstantsFromLinearEquation(bCurvePoint0.getPointX(), bCurvePoint0.getPointY(), bCurvePoint1.getPointX(), bCurvePoint1.getPointY());
            return constantsFromLinearEquation[0] * val + constantsFromLinearEquation[1];
        } else {
            // 曲线存在但曲线点不足2点直接返回
            log.error("[解析错误]参数[{}]对应曲线[{}]曲线点不足2点！", param.getId(), procDesc);
            return val;
        }
    }

    /**
     * 处理温度
     */
    public static Double handleTemperature(Long taskId, BParam param, Double val, DelayFlagEnum delayFlag) throws Exception {
        //!!!温度
        Long satelliteId = param.getSatelliteId();
        String paraCode = param.getParaCode();

        /* 获取温度解析配置 */
        BTemperature temperature = CacheManager.getTemperature(satelliteId, paraCode);
        if (temperature == null) {
           throw new InvalidParamException("找不到对应温度解析规则！");
        }

        /* 获取热敏电阻配置 */
        Long thermistorId = temperature.getThermistorId();
        BThermistor thermistor = CacheManager.getThermistor(thermistorId);
        if (thermistor == null) {
           throw new InvalidParamException("温度解析异常,找不到对应热敏电阻类型！");
        }

        /* 获取热敏电阻电压 */
        String thermistorValueK = temperature.getThermistorValueK();
        String thermistorValueB = temperature.getThermistorValueB();
        String voltageFormula = String.format("%s*%s+%s", thermistorValueK, val, thermistorValueB);
        Double thermistorVoltage;
        try {
            thermistorVoltage = AviatorUtil.executeDouble(voltageFormula);
        } catch (Exception e) {
           throw new InvalidParamException(String.format("温度解析异常,热敏电阻电压计算异常，算式为[%s]！", voltageFormula));
        }

        /* 判断基准电压类型 */
        String referenceVoltage = temperature.getReferenceVoltage();
        double referenceVoltageValue;
        Matcher matcher = RegexUtil.getMatcher("[A-Za-z]+", referenceVoltage);
        if (matcher.find()) {
            /* 若存在字母，则是基准电压是其他参数的值 */
            // 获取参数代号的对应参数
            BParam matchedParam = CacheManager.getBParam(satelliteId, referenceVoltage);
            if (ObjectUtil.isNull(matchedParam)) {
               throw new InvalidParamException(String.format("温度解析异常,基准电压参数[%s]不存在！", referenceVoltage));
            }
            // 获取参数历史值
            BParamData matchedParamData = CacheManager.getParamData(taskId, matchedParam.getId(), delayFlag);
            if (ObjectUtil.isNull(matchedParamData)) {
               throw new InvalidParamException(String.format("温度解析异常,基准电压参数[%s]无历史值！", referenceVoltage));
            }
            referenceVoltageValue = Double.parseDouble(matchedParamData.getParamValue().toString());
        } else {
            referenceVoltageValue = Double.parseDouble(referenceVoltage);
        }

        /* 计算热敏电阻阻值 */
        Integer resistanceType = temperature.getResistanceType();
        Double fixedResistance = temperature.getFixedResistance();
        Double thermistorValue;
        if (resistanceType == 1) {
            thermistorValue = (thermistorVoltage * fixedResistance) / (referenceVoltageValue - thermistorVoltage);
        } else if (resistanceType == 2) {
            thermistorValue = ((referenceVoltageValue - thermistorVoltage) * fixedResistance) / thermistorVoltage;
        } else {
           throw new InvalidParamException(String.format("温度解析异常,上拉电阻类型[%s]异常！", resistanceType));
        }

        /* 计算热敏电阻温度 */
        String trFormula = thermistor.getTRFormula();
        Double valueA = temperature.getValueA();
        Double valueB = temperature.getValueB();
        Double valueC = temperature.getValueC();
        trFormula = trFormula.replaceAll("A", String.valueOf(valueA))
                .replaceAll("B", String.valueOf(valueB))
                .replaceAll("C", String.valueOf(valueC))
                .replaceAll("R", String.valueOf(thermistorValue));
        Double thermistorTemperature;
        try {
            thermistorTemperature = AviatorUtil.executeDouble(trFormula);
        } catch (Exception e) {
           throw new InvalidParamException(String.format("%s 温度解析异常,热敏电阻温度计算异常,算式：[%s]！", param.getParaCode(), trFormula));
        }
        if (thermistorTemperature.equals(Double.NaN)) {
           throw new InvalidParamException(String.format("%s 温度解析异常,热敏电阻温度计算值为NAN,算式：[%s]！", param.getParaCode(), trFormula));
        }
        return thermistorTemperature;
    }

    /**
     * 处理ASCII类型
     * 地面进行遥测解析时，须先将遥测参数按ASCII码读取作为原码，再把其当成16进制数进行后续处理或解析为10进制。
     * 例：假设TMY002“图像水平分辨率”为4096，数传在“对应返回ASCII遥测信息”中读到“31 30 30 30”（16进制数据），并填充到W2~W5中；地面解析时，原码应为“1000”，解析值为“4096”。
     */
    public static double handleASCII(byte[] rawVal) {
        return HexUtil.toLongDec(ByteUtil.toASCII(rawVal), RadixEnum.HEX);
    }

    /**
     * 处理描述值
     */
    private String handleDescription(BParam param, Long paramValue) {
        if (CollectionUtil.isEmpty(param.getDescriptionMap())) {
            log.error("{} 描述类型配置错误,当前配置 {}", param.getId(), param.getProcDesc());
            return StrUtil.EMPTY;
        }
        String description = param.getDescriptionMap().get(paramValue);
        if (description == null) {
            return paramValue.toString();
        }
        return paramValue + "-" + description;
    }

}
