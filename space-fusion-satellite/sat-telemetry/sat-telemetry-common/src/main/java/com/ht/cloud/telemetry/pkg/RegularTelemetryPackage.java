package com.ht.cloud.telemetry.pkg;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.telemetry.frame.RegularTelemetryFrame;
import com.ht.cloud.telemetry.param.ProtocolParam;
import com.ht.cloud.utils.ByteUtil;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 常规类型遥测包对象
 * @author: JiachengLai
 * @create: 2021-01-08
 **/

@Getter
@Setter
@Slf4j
public class RegularTelemetryPackage extends BaseTelemetryPackage {

    private BPackage pkg;                   // 对应的遥测包
    private List<BParam> params;                // 遥测包对应的遥测参数

    public RegularTelemetryPackage(TelemetryParseConfig parseConfig,
                                   BSatellite satellite, Timestamp insertTime,
                                   BPackage pkg,
                                   DelayFlagEnum delayFlag, Boolean canFlag,
                                   Boolean valid, Boolean unpackParam,
                                   byte[] data) {
        super.taskId = parseConfig.getTelemetryPlanId();
        super.parseConfig = parseConfig;
        super.satellite = satellite;
        super.insertTime = insertTime;
        this.pkg = pkg;
        this.params = CacheManager.getPkgBParams(pkg.getId());
        super.delayFlag = delayFlag;
        super.canFlag = canFlag;
        super.valid = valid;
        super.unpackParam = unpackParam;
        super.data = data;
    }

    /**
     * 初始化遥测包解析时间配置
     */
    public void setParseTimeConfig(Timestamp satelliteTime, Timestamp insertTime) {
        this.setSatelliteTime(satelliteTime);
        this.setInsertTime(insertTime);
    }

    /**
     * 判断是否固定遥测包
     * 固定遥测包包标识固定为0x30
     */
    public static Boolean isFixedPackage(byte pkgFlag) {
        return pkgFlag == 0x30;
    }

