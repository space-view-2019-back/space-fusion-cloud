package com.ht.cloud.cache;

import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTleService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.SpringUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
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
@Order(0)
@Component
public class CacheManager implements CommandLineRunner {

    /**
     * 用于缓存每个卫星ID对应的BSatellite对象。
     * key: 卫星ID（satelliteId）
     * value: 对应的BSatellite对象
     */
    public static Map<Long, BSatellite> satelliteIdToBSatelliteCache;

    /**
     * 用于缓存每个卫星ID对应的TLE数据，其中TLE数据按照时间（tleTime）排序。
     * key: 卫星ID（satelliteId）
     * value: 一个TreeMap，其键为tleTime（TLE的时间UTC+8），值为对应的TLE数据（BTle对象）
     */
    public static Map<Long, TreeMap<LocalDateTime, BTle>> satelliteIdToTleTimelineMap;

    @Override
    public void run(String... args) {
        log.info("========空间动力学微服务热点数据开始创建...==========");
        buildSatelliteIdToBSatelliteCache();
        buildSatelliteIdToTleTimelineMap();
        initTempPath();
        log.info("========空间动力学微服务热点数据创建完毕==========");
    }

    /**
     * 建立卫星id与BSatellite对象之间的缓存
     * 3分钟自动更新一次
     */
    @Scheduled(cron = "0 0/3 * * * ?")
    private static void buildSatelliteIdToBSatelliteCache() {
        satelliteIdToBSatelliteCache = SpringUtil.getBean(IBSatelliteService.class)
                .list()
                .stream()
                .collect(Collectors.toMap(BSatellite::getId, e -> e));
        log.info("========satelliteIdToBSatelliteCache定时更新完毕...==========");
    }

    /**
     * 根据卫星ID从缓存中获取BSatellite对象。
     *
     * @param satelliteId 卫星的ID
     * @return 如果存在，返回对应的BSatellite对象；如果不存在，返回null
     */
    public static BSatellite getSatellite(Long satelliteId) {
        return satelliteIdToBSatelliteCache.get(satelliteId);
    }

    /**
     * 建立satelliteID+paramCode-bParam映射缓存
     */
    private static void buildSatelliteIdToTleTimelineMap() {
        satelliteIdToTleTimelineMap = SpringUtil.getBean(IBTleService.class)
                .list()
                .stream()
                .collect(Collectors.groupingBy(
                        BTle::getSatelliteId,
                        HashMap::new,
                        Collectors.toMap(
                                BTle::getTleTime, // 键为时间
                                tle -> tle, // 值为 TLE 对象
                                (existing, replacement) -> existing, // 解决可能的重复时间键冲突，保留先出现的 TLE
                                TreeMap::new // 指定 TreeMap 的类型参数为 <LocalDateTime, BTle>
                        )
                ));
        log.info("========satelliteIdToTleTimelineMap创建完毕...==========");
    }

    /**
     * 根据卫星ID和规划的起始时间和结束时间获取最接近该时间范围中心的TLE对象。
     *
     * @param satelliteId 卫星ID
     * @param startTime   规划任务的起始时间
     * @param endTime     规划任务的结束时间
     * @return 最接近规划时间范围中心的TLE对象，如果没有找到则返回null
     */
    public static BTle getClosestTle(Long satelliteId, LocalDateTime startTime, LocalDateTime endTime) {
        return getClosestTle(satelliteId, DateUtil.getMiddleTime(startTime, endTime));
    }

    /**
     * 根据卫星ID和指定时间点获取最接近该时间点的TLE对象。
     *
     * @param satelliteId 卫星ID
     * @param targetTime  指定的时间点
     * @return 最接近指定时间点的TLE对象，如果没有找到则返回null
     */
    public static BTle getClosestTle(Long satelliteId, LocalDateTime targetTime) {
        // 获取指定卫星ID的TLE映射
        TreeMap<LocalDateTime, BTle> tleMap = satelliteIdToTleTimelineMap.get(satelliteId);

        if (tleMap == null) {
            log.info("没有找到指定卫星ID[{}]的TLE数据", satelliteId);
            return null;
        }

        // 获取不晚于targetTime的最大键（时间点）
        LocalDateTime floorKey = tleMap.floorKey(targetTime);
        // 获取不早于targetTime的最小键（时间点）
        LocalDateTime ceilingKey = tleMap.ceilingKey(targetTime);

        // 如果两个键都不存在，表示没有找到接近的TLE
        if (floorKey == null && ceilingKey == null) {
            log.info("没有找到接近指定时间点[{}]的TLE", targetTime);
            return null;
        }

        // 如果其中一个键为null，直接返回另一个时间点的TLE
        if (floorKey == null) {
            return tleMap.get(ceilingKey);
        }
        if (ceilingKey == null) {
            return tleMap.get(floorKey);
        }

        // 比较两个时间点与目标时间的接近程度，返回最接近的TLE
        long diffFloor = Duration.between(floorKey, targetTime).abs().toSeconds();
        long diffCeiling = Duration.between(ceilingKey, targetTime).abs().toSeconds();

        return diffFloor <= diffCeiling ? tleMap.get(floorKey) : tleMap.get(ceilingKey);
    }

    /**
     * 更新或检索卫星的TLE数据。
     * 如果存在具有相同卫星ID和TLE时间戳的数据，则返回该数据；
     * 否则，将新的TLE数据添加到缓存中并返回null。
     *
     * @param bTle 要更新或检索的BTle对象
     * @return 如果找到相同的TLE对象，则返回该对象；如果未找到，更新缓存并返回null。
     */
    public static BTle getOrUpdateTleTimelineCache(BTle bTle) {
        // 检查缓存中是否已有该卫星ID的记录
        TreeMap<LocalDateTime, BTle> tleMap = satelliteIdToTleTimelineMap.get(bTle.getSatelliteId());
        if (tleMap == null) {
            // 如果没有，创建新的TreeMap并添加到缓存中
            tleMap = new TreeMap<>();
            satelliteIdToTleTimelineMap.put(bTle.getSatelliteId(), tleMap);
        } else {
            // 如果已有记录，检查是否存在具有相同时间戳的TLE数据
            BTle existingBtle = tleMap.get(bTle.getTleTime());
            if (existingBtle != null) {
                // 如果存在，返回这个已有的TLE数据
                return existingBtle;
            }
        }

        // 如果没有找到相同时间戳的数据，将新的BTle对象添加到TreeMap中
        tleMap.put(bTle.getTleTime(), bTle);

        // 由于未找到相同的TLE数据，返回null
        return null;
    }

    @Getter
    private static String tempFilePath;

    /**
     * 初始化系统临时文件路径
     */
    private void initTempPath() {
        try {
            File tempFile = File.createTempFile("test", ".dat");
            tempFilePath = tempFile.getParent() + File.separator+ "tmp_file"+ File.separator;
            FileUtil.mkdir(tempFilePath);
            tempFile.deleteOnExit();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    @Scheduled(cron = "0 0/5 * * * ?")
    private void pushSateFormation() {
//        log.info("========pushSateFormation 定时推送...==========");
//        SateFormationVo sateFormationVo = SpringUtil.getBean(IBTleService.class).sateFormation(new QuerySateFormationDto(LocalDateTime.now()));
//        SpringUtil.getBean(IBProviderServiceNotifyService.class).pushSatelliteFormation(sateFormationVo);

    }
}
