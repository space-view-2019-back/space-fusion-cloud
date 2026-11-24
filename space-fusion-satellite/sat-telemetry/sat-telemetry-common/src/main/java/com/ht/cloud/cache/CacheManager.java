package com.ht.cloud.cache;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.ht.cloud.cache.key.DoubleCompositeCacheKey;
import com.ht.cloud.cache.key.ParamDataCacheKey;
import com.ht.cloud.cache.key.SatelliteTimeCacheKey;
import com.ht.cloud.cache.key.TrebleCompositeCacheKey;
import com.ht.cloud.cache.wrapper.BytesWrapper;
import com.ht.cloud.model.bo.HandleWatchRule;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.enums.ProcIdTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.service.impl.TDBFrameDataServiceImpl;
import com.ht.cloud.telemetry.ParamProcessCache;
import com.ht.cloud.telemetry.frame.RegularTelemetryFrame;
import com.ht.cloud.telemetry.param.ProtocolParam;
import com.ht.cloud.telemetry.param.factory.CustomFunctionFactory;
import com.ht.cloud.thread.TelemetryPlaybackThread;
import com.ht.cloud.utils.*;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.*;
import com.sf.mq.service.IRocketMQService;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.File;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-25
 */
@Slf4j
@Order(2)
@Component
public class CacheManager extends CacheUtil implements CommandLineRunner {
    /* ++++++++++++++++++++++++++++++++++BSatellite相关缓存++++++++++++++++++++++++++++++++++ */
    /**
     * 遥测参数解析映射存储
     * key-ParamProcessCacheKey
     * value-CaffeineCache<rawValue,ParamProcessCache>
     * 单星内存占用约50MB
     */
    @Getter
    private static final Cache<Long, Cache<BytesWrapper, ParamProcessCache>> paramIdProcessCacheMap = Caffeine.newBuilder().build();

    /* ++++++++++++++++++++++++++++++++++BParam相关缓存++++++++++++++++++++++++++++++++++ */
    /**
     * 遥测帧数据缓存，用于遥测帧去重
     * key-satelliteId
     * value-CaffeineCache<frame,flag>
     */
    private static final Cache<Long, Cache<BytesWrapper, Integer>> satelliteIdFrameCacheMap = Caffeine.newBuilder().build();
    /**
     * 遥测参数数据缓存（用于组装自定义遥测参数）
     * key-paramId&taskId&delayFlag
     * value-BParamData
     */
    private static final Map<ParamDataCacheKey, BParamData> paramIdParamDataMap = new ConcurrentHashMap<>();

    /* ++++++++++++++++++++++++++++++++++BPackage相关缓存++++++++++++++++++++++++++++++++++ */
    /**
     * 卫星实遥/延遥当前解析星上时间缓存
     * key-satelliteId+delayFlag
     * value-SatelliteTime
     */
    private static final Cache<SatelliteTimeCacheKey, Timestamp> satelliteTimeCache = Caffeine.newBuilder().expireAfterAccess(Duration.ofMinutes(10)).build();
    /**
     * 微厘卫星实遥/延遥当前解析星上时间缓存
     * key-satelliteId+delayFlag+satelliteTime
     * value-count
     */
    private static final Cache<String, AtomicInteger> alnesSatelliteTimeCache = Caffeine.newBuilder().expireAfterAccess(Duration.ofSeconds(5)).build();
    /**
     * 卫星遥测帧解析对象缓存
     * key-satelliteId+taskId
     * value-RegularTelemetryFrame
     */
    private static final Cache<DoubleCompositeCacheKey, RegularTelemetryFrame> RegularTelemetryFrameCache = Caffeine.newBuilder().expireAfterAccess(Duration.ofMinutes(10)).build();
    /**
     * 历史遥测参数值缓存
     * key-用户ID
     * key-paramId value-BParamData
     */
    private static final Map<Long, Map<Long, BParamData>> preParamDataCache = new ConcurrentHashMap<>();
    /**
     * 当前遥测参数值缓存
     * key-用户ID
     * key-paramId value-BParamData
     */
    private static final Map<Long, Map<Long, BParamData>> currentParamDataCache = new ConcurrentHashMap<>();
    /**
     * 参数表达式缓存
     */
    private static final Map<Long, Map<Long, List<HandleWatchRule>>> watchRuleCache = new ConcurrentHashMap<>();

