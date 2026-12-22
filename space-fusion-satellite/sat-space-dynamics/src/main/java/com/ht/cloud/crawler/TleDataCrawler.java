package com.ht.cloud.crawler;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.dtflys.forest.exceptions.ForestRuntimeException;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.forest.entity.dto.SpaceTrackLoginDTO;
import com.ht.cloud.forest.impl.TleClient;
import com.ht.cloud.model.bo.OrbitalElements;
import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.model.bo.tle.EvolutionAnalysisParse;
import com.ht.cloud.model.bo.tle.TleParse;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import com.ht.cloud.model.vo.zte.ZteTlePush;
import com.ht.cloud.service.IBAlnesBasicSatelliteRecordService;
import com.ht.cloud.service.IBAlnesMeanOrbitService;
import com.ht.cloud.service.IBSatelliteFormationParamService;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.service.IBTleService;
import com.ht.cloud.utils.SatelliteFormationUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.orekit.time.AbsoluteDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * @program: sat-manager-cloud
 * @description: TLE数据爬取器，用于从Space-Track.org和Celestrak获取卫星的两行元素（TLE）数据
 * @author: JiachengLai
 * @create: 2022-09-08
 **/
@Order
@Slf4j
@Component
public class TleDataCrawler implements CommandLineRunner {

    /**
     * 启动时执行的任务，用于初始化爬取所有TLE数据
     *
     * @param args 启动参数
     */
    @Override
    public void run(String... args) {
//        crawlAllSources();
    }