    /**
     * 适用于常规类型遥测帧,在给定的搜索范围内，对遥测数据进行解析和匹配，并将结果存储在packageSearchResult中
     *
     * @param packageSearchResult       存储搜索结果的对象
     * @param satellite                 卫星对象
     * @param parseConfig               解析配置
     * @param preFrame                  上一帧的遥测帧
     * @param frameValid                帧的有效性标志
     * @param searchData                遥测数据字节数组
     * @param firstPackageHeaderPointer 首个包头指针
     * @throws Exception 如果解析过程中出现异常
     */
    public static void searchAll(PackageSearchResult packageSearchResult,
                                 BSatellite satellite, TelemetryParseConfig parseConfig,
                                 RegularTelemetryFrame preFrame,
                                 Boolean frameValid, byte[] searchData,
                                 Integer firstPackageHeaderPointer) throws Exception {
        final Long satelliteId = satellite.getId();
        final int searchDataLen = searchData.length;

        final Boolean skipDelayedPackage = parseConfig.isSkipDelayedPackage();
        packageSearchResult.setSatellite(satellite);

        /* 先判断是否存在上一帧，若存在先匹配上帧遗留数据 */
        int searchIndex = preFrame == null ? firstPackageHeaderPointer : 0;

        /* 进行遥测包匹配 */
        Timestamp frameInsertTime = parseConfig.getFrameInsertTime();
        Boolean canFlag = parseConfig.isCanFlag();
        Boolean parseParam = parseConfig.isParseParam();
        while (searchIndex + 6 <= searchDataLen) { // 判断剩余长度是否足够放下包主导头（6字节）
            int beginSearchIndex = searchIndex;
            // 截取延时标志,0~1字节
            DelayFlagEnum delayFlag = searchData[searchIndex] == 0x04 ? DelayFlagEnum.DELAYED : DelayFlagEnum.REALTIME;
            // 截取包识别码，1~2字节
            byte identifier = searchData[searchIndex + 1];
            // 判断包类型
            BPackage pkg = CacheManager.getBPackage(satelliteId, identifier);
            // 获取包长，4~6字节
            byte[] pkgLen = ByteUtil.subByLength(searchData, searchIndex + 4, 2);
            int pkgDataLen = ByteUtil.toInt(pkgLen) + 1;
            // 设置新的searchIndex
            final int pkgDataStartIndex = searchIndex + 6;
            searchIndex = pkgDataStartIndex + pkgDataLen;
            // 判断剩余数据是否足够容纳包数据域（pkgDataLen字节）
            if (searchIndex > searchDataLen) {
                // 遥测包数据不完整，有部分数据在下一遥测帧
                searchIndex = beginSearchIndex;
                break;
            }
            // 判断包是否存在
            if (pkg == null) {
                continue;
            }
            // 判断是否跳过延遥
            if (delayFlag == DelayFlagEnum.DELAYED && skipDelayedPackage) {
                continue;
            }
            // 根据包长截取包数据域，6~n字节
            byte[] pkgData = ByteUtil.sub(searchData, pkgDataStartIndex, searchIndex);
            if (pkgDataLen != pkg.getPkgLen() + 1) {
                // 数据有问题，直接忽略
                continue;
            }
            // 判断是否含有子包，如果有子包，需要进行匹配
            if (StrUtil.isNotBlank(pkg.getSubFlag())) {
                String subFlag = ByteUtil.toHex(ByteUtil.sub(pkgData, 0, 1));
                pkg = CacheManager.getSubPackage(satelliteId, pkg.getPkgFlag(), subFlag);
                if (pkg == null) {
                    log.error("{} 异常子包 {}", pkg.getPkgFlag(), subFlag);
                    continue;
                }
            }
            // 组装遥测包对象
            RegularTelemetryPackage telemetryPackage = new RegularTelemetryPackage(
                    parseConfig,
                    satellite,
                    frameInsertTime,
                    pkg, delayFlag, canFlag,
                    frameValid, parseParam, pkgData);
            // 判断是否延时固定遥测
            if (RegularTelemetryPackage.isFixedPackage(identifier)) {
                packageSearchResult.addDelayedFixedPackage(telemetryPackage);
                continue;
            }
            // 判断是否上帧遗留数据
            if (beginSearchIndex == 0 && preFrame != null) {
                telemetryPackage.setInsertTime(preFrame.getInsertTime());
                packageSearchResult.setLeftPackage(telemetryPackage);
            }
            // 添加遥测包到搜索结果
            packageSearchResult.addPackages(telemetryPackage);
        }
        packageSearchResult.fixDelayPkgSatelliteTime();

        /* 设置遗留遥测包数据 */
        if (searchIndex != searchDataLen) {
            packageSearchResult.setLeftData(ByteUtil.sub(searchData, searchIndex, searchDataLen));
        }
    }

    public BPackageData unpack() {
        /* 判断遥测包内是否存在遥测参数 */
        List<BParam> bParams = this.getParams();
        if (CollectionUtil.isEmpty(bParams)) {
            log.error("{},无此类型包（{}）参数", this.satellite.getCnName(), this.pkg.getPkgCode());
            return null;
        }
        /*  包数据组装 */
        BPackageData pkgData = new BPackageData(
                this.data,
                this.satelliteTime, this.insertTime,
                this.valid, this.pkg.getId(),
                TelemetryTypeEnum.getPackageType(this.delayFlag, this.canFlag));
        pkgData.setBPackage(this.pkg);

        /* 判断是否需要进行参数解析 */
        if (!this.unpackParam) {
            // 无需进行参数解析直接返回
            return pkgData;
        }

        /* 遥测包各参数解析 */
        pkgData.setParamDataList(unpackParams(params));
        return pkgData;
    }