    /* ++++++++++++++++++++++++++++++++++曲线表解析相关缓存++++++++++++++++++++++++++++++++++ */
    /**
     * 表达式缓存
     */
    private static final Map<Long, Map<Long, String>> watchRuleIdCache = new ConcurrentHashMap<>();
    /**
     * 测控圈次的遥测帧缓存，默认20分钟无人访问则过期
     * key-taskId
     * value-遥测帧缓存
     */
    private final static Cache<Long, List<BFrameData>> taskIdFrameDataListCache = Caffeine.newBuilder().expireAfterAccess(Duration.ofMinutes(20)).build();
    /**
     * 表达式判断次数缓存
     */
    private static final Cache<Long, Map<Long, AtomicInteger>> paramFormulaValidCountCache = Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(10)).build();
    /**
     * 参数报警缓存
     */
    private static final Cache<Long, Map<String, String>> paramErrorMessageCache = Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(10)).build();

    /* ++++++++++++++++++++++++++++++++++RegularTelemetryFrame解析相关缓存++++++++++++++++++++++++++++++++++ */
    /**
     * 建立遥测包与遥测参数的缓存（仅用于遥测解析，因为会过滤掉解析规则错误的参数）
     */
    public static final String CURVE_REGEX = "^Q\\d{3}|CV_[0-9A-Z]{3,10}$";
    public static final String DESCRIPTION_REGEX = "^(\\d+-[^|]+)(\\|(\\d+-[^|]+))*$";
    /**
     * 卫星对象缓存
     */
    @Getter
    private static Map<Long, BSatellite> SATELLITE_ID_TO_BSATELLITE_CACHE;
    /**
     * 遥测参数代号与遥测参数映射缓存
     * key-satelliteId+paramCode
     * value-BParam
     */
    private static Map<DoubleCompositeCacheKey, BParam> paramCodeBParamCache;
    /**
     * 遥测参数代号与遥测参数映射缓存
     * key-paramId
     * value-BParam
     */
    private static Map<Long, BParam> paramIdBParamCache;
    /**
     * 遥测包匹配模式缓存
     * key-satelliteId
     * value-Pattern
     */
    private static Map<Long, Pattern> alnesPkgPatternCache;
    /**
     * 卫星与遥测包基础数据缓存
     * key-satelliteId
     * value-List<BPackage>
     */
    private static Map<Long, List<BPackage>> satIdPkgsMap;

    /* ++++++++++++++++++++++++++++++++++自定义包/自定义参相关缓存++++++++++++++++++++++++++++++++++ */
    /**
     * 遥测包基础数据缓存
     * key-satelliteId+pkgFlag
     * value-BPackage
     */
    private static Map<DoubleCompositeCacheKey, BPackage> pkgFlagPkgsMap;

    /* ++++++++++++++++++++++++++++++++++健康判读相关缓存++++++++++++++++++++++++++++++++++ */
    /**
     * 遥测包基础数据缓存
     * key-satelliteId+pkgFlagByte
     * value-BPackage
     */
    private static Map<DoubleCompositeCacheKey, BPackage> pkgFlagBytesPkgsMap;
    /**
     * 遥测参数代号与遥测参数映射缓存
     * key-pkgId
     * value-BPackage
     */
    private static Map<Long, BPackage> pkgIdBPkgCache;
    /**
     * 遥测包对应的遥测参数缓存
     * key-pkgId
     * value-BParams
     */
    private static Map<Long, List<BParam>> pkgBParamsCache;
    /**
     * 曲线表缓存
     * key-satelliteId+curveCode
     * value-BCurve
     */
    private static Map<DoubleCompositeCacheKey, BCurve> codeBCurveCache;

    /* ++++++++++++++++++++++++++++++++++测控圈次相关缓存++++++++++++++++++++++++++++++++++ */
    /**
     * 曲线点表缓存
     * key-satelliteId+curveId
     * value-List<BCurvePoint>
     */
    private static Map<DoubleCompositeCacheKey, List<BCurvePoint>> curveIdBCurvePointsCache;
    /**
     * 温度表缓存
     * key-satelliteId+paramCode
     * value-BTemperature
     */
    private static Map<DoubleCompositeCacheKey, BTemperature> paramCodeBTemperatureCache;
    /**
     * 热敏电阻表缓存
     * key-thermistorId
     * value-BThermistor
     */
    private static Map<Long, BThermistor> idBThermistorCache;
    /**
     * 参数id与参数解析器映射缓存
     * key-参数id
     * value-ProtocolParam
     */
    private static Map<Long, ProtocolParam> paramIdProtocolParamMap;
    /**
     * 自定义参数id-自定义参数解析工厂映射缓存
     * key-自定义参数id
     * value-自定义参数解析工厂
     */
    private static Map<Long, CustomFunctionFactory> paramIdCustomFunctionFactoryMap;
    /**
     * 上下行秘钥存储
     * key  卫星ID 遥控/遥测   +  序号
     * value    秘钥
     */
    private static Map<String, String> satelliteAesKeyMap;
    /**
     * 卫星正在使用的AES秘钥
     */
    @Getter
    private static Map<Long, String> satelliteUseAesKeyMap = new HashMap<>();

    @Getter
    private static Map<TrebleCompositeCacheKey, BPackage> subPackageMap = new HashMap<>();

    /**
     * 临时路径的获取
     */
    @Getter
    private static String tempPath;

    /**
     * 回放线程集合
     **/
    @Getter
    private static final Map<String, TelemetryPlaybackThread> telemetryPlaybackThreadMap = new HashMap<>();

    @Getter
    private static Map<Long, String> mobileMap = new HashMap<>();



    private static String getAesKeyFmt(Long satelliteId, boolean isTelemetry, int keySeq) {
        return String.format("%s_%s_%s", satelliteId, isTelemetry, keySeq);
    }

    public static String getCacheAesKey(Long satelliteId, boolean isTelemetry, int keySeq) {
        return satelliteAesKeyMap.get(getAesKeyFmt(satelliteId, isTelemetry, keySeq));
    }

    /**
     * 建立satelliteID+paramCode-bParam映射缓存
     */
    private static void buildParamCodeBParamCache() {
        paramCodeBParamCache = SpringUtil.getBean(IBParamService.class)
                .list()
                .stream()
                .collect(Collectors.toMap(e -> new DoubleCompositeCacheKey(e.getSatelliteId(), e.getParaCode()), e -> e));
        log.info("[缓存]Key：[{}]，Value：[{}]映射创建完毕...", "SatelliteID+ParamCode", "BParam");

    }


    /**
     * 获取遥测参数配置
     */
    public static BParam getBParam(Long satelliteId, String paraCode) {
        return paramCodeBParamCache.get(new DoubleCompositeCacheKey(satelliteId, paraCode));
    }

    /**
     * 建立paramId-bParam映射缓存
     */
    public static void buildParamIdBParamCache() {
        paramIdBParamCache = SpringUtil
                .getBean(IBParamService.class)
                .list()
                .stream()
                .collect(Collectors.toMap(BParam::getId, e -> e));
        log.info("[缓存]Key：[{}]，Value：[{}]映射创建完毕...", "ParamId", "BParam");
    }

    /**
     * 获取遥测参数配置
     */
    public static BParam getBParam(Long paramId) {
        return paramIdBParamCache.get(paramId);
    }

    /**
     * 建立卫星缓存
     * key-satlliteId
     * value-BSatellite
     */
    private static void buildSatelliteIdToBSatelliteCache() {
        SATELLITE_ID_TO_BSATELLITE_CACHE = SpringUtil.getBean(IBSatelliteService.class)
                .list()
                .stream()
                .collect(Collectors.toMap(BSatellite::getId, e -> e));
        log.info("[缓存]Key：[{}]，Value：[{}]映射创建完毕...", "SatelliteId", "BSatellite");

    }

    public void initTdTablePartition(boolean dropTable){
//        SATELLITE_ID_TO_BSATELLITE_CACHE.forEach((satelliteId,satInfo)->{
            Long satelliteId = Long.parseLong("2054843967530471424");
            if(dropTable){
                SpringUtil.getBean(ITDBFrameDataService.class).dropTables(satelliteId);
            }else{
                SpringUtil.getBean(ITDBFrameDataService.class).partition(List.of(satelliteId));
            }
            List<BPackage> packageList =  SpringUtil.getBean(IBPackageService.class).lambdaQuery()
                    .select(BPackage::getId).eq(ObjectUtil.isNotNull(satelliteId), BPackage::getSatelliteId,satelliteId).list();
            ITDBPackageDataService dataService = SpringUtil.getBean(ITDBPackageDataService.class);
        if(dropTable){
            packageList.forEach(item-> dataService.dropTables(item.getId()));
        }else{
            dataService.partition(packageList.stream().map(BPackage::getId).collect(Collectors.toSet()));
        }
//        });
        log.info("initTdTablePartition=完毕");
    }

    /**
     * 获取卫星缓存
     *
     * @param satelliteId 卫星id
     */
    public static BSatellite getBSatellite(Long satelliteId) {
        return SATELLITE_ID_TO_BSATELLITE_CACHE.get(satelliteId);
    }

    /**
     * 根据卫星 ID 获取对应的中文名称
     *
     * @param satelliteId 卫星的唯一标识 ID，类型为 Long
     * @return 卫星的中文名称。如果卫星不存在，返回 "Unknown"
     */
    public static String getBSatelliteCnName(Long satelliteId) {
        BSatellite satellite = getBSatellite(satelliteId);
        return satellite == null ? "Unknown" : satellite.getCnName();
    }

    /**
     * 缓存卫星遥测参数数据
     *
     * @param paramId   参数id
     * @param paramData 待缓存的遥测参数
     */
    public static void cacheParamData(Long taskId, Long paramId, DelayFlagEnum delayFlagEnum, BParamData paramData) {
        paramIdParamDataMap.put(new ParamDataCacheKey(taskId, paramId, delayFlagEnum), paramData);
    }

    /**
     * 获取卫星遥测参数数据缓存
     *
     * @param paramId 参数id
     */
    public static BParamData getParamData(Long taskId, Long paramId, DelayFlagEnum delayFlagEnum) {
        return paramIdParamDataMap.get(new ParamDataCacheKey(taskId, paramId, delayFlagEnum));
    }

    /**
     * 获取遥测参数工程值
     *
     * @param paramId 参数id
     */
    public static Double getParamValue(Long taskId, Long paramId, DelayFlagEnum delayFlagEnum) {
        BParamData paramData = getParamData(taskId, paramId, delayFlagEnum);
        if (paramData == null) {
            return null;
        }
        return paramData.getParamValue();
    }

    /**
     * 获取遥测参数工程值
     *
     * @param satelliteId 卫星id
     * @param paramCode   参数代号
     */
    public static Double getParamValue(Long taskId, Long satelliteId, String paramCode, DelayFlagEnum delayFlagEnum) {
        return getParamValue(taskId, getBParam(satelliteId, paramCode).getId(), delayFlagEnum);
    }

    /**
     * 判断遥测帧是否重复
     */
    public static Boolean isFrameExist(Long satelliteId, byte[] frame) {
        Cache<BytesWrapper, Integer> frameCacheMap = satelliteIdFrameCacheMap.getIfPresent(satelliteId);
        if (ObjectUtil.isNull(frameCacheMap)) {
            return false;
        }
        return ObjectUtil.isNotNull(frameCacheMap.getIfPresent(new BytesWrapper(frame)));
    }

    public static void recordFrame(Long satelliteId, byte[] frame) {
        Cache<BytesWrapper, Integer> frameCacheMap = satelliteIdFrameCacheMap.getIfPresent(satelliteId);
        /* 先判断对应卫星是否存在帧缓存Map */
        if (ObjectUtil.isNull(frameCacheMap)) {
            frameCacheMap = Caffeine
                    .newBuilder()
                    .maximumSize(256)
                    .build();
            satelliteIdFrameCacheMap.put(satelliteId, frameCacheMap);
        }
        /* 将源码值与工程值映射关系置入缓存 */
        frameCacheMap.put(new BytesWrapper(frame), 1);
    }

    /**
     * 缓存参数解析映射
     */
    public static void putParamProcessCache(Long paramId, byte[] unmaskedRawValue, String rawValue, Double paramValue, String paramValueDetail) {
        Cache<BytesWrapper, ParamProcessCache> rawValueParamProcessCacheMap = paramIdProcessCacheMap.getIfPresent(paramId);
        /* 先判断对应参数是否存在缓存 */
        if (rawValueParamProcessCacheMap == null) {
            rawValueParamProcessCacheMap = Caffeine
                    .newBuilder()
                    .maximumSize(9999)
                    .build();
            paramIdProcessCacheMap.put(paramId, rawValueParamProcessCacheMap);
        }

        /* 将源码值与工程值映射关系置入缓存 */
        rawValueParamProcessCacheMap.put(new BytesWrapper(unmaskedRawValue), new ParamProcessCache(rawValue, paramValue, paramValueDetail));
    }

    /**
     * 获取参数解析缓存
     *
     * @param paramId  参数id
     * @param rawValue 源码值
     */
    public static ParamProcessCache getParamProcessCache(Long paramId, byte[] rawValue) {
        Cache<BytesWrapper, ParamProcessCache> rawValueParamProcessCacheMap = paramIdProcessCacheMap.getIfPresent(paramId);
        if (rawValueParamProcessCacheMap == null) {
            return null;
        }
        return rawValueParamProcessCacheMap.getIfPresent(new BytesWrapper(rawValue));
    }

    /**
     * 建立遥测包基础数据缓存
     */
    private static void buildPkgFlagPkgsCache() {
        pkgFlagPkgsMap = new HashMap<>();
        pkgFlagBytesPkgsMap = new HashMap<>();
        satIdPkgsMap.forEach((satelliteId, packages) -> packages.forEach(pkg -> {
            String pkgFlag = pkg.getPkgFlag();
            if (StrUtil.isEmpty(pkgFlag)) {
                return;
            }
            pkgFlagPkgsMap.put(new DoubleCompositeCacheKey(satelliteId, pkgFlag), pkg);
            pkgFlagBytesPkgsMap.put(new DoubleCompositeCacheKey(satelliteId, HexUtil.hexToInt(pkgFlag)), pkg);
            if (StrUtil.isNotBlank(pkg.getSubFlag())) {
                subPackageMap.put(new TrebleCompositeCacheKey(pkg.getSatelliteId(), pkg.getPkgFlag(), pkg.getSubFlag()), pkg);
            }
        }));
        log.info("[缓存]Key：[{}]，Value：[{}]映射创建完毕...", "PkgFlag", "Packages");
    }

    /**
     * 获取遥测包基础数据缓存
     *
     * @param satelliteId 卫星id
     * @param pkgCode     遥测包标识
     */
    public static BPackage getBPackage(Long satelliteId, String pkgCode) {
        return pkgFlagPkgsMap.get(new DoubleCompositeCacheKey(satelliteId, pkgCode));
    }

    /**
     * 获取遥测包基础数据缓存
     *
     * @param satelliteId 卫星id
     * @param pkgCode     遥测包标识
     */
    public static BPackage getBPackage(Long satelliteId, byte pkgCode) {
        return pkgFlagBytesPkgsMap.get(new DoubleCompositeCacheKey(satelliteId, pkgCode & 0xFF));
    }

    /**
     * 获取遥测包基础数据缓存
     *
     * @param satelliteId 卫星id
     * @param pkgCode     遥测包标识
     */
    public static BPackage getBPackage(Long satelliteId, byte[] pkgCode) {
        return pkgFlagBytesPkgsMap.get(new DoubleCompositeCacheKey(satelliteId, ByteUtil.toInt(pkgCode)));
    }

    /**
     * 建立pkgId-bPackage映射缓存
     */
    private static void buildPkgIdBPackageCache() {
        pkgIdBPkgCache = SpringUtil
                .getBean(IBPackageService.class)
                .lambdaQuery()
                .list()
                .stream()
                .collect(Collectors.toMap(BPackage::getId, e -> e));
        log.info("[缓存]Key：[{}]，Value：[{}]映射创建完毕...", "PkgId", "BPackage");
    }

    /**
     * 获取遥测包配置
     */
    public static BPackage getBPackage(Long pkgId) {
        return pkgIdBPkgCache.get(pkgId);
    }

    /**
     * 构建微厘遥测包匹配正则缓存
     */
    private static void buildAlnesPkgPatternCache() {
        List<BSatellite> satellites = SpringUtil.getBean(IBSatelliteService.class)
                .lambdaQuery()
                .eq(BSatellite::getFrameType, BSatellite.FrameTypeEnum.ALNES)
                .list();
        alnesPkgPatternCache = new HashMap<>();
        satellites.forEach(satellite -> {
            Long satelliteId = satellite.getId();
            List<BPackage> packages = satIdPkgsMap.get(satelliteId);
            if (CollectionUtil.isNotEmpty(packages)) {
                StringBuilder regexBuilder = new StringBuilder();
                for (BPackage pkg : packages) {
                    regexBuilder.append(String.format("(%s%s)", pkg.getPkgFlag(), HexUtil.toFixedLengthHexString(pkg.getPkgLen(), 4)))
                            .append("[0-9A-Z]{").append(pkg.getPkgLen() * 2 - pkg.getPkgFlag().length() - 4).append("}")
                            .append("|");
                }
                regexBuilder.deleteCharAt(regexBuilder.length() - 1);
                Pattern pattern = Pattern.compile(regexBuilder.toString());
                alnesPkgPatternCache.put(satelliteId, pattern);
            }
        });
        log.info("[缓存]Key：[{}]，Value：[{}]映射创建完毕...", "SatelliteId", "AlnesPkgPattern");
    }

    /**
     * 获取微厘遥测包匹配正则缓存
     *
     * @param satelliteId 卫星id
     */
    public static Pattern getAlnesPkgPattern(Long satelliteId) {
        return alnesPkgPatternCache.get(satelliteId);
    }

    private static void buildPkgBParamsCache() {
        Map<Long, List<BParam>> pkgIdParamsMap = SpringUtil.getBean(IBParamService.class)
                .lambdaQuery()
                .ne(BParam::getProcId, ProcIdTypeEnum.UNKNOWN.getType())
                .isNotNull(BParam::getParaOffset)
                .isNotNull(BParam::getParaLen)
                .isNotNull(BParam::getParaMask)
                .list()
                .stream()
                .collect(Collectors.groupingBy(BParam::getPkgId));

        Iterator<Map.Entry<Long, List<BParam>>> pkgBParamsCacheIterator = pkgIdParamsMap.entrySet().iterator();
        while (pkgBParamsCacheIterator.hasNext()) {
            Map.Entry<Long, List<BParam>> entry = pkgBParamsCacheIterator.next();
            Long pkgId = entry.getKey();
            List<BParam> params = entry.getValue();

            BPackage pkg = getBPackage(pkgId);
            if (pkg == null) {
                pkgBParamsCacheIterator.remove();
                continue;
            }
            Iterator<BParam> iterator = params.iterator();
            while (iterator.hasNext()) {
                BParam param = iterator.next();
                Integer paraOffset = param.getParaOffset();
                Integer paraLen = param.getParaLen();
                Integer pkgLen = pkg.getPkgLen();
                String paraCode = param.getParaCode();
                Long satelliteId = param.getSatelliteId();
                String paraMask = param.getParaMask();
                /* 移除字节超出包长度的遥测参数 */
                if (paraOffset + paraLen > (pkgLen + 1)) {
                    log.info("[{}]参数[{}]错误，包长度:[{}]，paraOffset:[{}]，paraLen:[{}]，已移除！",
                            satelliteId, paraCode, pkgLen, paraOffset, paraLen);
                    iterator.remove();
                    continue;
                }
                /* 移除掩码值错误与移除掩码值为0的遥测参数 */
                if (StrUtil.isEmpty(paraMask) || param.getBitStart() == null || param.getBitStart() == -1) {
                    log.info("[{}]参数[{}]错误，掩码值[{}]错误，已移除！",
                            satelliteId, paraCode, paraMask);
                    iterator.remove();
                    continue;
                }
                /* 修正掩码值 */
                Boolean valid = fixParamMask(iterator, param);
                if (!valid) {
                    continue;
                }
                initPramDescHandle(param);
            }
        }
        pkgBParamsCache = pkgIdParamsMap;
        log.info("[缓存]Key：[{}]，Value：[{}]映射创建完毕...", "PkgId", "BParams");
    }

    /**
     * 初始化参数描述类型
     */
    public static void initPramDescHandle(BParam param) {
        String paraCode = param.getParaCode();
        Long satelliteId = param.getSatelliteId();
        String procDesc = param.getProcDesc();
        /* 生成descriptionMap，若发现错误的描述类型说明则一同修正 */
        ProcIdTypeEnum procId = param.getProcId(); // 使用修正后的procId
        boolean isFixed = false;
        if (procId == ProcIdTypeEnum.DESCRIPTION && StrUtil.isNotEmpty(procDesc) && RegexUtil.test(procDesc, DESCRIPTION_REGEX)) {
            HashMap<Long, String> descriptionMap = new HashMap<>();
            String[] splitProcDesc = procDesc.split("\\|"); // 根据|将每种描述分隔开
            for (String procDescTemp : splitProcDesc) {
                String[] split = procDescTemp.split("-");
                try {
                    descriptionMap.put(Long.parseLong(split[0]), split[1]);
                } catch (Exception e) {
                    // “描述类型“描述错误，报错并修正，用于处理"51表示阳极电流判读延时设置成功"缺少中间"-"类型错误
                    isFixed = true;
                    final String regex = "(\\d+)(.*)"; // 匹配数字作为键，后面的所有字符作为值
                    Matcher matcher = RegexUtil.getMatcher(regex, procDescTemp);
                    if (matcher.find()) {
                        // 提取匹配到的键和值
                        descriptionMap.put(Long.parseLong(matcher.group(1)), matcher.group(2).trim());
                    }
                }
            }

            param.setDescriptionMap(descriptionMap);
            if (isFixed) {
                log.info("[{}]参数[{}]协议描述错误，协议描述[{}]修正为[{}]", getBSatelliteCnName(satelliteId), paraCode, procDesc, descriptionMap);
            }
        }
    }

    /**
     * 修复参数的掩码值，并根据规则调整掩码长度、偏移量和参数长度。
     *
     * @param iterator 参数迭代器，用于在集合中操作当前参数
     * @param param    当前需要修复的参数对象
     * @return 如果参数被移除或修复失败返回 false，否则返回 true
     */
    private static Boolean fixParamMask(Iterator<BParam> iterator, BParam param) {
        // 获取参数的相关属性
        String paraMask = param.getParaMask();
        Integer paraLen = param.getParaLen();
        Long satelliteId = param.getSatelliteId();
        String paraCode = param.getParaCode();
        Integer paraOffset = param.getParaOffset();

        // 移除掩码的前缀 "0x"
        paraMask = paraMask.replace("0x", "");

        // 如果掩码全为0，移除该参数
        if (StrUtil.isAllCharsEqual(paraMask, '0')) {
            iterator.remove();
            return false;
        }

        // 修复掩码值长度
        int paraMaskLen = paraMask.length();
        int paramHexLen = paraLen << 1; // 参数长度转为十六进制字符长度
        if (paraMaskLen < paramHexLen) {
            // 如果掩码为奇数长度，补充为偶数
            paraMask = StrUtil.padPre(paraMask, paramHexLen, '0');
            log.info("[{}]参数[{}]错误，掩码值[{}]为奇数个，已补0！", satelliteId, paraCode, paraMask);
            param.setParaMask("0x" + paraMask);
        } else if (paraMaskLen > paramHexLen) {
            log.info("[{}]参数[{}]错误，掩码值[{}]长度超过参数字节长度，已移除！", satelliteId, paraCode, paraMask);
            iterator.remove();
            return false;
        }

        // 缩减不必要的掩码值
        boolean fix = false;
        String fixedParamMask = paraMask;

        // 处理掩码值头部连续的 "00"
        Matcher headMatcher = RegexUtil.getMatcher("^(0+)", paraMask);
        if (headMatcher.find()) {
            int headerZeroByteCount = headMatcher.group().length() >> 1; // 计算连续 "00" 的字节数
            if (headerZeroByteCount > 0) {
                fixedParamMask = fixedParamMask.substring(headerZeroByteCount << 1);
                param.setParaOffset(paraOffset + headerZeroByteCount); // 调整偏移量
                param.setParaLen(fixedParamMask.length() >> 1); // 调整参数长度
                fix = true;
            }
        }

        // 处理掩码值尾部连续的 "00"
        Matcher tailMatcher = RegexUtil.getMatcher("(0+)$", paraMask);
        if (tailMatcher.find()) {
            int tailZeroByteCount = tailMatcher.group().length() >> 1; // 计算连续 "00" 的字节数
            if (tailZeroByteCount > 0) {
                fixedParamMask = fixedParamMask.substring(0, fixedParamMask.length() - (tailZeroByteCount << 1));
                param.setParaLen(fixedParamMask.length() >> 1); // 调整参数长度
                fix = true;
            }
        }

        // 如果掩码进行了修正，更新参数对象并记录日志
        if (fix) {
            param.setParaMask("0x" + fixedParamMask);
            log.info("[{}]参数[{}]进行优化，掩码值[{}]，paramOffset[{}]，paramLen[{}]，修正后掩码值[{}]，paramOffset[{}],paramLen[{}]",
                    getBSatelliteCnName(satelliteId), paraCode, "0x" + paraMask, paraOffset, paraLen, fixedParamMask, param.getParaOffset(), param.getParaLen());
        }
        return true;
    }

    /**
     * 获取遥测包对应的遥测参数列表
     */
    public static List<BParam> getPkgBParams(Long pkgId) {
        return pkgBParamsCache.get(pkgId);
    }

    /**
     * 缓存key-satelliteid_curveCode value-BCurve的Map
     */
    private static void buildCodeBCurveCache() {
        codeBCurveCache = new HashMap<>();
        SpringUtil.getBean(IBCurveService.class)
                .list()
                .stream()
                .collect(Collectors.groupingBy(BCurve::getSatelliteId))
                .forEach((satelliteId, curves) -> curves.forEach(curve -> codeBCurveCache.put(new DoubleCompositeCacheKey(satelliteId, curve.getCode()), curve)));
    }

    /**
     * 获取BCurve缓存
     */
    public static BCurve getCurve(Long satelliteId, String curveCode) {
        return codeBCurveCache.get(new DoubleCompositeCacheKey(satelliteId, curveCode));
    }

    /**
     * 缓存key-curve_id value-BCurvePoints的Map
     */
    private static void buildCurveIdBCurvePointsCache() {
        curveIdBCurvePointsCache = new HashMap<>();
        /* 聚合所有星的曲线点，再将每颗星的曲线点按照curveId进行再次分组 */
        SpringUtil.getBean(IBCurvePointService.class)
                .lambdaQuery()
                .orderByAsc(BCurvePoint::getSatelliteId, BCurvePoint::getCurveId, BCurvePoint::getPointX)
                .list()
                .stream()
                .collect(Collectors.groupingBy(BCurvePoint::getSatelliteId))
                .forEach((satelliteId, curvePoints) -> curvePoints.stream()
                        .collect(Collectors.groupingBy(BCurvePoint::getCurveId))
                        .forEach((curveId, curvePointList) -> curveIdBCurvePointsCache.put(new DoubleCompositeCacheKey(satelliteId, curveId), curvePointList)));
    }

    /**
     * 获取BCurvePoints缓存
     */
    public static List<BCurvePoint> getCurvePoints(Long satelliteId, String curveId) {
        return curveIdBCurvePointsCache.get(new DoubleCompositeCacheKey(satelliteId, curveId));
    }

    /**
     * key-satelliteId_paramCode value-BTemperature
     */
    private static void buildTemperatureCache() {
        paramCodeBTemperatureCache = new HashMap<>();
        SpringUtil.getBean(IBTemperatureService.class)
                .list()
                .stream()
                .collect(Collectors.groupingBy(BTemperature::getSatelliteId))
                .forEach((satelliteId, rules) -> rules.forEach(e -> paramCodeBTemperatureCache.put(new DoubleCompositeCacheKey(satelliteId, e.getParamCode()), e)));
    }

    /**
     * 获取BTemperature缓存
     */
    public static BTemperature getTemperature(Long satelliteId, String paramCode) {
        return paramCodeBTemperatureCache.get(new DoubleCompositeCacheKey(satelliteId, paramCode));
    }

    /**
     * key-thermistorId value-BThermistor
     */
    private static void buildIdThermistorCache() {
        idBThermistorCache = new HashMap<>();
        SpringUtil.getBean(IBThermistorService.class)
                .list()
                .forEach(e -> idBThermistorCache.put(e.getId(), e));
    }

    /**
     * 获取BThermistor缓存
     */
    public static BThermistor getThermistor(Long thermistorId) {
        return idBThermistorCache.get(thermistorId);
    }

    /**
     * 建立satId与pkgList之间的缓存
     */
    private static void buildSatIdPkgListCache() {
        satIdPkgsMap = SpringUtil.getBean(IBPackageService.class)
                .lambdaQuery()
                .orderByAsc(BPackage::getUpdateTime)
                .list()
                .stream()
                .collect(Collectors.groupingBy(BPackage::getSatelliteId));
        log.info("[缓存]Key：[{}]，Value：[{}]映射创建完毕...", "SatelliteId", "BPackageList");
    }

    /**
     * 刷新包解析规则
     *
     * @param satelliteId 卫星ID
     * @param packageList 需要更新的遥测包
     */
    public static void refreshPackageCache(Long satelliteId, List<BPackage> packageList) {
        if (CollectionUtil.isNotEmpty(packageList)) {
            packageList.forEach(bPackage -> {
                String pkgFlag = bPackage.getPkgFlag();
                // 刷新：遥测包基础数据缓存
                pkgFlagPkgsMap.put(new DoubleCompositeCacheKey(satelliteId, pkgFlag), bPackage);
                pkgFlagBytesPkgsMap.put(new DoubleCompositeCacheKey(satelliteId, HexUtil.hexToInt(pkgFlag)), bPackage);
                // 刷新：卫星与遥测包基础数据缓存
                List<BPackage> oldPackageList = satIdPkgsMap.getOrDefault(satelliteId, new ArrayList<>());
                oldPackageList.removeIf(item -> pkgFlag.equals(bPackage.getPkgFlag()));
                oldPackageList.add(bPackage);
                satIdPkgsMap.putIfAbsent(satelliteId, oldPackageList);
                // 刷新：包缓存
                pkgIdBPkgCache.put(bPackage.getId(), bPackage);
            });
        }
    }

    public static void clearPackageCache(Long satelliteId, List<BPackage> packageList) {
        packageList.forEach(bPackage -> {
            String pkgFlag = bPackage.getPkgFlag();
            // 清除：遥测包基础数据缓存
            pkgFlagPkgsMap.remove(new DoubleCompositeCacheKey(satelliteId, pkgFlag));
            pkgFlagBytesPkgsMap.remove(new DoubleCompositeCacheKey(satelliteId, HexUtil.hexToInt(pkgFlag)));
            // 清除：：卫星与遥测包基础数据缓存
            satIdPkgsMap.get(satelliteId).removeIf(item -> pkgFlag.equals(bPackage.getPkgFlag()));
            // 清除：包缓存
            pkgIdBPkgCache.remove(bPackage.getId());
        });
        SpringUtil.getBean(IBPackageService.class).lambdaUpdate().in(BPackage::getId, packageList.stream().map(BPackage::getId).collect(Collectors.toList()))
                .remove();
    }

    /**
     * 刷新遥测参数解析规则
     *
     * @param satelliteId 卫星ID
     * @param paramList   需要更新的参数列表
     */
    public static void refreshParamCache(Long satelliteId, List<BParam> paramList) {
        if (CollectionUtil.isNotEmpty(paramList)) {
            paramList.forEach(param -> {
                // 刷新：遥测参数代号与遥测参数映射缓存
                paramCodeBParamCache.put(new DoubleCompositeCacheKey(param.getSatelliteId(), param.getParaCode()), param);
                // 刷新：遥测参数ID与遥测参数映射缓存
                paramIdBParamCache.put(param.getId(), param);
                // 刷新：参数id与参数解析器映射缓存
                paramIdProtocolParamMap.put(param.getId(), ProtocolParam.make(param));
                // 刷新：遥测包对应的遥测参数缓存
                List<BParam> cacheParamList = pkgBParamsCache.getOrDefault(param.getPkgId(), new ArrayList<>());
                cacheParamList.removeIf(item -> param.getId().equals(item.getId()));
                cacheParamList.add(param);
                pkgBParamsCache.putIfAbsent(param.getPkgId(), cacheParamList);
                switch (param.getProcId()) {
                    // 描述类刷新
                    case DESCRIPTION -> initPramDescHandle(param);
                    // 刷新：曲线析规则
                    case CURVE, COMPLEMENT_CURVE -> {
                        codeBCurveCache.put(new DoubleCompositeCacheKey(satelliteId, param.getProcDesc()), param.getCurve());
                        curveIdBCurvePointsCache.put(new DoubleCompositeCacheKey(satelliteId, param.getCurve().getId()), param.getCurve().getCurvePointList());
                    }
                    // 刷新：温度解析规则
                    case TEMPERATURE ->
                            paramCodeBTemperatureCache.put(new DoubleCompositeCacheKey(satelliteId, param.getParaCode()), param.getTemperature());
                }
            });
        }
    }

    public static List<Long> clearParamCache(List<BParam> paramList) {
        List<Long> paramIdList = paramList.stream().map(BParam::getId).collect(Collectors.toList());
        paramList.forEach(param -> {
            // 清除：遥测参数代号与遥测参数映射缓存
            paramCodeBParamCache.remove(new DoubleCompositeCacheKey(param.getSatelliteId(), param.getParaCode()));
            // 清除：遥测参数ID与遥测参数映射缓存
            paramIdBParamCache.remove(param.getId());
            // 清除：参数id与参数解析器映射缓存
            paramIdProtocolParamMap.remove(param.getId());
            // 清除：遥测包对应的遥测参数缓存
            pkgBParamsCache.get(param.getPkgId()).removeIf(item -> param.getId().equals(item.getId()));
        });
        SpringUtil.getBean(IBParamService.class).lambdaUpdate().in(BParam::getId, paramIdList)
                .remove();
        return paramIdList;
    }

    /**
     * 缓存各星遥测帧解析对象
     */
    public static void cacheRegularTelemetryFrame(RegularTelemetryFrame frame) {
        RegularTelemetryFrame preFrame = frame.getPreFrame();
        if (preFrame != null) {
            /* 手动中断引用链，避免循环引用 */
            preFrame.setPreFrame(null);
        }

        RegularTelemetryFrameCache.put(new DoubleCompositeCacheKey(frame.getSatellite(), frame.getTaskId()), frame);
    }

    /**
     * 获取各星遥测帧解析对象缓存
     */
    public static RegularTelemetryFrame getRegularTelemetryFrame(Long satelliteId, Long taskId) {
        return RegularTelemetryFrameCache.getIfPresent(new DoubleCompositeCacheKey(satelliteId, taskId));
    }

    /**
     * 缓存微厘卫星实遥/延遥当前解析星上时间
     */
    public static void cacheAlnesSatelliteTime(Long satelliteId, DelayFlagEnum delayFlagEnum, Timestamp satelliteTime) {
        String key = satelliteId.toString() + delayFlagEnum + satelliteTime;
        AtomicInteger counter = alnesSatelliteTimeCache.getIfPresent(key);
        if (counter == null) {
            alnesSatelliteTimeCache.put(key, new AtomicInteger(1));
        } else {
            counter.incrementAndGet();
            alnesSatelliteTimeCache.put(key, counter);
        }
    }

    /**
     * 获取微厘卫星实遥/延遥当前解析星上时间
     */
    public static Timestamp getAlnesSatelliteTime(Long satelliteId, DelayFlagEnum delayFlagEnum, Timestamp satelliteTime) {
        AtomicInteger counter = alnesSatelliteTimeCache.getIfPresent(satelliteId.toString() + delayFlagEnum + satelliteTime);
        return DateUtil.plusMilliseconds(satelliteTime, counter.get());
    }

    /**
     * 缓存卫星实遥/延遥当前解析星上时间
     */
    public static void cacheSatelliteTime(Long satelliteId, Long taskId, DelayFlagEnum delayFlagEnum, Timestamp satelliteTime) {
        satelliteTimeCache.put(new SatelliteTimeCacheKey(satelliteId, taskId, delayFlagEnum), satelliteTime);
    }

    /**
     * 获取卫星实遥/延遥当前解析星上时间缓存
     */
    public static Timestamp getSatelliteTime(Long satelliteId, Long taskId, DelayFlagEnum delayFlag) {
        return satelliteTimeCache.getIfPresent(new SatelliteTimeCacheKey(satelliteId, taskId, delayFlag));
    }

    /**
     * 构建 paramId 到 ProtocolParam 的映射缓存
     * 从 pkgBParamsCache 中提取数据（使用fixParamProtocol后的参数），生成 paramId 和 ProtocolParam 的键值对并存入缓存。
     */
    private static void buildParamIdProtocolParamCache() {
        // 初始化 paramIdProtocolParamMap 缓存容器
        paramIdProtocolParamMap = pkgBParamsCache.entrySet()
                .stream()
                // 使用 flatMap 提取所有 BParam
                .flatMap(entry -> entry.getValue().stream())
                // 将 BParam 的 id 和 ProtocolParam 映射为键值对
                .collect(Collectors.toMap(BParam::getId, ProtocolParam::make));

        log.info("[缓存]Key：[{}]，Value：[{}]映射创建完毕...", "paramId", "ProtocolParam");
    }

    /**
     * 获取参数解析器
     *
     * @param paramId 参数id
     */
    public static ProtocolParam getParamIdProtocolParamCache(Long paramId) {
        return paramIdProtocolParamMap.get(paramId);
    }

    /**
     * 获取自定义参数解析工厂缓存
     */
    public static CustomFunctionFactory getCustomFunctionFactory(BParam param) {
        return paramIdCustomFunctionFactoryMap.computeIfAbsent(param.getId(), id -> CustomFunctionFactory.make(param));
    }

    /**
     * 缓存测控圈次遥测帧
     *
     * @param taskId        测控圈次id
     * @param frameDataList 遥测帧List
     */
    public static void cacheTaskFrameDataList(Long taskId, List<BFrameData> frameDataList) {
        taskIdFrameDataListCache.put(taskId, frameDataList);
    }


    /**
     * 取出测控圈次遥测帧
     *
     * @param taskId 测控圈次id
     */
    public static List<BFrameData> getTaskFrameDataList(Long taskId) {
        return taskIdFrameDataListCache.getIfPresent(taskId);
    }

    /* ++++++++++++++++++++++++++++++++++++++++++++++++++健康判读缓存++++++++++++++++++++++++++++++++++++++++++++++++++ */

    /**
     * 获取历史遥测参数
     *
     * @param paramId 参数id
     */
    public static BParamData getPreParamData(Long userId, long paramId) {
        return preParamDataCache.get(userId).get(paramId);
    }

    /**
     * 缓存历史遥测参数
     *
     * @param paramDataList 遥测参数
     */
    public static void cacheCurrentParamData(Long userId, List<BParamData> paramDataList) {
        paramDataList.forEach(paramData -> {
            Long paramId = paramData.getParamId();
            // 缓存历史值
            BParamData currentParamData = getCurrentParamData(userId, paramId);
            if (currentParamData != null) {
                preParamDataCache.get(userId).put(paramId, currentParamData);
            }
            // 缓存新进值
            currentParamDataCache.get(userId).put(paramId, paramData);
        });
    }

    /**
     * 获取历史遥测参数
     *
     * @param paramId 参数id
     */
    public static BParamData getCurrentParamData(Long userId, long paramId) {
        return currentParamDataCache.get(userId).get(paramId);
    }

    public static void clearCurrentParamData(Long userId) {
        currentParamDataCache.put(userId, new HashMap<>());
    }

    public static void clearPreParamDataCache(Long userId) {
        preParamDataCache.put(userId, new HashMap<>());
    }

    public static void putParamFormula(Long userId, Long paramId, HandleWatchRule watchRule) {
        List<HandleWatchRule> formulaList = watchRuleCache.get(userId).get(paramId);
        if (CollectionUtil.isEmpty(formulaList)) {
            formulaList = new ArrayList<>();
            watchRuleCache.get(userId).put(paramId, formulaList);
        }
        formulaList.add(watchRule);
    }

    public static void clearParamFormula(Long userId) {
        watchRuleCache.put(userId, new HashMap<>());
    }

    public static void removeParamFormula(Long userId, Long paramId, String oldFormula) {
        List<HandleWatchRule> formulaList = watchRuleCache.get(userId).get(paramId);
        if (CollectionUtil.isNotEmpty(formulaList)) {
            formulaList.remove(new HandleWatchRule(oldFormula));
        }
    }

    public static List<HandleWatchRule> getParamFormula(Long userId, Long paramId) {
        return watchRuleCache.get(userId).get(paramId);
    }

    public static void putParamErrorMessage(Long userId, String message, String data) {
        paramErrorMessageCache.getIfPresent(userId).put(message, data);
    }

    public static BPackage getSubPackage(Long satelliteId, String flag, String subFlag) {
        return subPackageMap.get(new TrebleCompositeCacheKey(satelliteId, flag, subFlag));
    }

    public static boolean containsParamErrorMessage(Long userId, String message, String data) {
        Map<String, String> userCacheMap = paramErrorMessageCache.getIfPresent(userId);
        if (CollectionUtil.isEmpty(userCacheMap)) {
            userCacheMap = new HashMap<>();
            paramErrorMessageCache.put(userId, userCacheMap);
        }
        String cacheData = userCacheMap.getOrDefault(message, StrUtil.EMPTY);
        userCacheMap.putIfAbsent(message, data);
        return StrUtil.equals(cacheData, data);
    }

    public static void clearParamErrorMessage(Long userId) {
        paramErrorMessageCache.put(userId, new HashMap<>());
    }

    public static Integer getFormulaValidCount(Long userId, Long ruleId) {
        Map<Long, AtomicInteger> userCacheMap = paramFormulaValidCountCache.getIfPresent(userId);
        if (CollectionUtil.isEmpty(userCacheMap)) {
            userCacheMap = new HashMap<>();
            paramFormulaValidCountCache.put(userId, userCacheMap);
        }
        AtomicInteger atomicInteger = userCacheMap.getOrDefault(ruleId, new AtomicInteger());
        int count = atomicInteger.incrementAndGet();
        userCacheMap.putIfAbsent(ruleId, atomicInteger);
        return count;
    }

    public static void clearFormulaValidCount(Long userId, Long ruleId) {
        Map<Long, AtomicInteger> atomicIntegerMap = paramFormulaValidCountCache.getIfPresent(userId);
        if (CollectionUtil.isNotEmpty(atomicIntegerMap)) {
            atomicIntegerMap.remove(ruleId);
        }
    }

    public static void clearFormulaValidCount(Long userId) {
        paramFormulaValidCountCache.put(userId, new HashMap<>());
    }

    public static void putWatchFormula(Long userId, Long ruleId, String formula) {
        watchRuleIdCache.get(userId).put(ruleId, formula);
    }

    public static void clearWatchFormula(Long userId) {
        watchRuleIdCache.put(userId, new HashMap<>());
    }

    public static String getWatchFormula(Long userId, Long ruleId) {
        return watchRuleIdCache.get(userId).get(ruleId);
    }

    public static Long  getObsPathSatInfo(String obsFilePath){
        AtomicReference<BSatellite> sateRef = new AtomicReference<>();
        List<String> filePath =  Arrays.stream(obsFilePath.split("/")).toList();
        CacheManager.getSATELLITE_ID_TO_BSATELLITE_CACHE().forEach((sid,satInfo)->{
            if(filePath.contains(satInfo.getEnName())){
                sateRef.set(satInfo);
            }
        });
        if(ObjectUtil.isNull(sateRef.get())){
           throw  new InvalidParamException("异常OBS路径： "+obsFilePath);
        }
        return sateRef.get().getId();
    }

    @Override
    public void run(String... args) {
        /* 等待ServiceUtil初始化完毕 */


        log.info("========遥测解析微服务热点数据开始创建...==========");
//        buildSatelliteIdToBSatelliteCache();
//        buildSatIdPkgListCache();
//        buildPkgFlagPkgsCache();
//        buildAlnesPkgPatternCache();
//        buildPkgIdBPackageCache();
//        buildPkgBParamsCache();
//        buildCodeBCurveCache();
//        buildCurveIdBCurvePointsCache();
//        buildTemperatureCache();
//        buildIdThermistorCache();
//        buildParamCodeBParamCache();
//        buildParamIdBParamCache();
//        buildParamIdProtocolParamCache();
//        loadingAesKey();
//        initTempPath();
        initTdTablePartition(true);
        log.info("========遥测解析微服务热点数据创建完毕==========");
    }

    private void loadingAesKey() {
        satelliteAesKeyMap = new HashMap<>();
//        DEnumerate aesConfig = SpringUtil.getBean(IDEnumerateService.class).getByLabel("SAT_AES_KEY");
//        if (ObjectUtil.isNotNull(aesConfig)) {
//            Map<String, List> aseKeyMap = JacksonUtil.jsonToMap(aesConfig.getValue(), String.class, List.class);
//            aseKeyMap.forEach((aesKeyEncInfo, satIdInfos) -> {
//                log.info("========Aes秘钥加载========== {}", satIdInfos);
//                AtomicInteger sortAtomic = new AtomicInteger(0);
//                String aesKeyData = AESUtil.decrypt(aesKeyEncInfo);
//                for (String aesKeyInfo : aesKeyData.split("#")) {
//                    String[] aesKeyInfos = aesKeyInfo.split("@");
//                    boolean isTelemetry = Boolean.valueOf(aesKeyInfos[0]);
//                    int seq = !isTelemetry ? sortAtomic.incrementAndGet() : sortAtomic.get();
//                    for (Object satObj : satIdInfos) {
//                        Long satId = Long.parseLong(satObj.toString());
//                        satelliteAesKeyMap.put(getAesKeyFmt(satId, isTelemetry, seq), aesKeyInfos[1]);
//                    }
//                }
//            });
//        }
        log.info("========Aes秘钥加载完毕========== ");
    }

    /**
     * 初始化系统临时文件路径
     */
    private void initTempPath() {
        try {
            File tempFile = File.createTempFile("test", ".dat");
            tempPath = tempFile.getParent() + File.separator;
            tempFile.deleteOnExit();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }
}
