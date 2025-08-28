package com.ht.cloud.model.bo.gnss;

import cn.hutool.core.bean.BeanUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.TimerUtil;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.stat.descriptive.DescriptiveStatistics;
import org.apache.commons.math3.stat.descriptive.rank.Median;
import org.apache.commons.math3.stat.descriptive.rank.Percentile;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.ITRFVersion;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.PVCoordinates;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: GNSS PVT (Position, Velocity, Time) 数据，包括卫星的位置（ECEF 坐标系）和速度。默认使用 WGS84 坐标系。
 * @author: JiachengLai
 * @create: 2024-03-06
 **/
@Slf4j
@Data
@Accessors(chain = true)
public class GnssPvtData {

    /**
     * GNSS数据基准UTC时间
     */
    public LocalDateTime baseUtcTime;

    /**
     * YS001 绝对定位时间整秒
     */
    public Long absolutePositioningSecond;

    /**
     * 地固系位置X轴分量
     */
    public Double positionX;

    /**
     * 地固系位置Y轴分量
     */
    public Double positionY;

    /**
     * 地固系位置Y轴分量
     */
    public Double positionZ;

    /**
     * 地固系速度X轴分量
     */
    public Double velocityX;

    /**
     * 地固系速度Y轴分量
     */
    public Double velocityY;

    /**
     * 地固系速度Z轴分量
     */
    public Double velocityZ;

    /**
     * 定位有效标识
     */
    public Integer positioningValid;

    /**
     * 星上时间（UTC+8）
     */
    public LocalDateTime satelliteTime;

    /**
     * GNSS时间（UTC+8）
     */
    public LocalDateTime gnssTime;

    /**
     * GNSS数据来源（0-北斗；1-GPS；）
     */
    private Integer gnssDataSource;

    /**
     * GPS可用星数，表示当前能够接收到的GPS卫星的数量。
     * 这个数值通常用于衡量GPS信号的质量和定位精度。
     */
    private int gpsAvailableSatellites;

    /**
     * 北斗可用星数，表示当前能够接收到的北斗卫星系统中的卫星数量。
     * 北斗系统是中国的卫星导航系统，它提供与GPS相似的定位服务，但使用不同的卫星和技术标准。
     */
    private int beidouAvailableSatellites;

    /**
     * 数据合规标志（true-合规；false-不合规）
     */
    public Boolean dataCompliantFlag = true;

    /**
     * 数据不合规原因
     */
    public String nonComplianceReason;