    /**
     * 遥测帧拆参
     *
     * @param params 需要解析的遥测参数
     */
    private List<BParamData> unpackParams(List<BParam> params) {
        List<BParamData> paramDataList = new ArrayList<>(params.size());
        for (BParam param : params) {
            Long paramId = param.getId();
            ProtocolParam protocolParam = CacheManager.getParamIdProtocolParamCache(paramId);
            try {
                /* 开始解析参数 */
                BParamData paramData = protocolParam.unpack(
                        super.taskId,
                        this.delayFlag,
                        this.data,
                        this.satelliteTime, this.insertTime);

                if (paramData != null) {
                    CacheManager.cacheParamData(super.taskId, paramId, delayFlag, paramData);
                    paramDataList.add(paramData);
                }
            } catch (Exception e) {
                log.error("{}参数{}解析异常", this.satellite.getCnName(), param.getParaCode());
                e.printStackTrace();
            }
        }
        return paramDataList;
    }

    /**
     * 从固定遥测包提取星时
     */
    private Timestamp extractSatelliteTime() {
        /* 获取星时配置 */
        Long satelliteId = satellite.getId();
        BSatellite.RegularFrameParseConfig frameParseConfig = satellite.getRegularFrameParseConfig();

        /* 计算当前星时 */
        BParam secondsParam = CacheManager.getBParam(satelliteId, "YY001");
        int seconds = ByteUtil.toInt(ByteUtil.subByLength(this.data, secondsParam.getParaOffset(), secondsParam.getParaLen()));
        BParam msParam = CacheManager.getBParam(satelliteId, "YY002");
        int ms = ByteUtil.toInt(ByteUtil.subByLength(this.data, msParam.getParaOffset(), msParam.getParaLen()));
        Timestamp satelliteTime = new Timestamp(frameParseConfig.getSatelliteTimeBaseTime().getTime() + seconds * 1000L + ms);
        if (!parseConfig.isTempParse()) {
            /* 将解析出的星时置入缓存 */
            CacheManager.cacheSatelliteTime(satelliteId, super.taskId, this.delayFlag, satelliteTime);
        }
        return satelliteTime;
    }

    @Data
    public static class PackageSearchResult {
        /**
         * 卫星对象
         */
        private BSatellite satellite;
        /**
         * 卫星id
         */
        private Long satelliteId;
        /**
         * 遥测解析配置
         */
        private TelemetryParseConfig parseConfig;
        /**
         * 上一帧遗留遥测包
         */
        private RegularTelemetryPackage leftPackage;
        /**
         * 实时固定遥测包
         */
        private RegularTelemetryPackage fixedPackage;
        /**
         * 延遥固定遥测包
         */
        private List<RegularTelemetryPackage> delayedFixedPackages = new ArrayList<>();
        /**
         * 遥测帧数据域中的遥测包（除去延遥固定遥测包、与上一帧遗留包）
         * 遥测包数量不会超过20，设定初始容量防止扩容
         */
        private List<RegularTelemetryPackage> normalPackages = new ArrayList<>(20);
        /**
         * 上一帧遗留数据
         */
        private byte[] leftData;

        /**
         * 需要拆参的遥测包
         * 遥测包数量不会超过20，设定初始容量防止扩容
         */
        private List<RegularTelemetryPackage> processPackages = new ArrayList<>(20);

        public void setSatellite(BSatellite satellite) {
            this.satellite = satellite;
            this.satelliteId = satellite.getId();
        }

        public void setFixedPackage(RegularTelemetryPackage fixedPackage) throws Exception {
            /* 提取星时 */
            Timestamp satelliteTime = fixedPackage.extractSatelliteTime();
            /* 设置插入时间*/
            Timestamp frameInsertTime = fixedPackage.getInsertTime();
            /* 设置包时间配置配置 */
            fixedPackage.setParseTimeConfig(satelliteTime, frameInsertTime);
            /* 设置包对象 */
            this.fixedPackage = fixedPackage;
            this.processPackages.add(fixedPackage);
        }