    /**
     * 每小时第23分钟执行，爬取所有来源的TLE数据
     * 包括从Space-Track.org和Celestrak抓取数据
     */
    @Scheduled(cron = "0 23 * * * ?")
    public void crawlAllSources() {
        // 从缓存中获取需要爬取TLE数据的卫星列表
        List<BSatellite> satellites = CacheManager.satelliteIdToBSatelliteCache
                .values()
                .stream()
                .filter(e -> e.getStatus() && StrUtil.isNotEmpty(e.getCatalogNumber()) && ObjectUtil.isEmpty(e.getRetireTime()))
                .toList();

        // 用于存储爬取到的TLE数据列表
        List<BTle> crawledTleList = new ArrayList<>(satellites.size() << 1);

        // 从Space-Track.org爬取TLE数据
        try {
            log.info("[Space-Track Crawler]开始爬取TLE数据...");
            List<BTle> crawledFromSpaceTrack = crawlFromSpaceTrack(satellites);
            crawledTleList.addAll(crawledFromSpaceTrack);
        } catch (Exception e1) {
            if (e1.getMessage().contains("timeout")) {
                log.error("[Space-Track Crawler]爬取超时！");
            } else {
                log.error("[Space-Track Crawler]爬取失败！", e1);
            }
        }
        if(CollectionUtil.isEmpty(crawledTleList)) {
            // 从Celestrak爬取TLE数据
            log.info("[Celestrak Crawler]开始爬取TLE数据...");
            for (BSatellite satellite : satellites) {
                try {
                    crawledTleList.add(crawlFromCelestrak(satellite));
                    ThreadUtil.sleep(30*1000);
                } catch (Exception e2) {
                    if (!e2.getMessage().contains("403 - Forbidden: Access is denied.")) {
                        log.error("[Celestrak Crawler]爬取[{}]失败，原因：403 - Forbidden: Access is denied.！", satellite.getCnName());
                    } else {
                        log.error(String.format("[Celestrak Crawler]爬取[%s]失败！", satellite.getCnName()), e2.getMessage());
                    }
                }
            }
        }
        // 筛选有效的TLE数据并保存
        crawledTleList = crawledTleList.stream()
                .filter(tle -> {
                    if (ObjectUtil.isNull(tle)) {
                        return false;
                    }

                    // 验证TLE数据的CatalogNumber是否正确
                    String tleCatalogNumber = getCatIdByTleLine1(tle.getTleLine1());
                    BSatellite satellite = CacheManager.getSatellite(tle.getSatelliteId());
                    String satelliteCatalogNumber = satellite.getCatalogNumber();
                    if (!normalizeCatId(satelliteCatalogNumber).equals(normalizeCatId(tleCatalogNumber))) {
                        log.error("从[{}]爬取TLE数据CatalogNumber错误！卫星CatalogNumber：[{}]，实际爬取到CatalogNumber：[{}]", tle.getSource(), satelliteCatalogNumber, tleCatalogNumber);
                        return false;
                    }

                    // 判断爬取的数据是否有更新
                    BTle searchResult = CacheManager.getOrUpdateTleTimelineCache(tle);
                    if (searchResult != null) {
                        // log.info("[{} Crawler]爬取[{}]数据成功，较历史数据无更新，已抛弃！", tle.getSource(), satellite.getCnName());
                        return false;
                    }
                    log.info("[{} Crawler]爬取[{}]数据成功TLE Time为[{}]！", tle.getSource(), satellite.getCnName(), tle.getTleTime());

                    return tle.getValid();
                })
                .toList();

        // 批量保存有效的TLE数据
        if (CollectionUtil.isNotEmpty(crawledTleList)) {
            SpringUtil.getBean(IBTleService.class).saveBatch(crawledTleList);

            crawledTleList.forEach(tle -> {
                tle.setId(IdUtil.getSnowflakeNextId());
                BSatellite satellite = CacheManager.getSatellite(tle.getSatelliteId());
                try {
                    new TleParse(tle,satellite).parse();
                } catch (Exception e) {
                    log.info("{} TLE解析异常",satellite.getCnName(),e);
                }
            });

            // 算法计算TLE数据
            final List<BTle> finalCrawledTleList = crawledTleList;
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {
                    finalCrawledTleList.forEach(tle -> {
                        BSatellite satellite = CacheManager.getSatellite(tle.getSatelliteId());
                        try {
                            new EvolutionAnalysisParse(tle, satellite, AlgorithmCalcTypeEnum.NORMAL).parse();
                        } catch (Exception e) {
                            log.error("{} TLE算法计算数据异常",satellite.getCnName(),e);
                        }
                       if("CMCC-03".equals(satellite.getEnName())){
                           try {
                               new ZteTlePush(tle).start();
                           } catch (Exception e) {
                               log.info("{} 中移TLE推送异常", satellite.getCnName(), e);
                           }
                       }
                    });
                } catch (Exception e) {
                    log.error("算法计算TLE数据异常！", e);
                }
            });
        }
    }

    /**
     * 从Celestrak爬取单颗卫星的TLE数据
     *
     * @param satellite 卫星对象
     * @return 爬取到的BTle对象，若爬取失败返回null
     */
    public static BTle crawlFromCelestrak(BSatellite satellite) {
        Long satelliteId = satellite.getId();
        String dbCatId = satellite.getCatalogNumber();
        String crawlInfo;
        try {
            // 调用Celestrak API进行爬取
            crawlInfo = SpringUtil.getBean(TleClient.class).crawlFromCelestrak(dbCatId);
        } catch (Exception ex) {
            // 忽略连接超时异常
            if (ex.getMessage().contains("Connect timed out")) {
                return null;
            }
            return null;
        }

        // 检查返回数据是否为空
        if ("No GP data found".equals(crawlInfo)) {
            log.error("[Celestrak Crawler]卫星[{}}]获取不到TLE数据（No GP data found），两行编号[{}}]错误，", satelliteId, dbCatId);
            return null;
        }

        // 构建BTle对象
        String[] split = crawlInfo.split("\r\n");
        String line1 = split[1];
        String line2 = split[2];
        return new BTle()
                .setSatelliteId(satelliteId)
                .setName(satellite.getCnName())
                .setTleLine1(line1)
                .setTleLine2(line2)
                .setInsertTime(LocalDateTime.now())
                .setTleTime(new TLE(line1, line2).getTleTime())
                .setSource("Celestrak");
    }

    /**
     * 从Space-Track爬取多颗卫星的TLE数据
     *
     * @param satellites 卫星列表
     * @return 爬取到的BTle列表
     */
    public static List<BTle> crawlFromSpaceTrack(List<BSatellite> satellites) {
        // 将CatalogNumber与卫星对象进行映射
        Map<String, List<BSatellite>> catIdSatellitesMap = satellites.stream()
                .collect(Collectors.groupingBy(satellite -> normalizeCatId(satellite.getCatalogNumber())));

        // 登录Space-Track以获取Cookie
        TleClient tleClient = SpringUtil.getBean(TleClient.class);
        tleClient.loginSpaceTrack(new SpaceTrackLoginDTO());

        // 批量爬取TLE数据
        Set<String> catIdList = catIdSatellitesMap.keySet();
        return tleClient.crawlFromSpaceTrack(String.join(",", catIdList))
                .stream()
                .flatMap(tleMap -> {
                    // 获取TLE数据行
                    String line1 = tleMap.get("TLE_LINE1");
                    String line2 = tleMap.get("TLE_LINE2");

                    // 解析TLE数据行获取CatalogNumber
                    String tleCatId = getCatIdByTleLine1(line1);

                    // 根据CatalogNumber获取对应的卫星列表
                    List<BSatellite> matchingSatellites = catIdSatellitesMap.get(normalizeCatId(tleCatId));
                    if (matchingSatellites == null || matchingSatellites.isEmpty()) {
                        log.error("[Space-Track Crawler]未找到匹配的卫星数据，TLE catId: [{}]", tleCatId);
                        return Stream.empty();
                    }

                    // 为每颗卫星构建BTle对象
                    return matchingSatellites.stream()
                            .map(satellite -> {
                                Long satelliteId = satellite.getId();
                                TLE tle = new TLE(line1, line2);
                                return new BTle()
                                        .setSatelliteId(satelliteId)
                                        .setName(satellite.getCnName())
                                        .setTleLine1(line1)
                                        .setTleLine2(line2)
                                        .setInsertTime(LocalDateTime.now())
                                        .setTleTime(tle.getTleTime())
                                        .setSource("Space-Track");
                            });
                })
                .toList();
    }

    /**
     * 根据TLE第一行解析获取CatalogNumber
     *
     * @param line1 TLE数据的第一行
     * @return 解析出的CatalogNumber
     * @throws RuntimeException 如果解析失败抛出异常
     */
    public static String getCatIdByTleLine1(String line1) {
        // 在原正则 "\s{1}(\d+)U" 基础上，仅把星号中的数字扩展为"可选 1 位大写字母 + 数字"：
        // 1) 经典纯数字： "1 54021U 22126B   ..." -> 54021
        // 2) Alpha-5：    "1 A1690U 26286B   ..." -> A1690
        Matcher matcher = RegexUtil.getMatcher("\\s([A-Z]?\\d+)U", line1);
        if (matcher.find()) {
            return matcher.group(1);
        }
       throw new InvalidParamException(String.format("[%s]获取两行数catId失败！", line1));
    }

    /**
     * Alpha-5 字母（按规范剔除 I、O），下标 0 对应数值 10
     */
    private static final String ALPHA5_LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ";

    /**
     * 统一星号格式：Alpha-5 转为对应的 6 位数字星号（如 A1690 -> 101690），纯数字保持原样。
     * 用于比较/分组，避免数据库存 "101690" 而 TLE 行中为 "A1690" 时校验不通过。
     *
     * @param catId 星号
     * @return 规范化后的星号
     */
    public static String normalizeCatId(String catId) {
        if (StrUtil.isBlank(catId)) {
            return catId;
        }
        String id = catId.trim().toUpperCase();
        int index = id.length() > 1 && Character.isLetter(id.charAt(0)) ? ALPHA5_LETTERS.indexOf(id.charAt(0)) : -1;
        String digits = id.substring(1);
        if (index >= 0 && StrUtil.isNumeric(digits)) {
            return String.valueOf((index + 10) * 10000 + Integer.parseInt(digits));
        }
        return id;
    }


    /**
     * 每日固定时间（默认23:55 BJT），基于各备选基准星最新TOD轨道平根数，外推计算固定时刻（默认24:00AM BJT，即北京时次日零点）各备选基准星TOD轨道平根数
     */
    @Scheduled(cron = "00 55 23 * * ?")
    public void findBasicSatellite() {
        //########################
        List<Long> basicSatelliteIds = SpringUtil.getBean(IBSatelliteFormationParamService.class).lambdaQuery()
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.FORMATION_SATELLITE_CFG)
                .isNotNull(BSatelliteFormationParam::getRefSatelliteId)
                .list().stream().map(BSatelliteFormationParam::getRefSatelliteId)
                .toList();
        if(CollectionUtil.isEmpty(basicSatelliteIds)){
            log.error("未配置备选基准星");
            return;
        }
        List<BAlnesMeanOrbit> alnesMeanOrbitList = SpringUtil.getBean(IBAlnesMeanOrbitService.class).getLastData(basicSatelliteIds);
        int day = 0;
        LocalDateTime now = LocalDateTime.now();
        String nextTime = "24:00:00", targetTime = String.format("%s %s", LocalDateTimeUtil.formatNormal(now.toLocalDate().plusDays(day)), nextTime);
        //yyyy-MM-dd ==》》  yyyy-MM-dd HH:mm:ss
        LocalDateTime dateTime = LocalDateTimeUtil.parse(targetTime, DatePattern.NORM_DATETIME_FORMATTER);
        AbsoluteDate targetDate = AbsoluteDateUtil.utc8ToAbsoluteDate(dateTime);
        if (CollectionUtil.isNotEmpty(alnesMeanOrbitList)) {
            alnesMeanOrbitList.forEach(alnesOrbitParam -> {
                BSatellite satellite = CacheManager.getSatellite(alnesOrbitParam.getSatelliteId());
                OrbitalElements orbitalElements = SatelliteFormationUtil.todPropagator(alnesOrbitParam,targetDate);
                log.info("{} 外推 至 【{}】", satellite.getCnName(), targetTime);
                orbitalElements.printElements();
                alnesOrbitParam.setOrbitalElements(orbitalElements);
            });

            BAlnesMeanOrbit maxSemiMajorAxisParam = alnesMeanOrbitList.stream()
                    .filter(ObjectUtil::isNotNull)
                    .filter(param -> ObjectUtil.isNotNull(param.getOrbitalElements()))
                    .filter(param -> ObjectUtil.isNotNull(param.getOrbitalElements().getSemiMajorAxis()))
                    .max(Comparator.comparing(param -> param.getOrbitalElements().getSemiMajorAxis()))
                    .orElse(null);

            if (ObjectUtil.isNotNull(maxSemiMajorAxisParam)) {
                BSatellite maxSatellite = CacheManager.getSatellite(maxSemiMajorAxisParam.getSatelliteId());
                String satelliteName = ObjectUtil.isNotNull(maxSatellite) ? maxSatellite.getCnName() : String.valueOf(maxSemiMajorAxisParam.getSatelliteId());
                log.info("半长轴最大的基准星: {}, semiMajorAxis: {}",  satelliteName, maxSemiMajorAxisParam.getOrbitalElements().getSemiMajorAxis());
                BAlnesBasicSatelliteRecord alnesBasicSatelliteRecord = new BAlnesBasicSatelliteRecord();
                alnesBasicSatelliteRecord.setCreateAt(now);
                alnesBasicSatelliteRecord.setBasicSatelliteId(maxSemiMajorAxisParam.getSatelliteId());
                alnesBasicSatelliteRecord.setTargetAt(dateTime);
                alnesBasicSatelliteRecord.setMeanOrbitId(maxSemiMajorAxisParam.getId());
                alnesBasicSatelliteRecord.setAutoCalc(true);
                alnesBasicSatelliteRecord.setRefOrbitParam(JacksonUtil.toJsonString(alnesMeanOrbitList));
                alnesBasicSatelliteRecord.setId(IdUtil.getSnowflakeNextId());
                SpringUtil.getBean(IBAlnesBasicSatelliteRecordService.class).save(alnesBasicSatelliteRecord);
                SpringUtil.getBean(IBSatelliteFormationParamService.class).updateBasicSatelliteId(alnesBasicSatelliteRecord.getId().toString());
            }
        }
    }
}