    /**
     * 加载GNSS PVT数据
     *
     * @param params       参数列表，包含卫星ID等信息
     * @param paramDataMap 参数数据映射表，包含各项GNSS数据
     * @return 解析后的GNSS PVT数据列表
     */
    public static List<GnssPvtData> loadGnssPvtData(List<BParam> params, List<Map<String, Object>> paramDataMap) {
        TimerUtil.timer("读取GNSS数据");

        // 获取卫星与基准时间
        Long satelliteId = params.get(0).getSatelliteId();
        BSatellite satellite = CacheManager.getSatellite(satelliteId);
        LocalDateTime baseUtcTime = satellite.getBaseTime();
        LocalDateTime baseUtc8Time = baseUtcTime.plusHours(8);

        // 预先构建参数名称与ID映射表
        Map<String, String> paramNameIdMap = params.stream()
                .collect(Collectors.toMap(BParam::getParaName, e -> e.getId().toString()));

        // 预定义所需参数名称
        final String[] paramNames = {
                "绝对定位时间整秒", "卫星位置X方向", "卫星位置Y方向", "卫星位置Z方向",
                "卫星速度X方向", "卫星速度Y方向", "卫星速度Z方向", "D14：定位状态",
                "D15：定位、时间来源", "D11～D8：北斗可用星数", "D7～D4：GPS可用星数"
        };

        // 解析参数数据封装成GNSS PVT数据列表
        List<GnssPvtData> gnssPvtDataList = paramDataMap.stream().map(map -> {
            GnssPvtData gnssPvtData = new GnssPvtData();
            gnssPvtData.baseUtcTime = baseUtcTime;
            gnssPvtData.satelliteTime = DateUtil.toLocalDateTime(map.get("satelliteTime").toString());

            for (String paramName : paramNames) {
                String paramId = paramNameIdMap.get(paramName);
                Map<String, Object> paramValue = (Map<String, Object>) map.get(paramId);
                String valueDetail = paramValue.get("paramValueDetail").toString();
                switch (paramName) {
                    case "绝对定位时间整秒" -> {
                        gnssPvtData.absolutePositioningSecond = Long.parseLong(valueDetail);
                        gnssPvtData.gnssTime = baseUtc8Time.plusSeconds(gnssPvtData.absolutePositioningSecond);
                    }
                    case "卫星位置X方向" -> gnssPvtData.positionX = Double.parseDouble(valueDetail);
                    case "卫星位置Y方向" -> gnssPvtData.positionY = Double.parseDouble(valueDetail);
                    case "卫星位置Z方向" -> gnssPvtData.positionZ = Double.parseDouble(valueDetail);
                    case "卫星速度X方向" -> gnssPvtData.velocityX = Double.parseDouble(valueDetail);
                    case "卫星速度Y方向" -> gnssPvtData.velocityY = Double.parseDouble(valueDetail);
                    case "卫星速度Z方向" -> gnssPvtData.velocityZ = Double.parseDouble(valueDetail);
                    case "D14：定位状态" -> gnssPvtData.positioningValid = Integer.parseInt(valueDetail.substring(0, 1));
                    case "D15：定位、时间来源" ->
                            gnssPvtData.gnssDataSource = Integer.parseInt(valueDetail.substring(0, 1));
                    case "D11～D8：北斗可用星数" -> gnssPvtData.beidouAvailableSatellites = Integer.parseInt(valueDetail);
                    case "D7～D4：GPS可用星数" -> gnssPvtData.gpsAvailableSatellites = Integer.parseInt(valueDetail);
                }
            }
            return gnssPvtData;
        }).collect(Collectors.toList());

        TimerUtil.timer("读取GNSS数据");
        return gnssPvtDataList;
    }

    /**
     * 对GNSS数据进行预处理，包括计算基准时间间隔、基准参数的提取和剔除无效或脏数据。
     *
     * @param gnssPvtDataList 待处理的GNSS数据列表
     */
    public static List<GnssPvtData> cleanAndValidate(List<GnssPvtData> gnssPvtDataList) {
        // 去除GNSS时间错误的数据
        TimerUtil.timer("去除GNSS时间错误的数据（GNSS时间超过星时+-7天）");
        gnssPvtDataList = gnssPvtDataList.stream()
                .filter(gnssPvtData -> {
                    LocalDateTime gnssTime = gnssPvtData.getGnssTime();
                    LocalDateTime satelliteTime = gnssPvtData.getSatelliteTime();
                    boolean valid = gnssTime.isAfter(satelliteTime.minusDays(7)) && gnssTime.isBefore(satelliteTime.plusDays(7));
                    if (!valid) {
                        log.info("GNSS时间错误，GNSS时间[{}]，星时时间[{}]", gnssTime, satelliteTime);
                    }
                    return valid;
                })
                .collect(Collectors.toList());
        TimerUtil.timer("去除GNSS时间错误的数据（GNSS时间超过星时+-7天）");

        // 标记没有按递增顺序排列的数据点
        TimerUtil.timer("循环剔除所有时间戳没有按递增顺序排列的数据点");
        gnssPvtDataList = markNonIncreasingData(gnssPvtDataList);
        TimerUtil.timer("循环剔除所有时间戳没有按递增顺序排列的数据点");

        // 剔除GNSS接收机复位后截断2个数据点
        TimerUtil.timer("GNSS接收机复位后截断2个数据点");
        gnssPvtDataList = GnssPvtData.cleanGnssResetData(gnssPvtDataList);
        TimerUtil.timer("GNSS接收机复位后截断2个数据点");

        // 标记无效数据与脏数据
        TimerUtil.timer("剔除无效数据（无效、超范围、超时）");
        gnssPvtDataList = GnssPvtData.markNonComplianceData(gnssPvtDataList);
        TimerUtil.timer("剔除无效数据（无效、超范围、超时）");
        return gnssPvtDataList;
    }