        public void setLeftPackage(RegularTelemetryPackage leftPackage) {
            /* 设置遗留包星时为上一帧星时 */
            DelayFlagEnum delayFlag = leftPackage.getDelayFlag();
            Timestamp satelliteTime = CacheManager.getSatelliteTime(this.satelliteId, parseConfig.getTelemetryPlanId(), delayFlag);
            if (satelliteTime == null) {
                return;
            }
            /* 设置遗留包插入时间为上一帧插入时间 */
            Timestamp frameInsertTime = leftPackage.getInsertTime();
            /* 设置包时间配置配置 */
            leftPackage.setParseTimeConfig(satelliteTime, frameInsertTime);
            /* 设置包对象 */
            this.leftPackage = leftPackage;
            this.processPackages.add(leftPackage);
        }

        public void addDelayedFixedPackage(RegularTelemetryPackage pkg) throws Exception {
            /* 提取星时 */
            Timestamp satelliteTime = pkg.extractSatelliteTime();
            /* 设置插入时间*/
            Timestamp frameInsertTime = pkg.getInsertTime();
            /* 设置包时间配置配置 */
            pkg.setParseTimeConfig(satelliteTime, frameInsertTime);
            /* 设置包对象 */
            this.delayedFixedPackages.add(pkg);
            this.processPackages.add(pkg);
        }

        public void addPackages(RegularTelemetryPackage pkg) {
            /* 获取星时 */
            DelayFlagEnum delayFlag = pkg.getDelayFlag();
            Timestamp satelliteTime = CacheManager.getSatelliteTime(this.satelliteId, parseConfig.getTelemetryPlanId(), delayFlag);
            if (!parseConfig.isTempParse()) {
                if (delayFlag == DelayFlagEnum.DELAYED && satelliteTime == null) {
                    log.error("{},当前暂无delayedSatelliteTime，当前遥测帧延时遥测包{}已被丢弃！", this.satellite.getCnName(), pkg.getPkg().getPkgDesc());
                    return;
                }
            }
            /* 设置插入时间*/
            Timestamp frameInsertTime = pkg.getInsertTime();
            /* 设置包时间配置配置 */
            pkg.setParseTimeConfig(satelliteTime, frameInsertTime);
            /* 设置包对象 */
            this.normalPackages.add(pkg);
            this.processPackages.add(pkg);
        }

        public void fixDelayPkgSatelliteTime() {
            if (CollectionUtil.isEmpty(this.delayedFixedPackages)
                    || parseConfig.isTempParse()) {
                return;
            }
            Timestamp satelliteTime = this.delayedFixedPackages.get(this.delayedFixedPackages.size() - 1).getSatelliteTime();
            /* 将本帧所有的延遥包星时都改为延遥固定遥测帧星时 */
            this.normalPackages.forEach(normalPackage -> {
                if (normalPackage.getDelayFlag() == DelayFlagEnum.DELAYED) {
                    normalPackage.setSatelliteTime(satelliteTime);
                }
            });
        }

        public void printPackages(Timestamp satelliteTime,Timestamp insertTime) {
            StringBuilder stringBuilder = new StringBuilder(300);
            stringBuilder.append("卫星[").append(this.satellite.getCnName()).append("]拆包成功，星时")
                    .append(DateUtil.formatAccurately(satelliteTime)).append(",接收时间：")
                    .append(DateUtil.formatAccurately(insertTime))
                    .append("，共拆出[").append(processPackages.size()).append("]个包:");
            for (RegularTelemetryPackage handlePkg : processPackages) {
                stringBuilder.append(" ■").append(handlePkg.getDelayFlag().getDesc()).append(handlePkg.getPkg().getPkgDesc());
            }
            log.info(stringBuilder.toString());
        }

        public void setLeftData(byte[] leftData) {
            if (ByteUtil.isAllBytesEqual(leftData, (byte) 0xAA)) {
                return;
            }
            if (leftData.length > 300) {
                // 包长最大不会超过300，避免因为异常情况导致数据无限留给下一帧
                this.leftData = null;
                return;
            }

            this.leftData = leftData;
        }

        public Timestamp getRealtimeSatelliteTime() {
            return this.fixedPackage.getSatelliteTime();
        }
    }
}