    /**
     * 标记不合规的GNSS数据（无效、超范围、超时）
     *
     * @param gnssPvtDataList GNSS数据列表
     */
    public static List<GnssPvtData> markNonComplianceData(List<GnssPvtData> gnssPvtDataList) {
        // 创建异常检测器，窗口大小为20，IQR乘数为1.5
        MovingMedianIQRDetector positionXDetector = new MovingMedianIQRDetector(3, 1.5);
        MovingMedianIQRDetector positionYDetector = new MovingMedianIQRDetector(3, 1.5);
        MovingMedianIQRDetector positionZDetector = new MovingMedianIQRDetector(3, 1.5);
        MovingMedianIQRDetector velocityXDetector = new MovingMedianIQRDetector(3, 1.5);
        MovingMedianIQRDetector velocityYDetector = new MovingMedianIQRDetector(3, 1.5);
        MovingMedianIQRDetector velocityZDetector = new MovingMedianIQRDetector(3, 1.5);

        for (GnssPvtData gnssPvtData : gnssPvtDataList) {
            // 检查无效定位数据（0-无效；1-有效）
            if (gnssPvtData.getPositioningValid() == 0) {
                gnssPvtData.dataCompliantFlag = false;
                gnssPvtData.nonComplianceReason = "定位有效标识为[无效]";
                continue;
            }

            // 判断北斗可用星数
            if (gnssPvtData.getGnssDataSource() == 0 & gnssPvtData.getBeidouAvailableSatellites() < 5) {
                gnssPvtData.dataCompliantFlag = false;
                gnssPvtData.nonComplianceReason = String.format("定位、时间来源[BD]，但北斗可用星数[%s]小于预设值5", gnssPvtData.getBeidouAvailableSatellites());
                continue;
            }

            // 判断GPS可用星数
            if (gnssPvtData.getGnssDataSource() == 1 & gnssPvtData.getGpsAvailableSatellites() < 5) {
                gnssPvtData.dataCompliantFlag = false;
                gnssPvtData.nonComplianceReason = String.format("定位、时间来源[GPS]，但GPS可用星数[%s]小于预设值5", gnssPvtData.getGpsAvailableSatellites());
                continue;
            }

            // 使用移动中位数和移动IQR方法检查异常值
            // 检查位置分量
            if (positionXDetector.isAnomaly(gnssPvtData.positionX)) {
                gnssPvtData.dataCompliantFlag = false;
                gnssPvtData.nonComplianceReason = String.format("位置X分量[%.2f]被检测为异常值", gnssPvtData.positionX);
                continue;
            }
            if (positionYDetector.isAnomaly(gnssPvtData.positionY)) {
                gnssPvtData.dataCompliantFlag = false;
                gnssPvtData.nonComplianceReason = String.format("位置Y分量[%.2f]被检测为异常值", gnssPvtData.positionY);
                continue;
            }
            if (positionZDetector.isAnomaly(gnssPvtData.positionZ)) {
                gnssPvtData.dataCompliantFlag = false;
                gnssPvtData.nonComplianceReason = String.format("位置Z分量[%.2f]被检测为异常值", gnssPvtData.positionZ);
                continue;
            }

            // 检查速度分量
            if (velocityXDetector.isAnomaly(gnssPvtData.velocityX)) {
                gnssPvtData.dataCompliantFlag = false;
                gnssPvtData.nonComplianceReason = String.format("速度X分量[%.2f]被检测为异常值", gnssPvtData.velocityX);
                continue;
            }
            if (velocityYDetector.isAnomaly(gnssPvtData.velocityY)) {
                gnssPvtData.dataCompliantFlag = false;
                gnssPvtData.nonComplianceReason = String.format("速度Y分量[%.2f]被检测为异常值", gnssPvtData.velocityY);
                continue;
            }
            if (velocityZDetector.isAnomaly(gnssPvtData.velocityZ)) {
                gnssPvtData.dataCompliantFlag = false;
                gnssPvtData.nonComplianceReason = String.format("速度Z分量[%.2f]被检测为异常值", gnssPvtData.velocityZ);
                continue;
            }
        }
        return gnssPvtDataList;
    }

    /**
     * 清理列表中所有时间戳没有按递增顺序排列的数据点，并为不合规的数据点标记原因。
     * <p>
     * 此方法在发现时间戳不递增的数据点时，会同时标记当前数据点和上一个数据点为不合规，
     * 并在后续迭代中忽略这些已标记为不合规的数据点。该过程会重复执行，直到没有新的数据点
     * 被标记为不合规，以确保最终的数据列表中的时间戳是按递增顺序排列的。
     *
     * @param gnssPvtDataList 原始GNSS数据列表
     */
    public static List<GnssPvtData> markNonIncreasingData(List<GnssPvtData> gnssPvtDataList) {
        boolean hasErrors;
        do {
            hasErrors = false;
            int lastValidIndex = -1;

            for (int i = 0; i < gnssPvtDataList.size(); i++) {
                GnssPvtData currentData = gnssPvtDataList.get(i);
                if (!currentData.dataCompliantFlag) {
                    // 如果当前数据点已被标记为不合规，则跳过
                    continue;
                }

                if (lastValidIndex != -1) {
                    GnssPvtData lastValidData = gnssPvtDataList.get(lastValidIndex);
                    if (currentData.absolutePositioningSecond <= lastValidData.absolutePositioningSecond) {
                        // 当前数据点和上一个合规数据点的时间戳不递增
                        String nonComplianceReason = String.format("YS001_绝对定位时间整秒时间戳不是递增的[%s]->[%s]",
                                lastValidData.absolutePositioningSecond, currentData.absolutePositioningSecond);

                        currentData.dataCompliantFlag = false; // 标记当前数据点为不合规
                        currentData.nonComplianceReason = nonComplianceReason;
                        lastValidData.dataCompliantFlag = false; // 同时标记上一个合规数据点为不合规
                        lastValidData.nonComplianceReason = nonComplianceReason;
                        hasErrors = true; // 发现错误，将需要再次检查
                        lastValidIndex = -1; // 重置lastValidIndex
                    } else {
                        lastValidIndex = i; // 更新最后一个合规数据点的索引
                    }
                } else {
                    lastValidIndex = i; // 设置第一个合规数据点的索引
                }
            }
        } while (hasErrors); // 如果这一轮迭代中标记了数据点为不合规，则再次迭代
        return gnssPvtDataList;
    }

    /**
     * 清理GNSS数据列表，剔除GNSS接收机复位后的2个数据点。
     *
     * @param gnssPvtDataList 原始GNSS数据列表
     */
    public static List<GnssPvtData> cleanGnssResetData(List<GnssPvtData> gnssPvtDataList) {
        for (int nloop = 0; nloop < 2; nloop++) { // 循环两次，因为可能需要迭代清理
            GnssPvtData previousData = null;
            for (GnssPvtData currentData : gnssPvtDataList) {
                if (previousData != null) {
                    // 计算当前数据点与前一个数据点的时间差
                    long timeDiff = currentData.absolutePositioningSecond - previousData.absolutePositioningSecond;
                    if (timeDiff > 30) { // 如果时间差大于30秒，则进行标记
                        currentData.dataCompliantFlag = false; // 将validFlag置为false表示数据不合规
                        currentData.nonComplianceReason = String.format("前一数据YS001_绝对定位时间整秒[%s],当前数据YS001_绝对定位时间整秒[%s]，GNSS接收机复位后两个数据点被剔除", previousData.absolutePositioningSecond, currentData.absolutePositioningSecond);
                    }
                }
                previousData = currentData;
            }
        }
        return gnssPvtDataList;
    }

    /**
     * 将 ECEF 坐标转换为 ECI 坐标
     *
     * @param ecefData ECEF 坐标系的 GnssPvtData 对象
     * @return 包含 ECI 坐标的新 GnssPvtData 对象
     */
    public static GnssPvtData convertECEFtoECI(GnssPvtData ecefData) {
        // 初始化Orekit库
        OrekitUtil.init();

        // GNSS时间转为AbsoluteDate对象
        AbsoluteDate date = AbsoluteDateUtil.utc8ToAbsoluteDate(ecefData.getGnssTime());

        // 定义 ECEF 和 ECI 参考系
        Frame ecef = FramesFactory.getITRF(ITRFVersion.ITRF_2014, IERSConventions.IERS_2010, true);
        Frame eci = FramesFactory.getGCRF();

        // 创建 ECEF 坐标
        Vector3D position = new Vector3D(ecefData.getPositionX(), ecefData.getPositionY(), ecefData.getPositionZ());
        Vector3D velocity = new Vector3D(ecefData.getVelocityX(), ecefData.getVelocityY(), ecefData.getVelocityZ());
        PVCoordinates pvECEF = new PVCoordinates(position, velocity);

        // 执行坐标转换
        PVCoordinates pvECI = ecef.getTransformTo(eci, date).transformPVCoordinates(pvECEF);

        // 创建并返回新的 GnssPvtData 对象
        GnssPvtData eciData = new GnssPvtData();
        BeanUtil.copyProperties(ecefData, eciData, "positionX", "positionY", "positionZ", "velocityX", "velocityY", "velocityZ");

        // 设置 ECI 坐标
        eciData.setPositionX(pvECI.getPosition().getX())
                .setPositionY(pvECI.getPosition().getY())
                .setPositionZ(pvECI.getPosition().getZ())
                .setVelocityX(pvECI.getVelocity().getX())
                .setVelocityY(pvECI.getVelocity().getY())
                .setVelocityZ(pvECI.getVelocity().getZ());

        return eciData;
    }

    /**
     * 优化的滑动窗口中位数与四分位距（IQR）异常检测器
     * 该类用于检测实时数据流中的异常值。通过维护一个固定大小的滑动窗口，
     * 计算窗口内数据的中位数和四分位距（IQR），并基于此判断新数据点是否为异常值。
     */
    public static class MovingMedianIQRDetector {

        /**
         * 保存固定大小滑动窗口内的数据，用于计算中位数和四分位距
         */
        private final DescriptiveStatistics window;

        /**
         * IQR乘数，用于放大或缩小IQR范围，从而调节异常检测的敏感度
         */
        private final double iqrMultiplier;

        /**
         * 中位数计算工具
         */
        private final Median median;

        /**
         * 百分位数计算工具，用于计算第一和第三四分位数
         */
        private final Percentile percentile;

        /**
         * 构造函数，初始化滑动窗口大小和IQR乘数
         *
         * @param windowSize    滑动窗口的大小
         * @param iqrMultiplier 用于调节异常检测敏感度的IQR乘数
         */
        public MovingMedianIQRDetector(int windowSize, double iqrMultiplier) {
            this.window = new DescriptiveStatistics(windowSize);
            this.iqrMultiplier = iqrMultiplier;
            this.median = new Median();
            this.percentile = new Percentile();
        }

        /**
         * 判断给定值是否为异常值
         *
         * @param value 待检测的值
         * @return 如果值为异常值，则返回true；否则返回false
         */
        public boolean isAnomaly(double value) {
            // 添加新值到滑动窗口（如果窗口已满，会自动移除最旧的值）
            window.addValue(value);

            // 如果滑动窗口未填满，不进行异常检测，直接返回false
            if (window.getN() < window.getWindowSize()) {
                return false;
            }

            // 计算当前滑动窗口内数据的中位数
            double medianValue = median.evaluate(window.getValues());

            // 计算第一四分位数（Q1）
            double q1 = percentile.evaluate(window.getValues(), 25);

            // 计算第三四分位数（Q3）
            double q3 = percentile.evaluate(window.getValues(), 75);

            // 计算四分位距（IQR）
            double iqr = q3 - q1;

            // 计算异常值判断的下界：中位数减去 IQR乘数 乘以 IQR
            double lowerBound = medianValue - iqrMultiplier * iqr;

            // 计算异常值判断的上界：中位数加上 IQR乘数 乘以 IQR
            double upperBound = medianValue + iqrMultiplier * iqr;

            // 如果值小于下界或大于上界，则判定为异常值
            return value < lowerBound || value > upperBound;
        }
    }
}
