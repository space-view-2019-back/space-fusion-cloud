package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.propagation.events.NodeDetector;
import org.orekit.utils.IERSConventions;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description: 升交点工具类
 * @author: JiachengLai
 * @create: 2022-09-09
 **/

@Slf4j
public class AscendingNodeUtil {
    /**
     * 获取某个时间范围内的所有过升交点时间
     *
     * @param satelliteId 卫星id
     * @param startTime   开始时间（UTC+8）
     * @param endTime     结束时间（UTC+8）
     * @return 过升交点时间（UTC+8）
     */
    public static List<LocalDateTime> propagateAscendingNodeTimes(Long satelliteId, LocalDateTime startTime, LocalDateTime endTime) {
        /* 寻找最近的TLE */
        BTle tle = CacheManager.getClosestTle(satelliteId, startTime, endTime);
        return propagateAscendingNodeTimes(tle, startTime, endTime);
    }

    /**
     * 获取某个时间范围内的所有过升交点时间
     *
     * @param bTle      两行数对象
     * @param startTime 开始时间（UTC+8）
     * @param endTime   结束时间（UTC+8）
     * @return 过升交点时间（UTC+8）
     */
    public static List<LocalDateTime> propagateAscendingNodeTimes(BTle bTle, LocalDateTime startTime, LocalDateTime endTime) {
        if (ObjectUtil.isNull(bTle)) {
           throw new InvalidParamException("找不到卫星[{}]对应的tle数据！");
        }

        /* 转UTC时间 */
        startTime = DateUtil.beijingTimeToUtcTime(startTime);
        endTime = DateUtil.beijingTimeToUtcTime(endTime);

        /* 推导过升交点时间 */
        final Frame earthFrame = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        TLEPropagator tlePropagator = TLEPropagator.selectExtrapolator(new TLE(bTle));
        tlePropagator.addEventDetector(new NodeDetector(earthFrame));
        List<LocalDateTime> pastAscendingNodeTimes = new ArrayList<>();
        while (startTime.isBefore(endTime)) {
            SpacecraftState propagate = tlePropagator.propagate(AbsoluteDateUtil.utcToAbsoluteDate(startTime), AbsoluteDateUtil.utcToAbsoluteDate(endTime));
            LocalDateTime pastAscendingNodeUtcTime = AbsoluteDateUtil.toUTCLocaldateTime(propagate.getDate());
            if (pastAscendingNodeUtcTime.isEqual(endTime)) {
                // 推导完毕
                break;
            }
            LocalDateTime pastAscendingNodeTime = DateUtil.utcTimeToBeijingTime(pastAscendingNodeUtcTime);
            // 将起始时间设置为升交点时间加10分钟，防止推导到重复的升交点时间
            startTime = DateUtil.beijingTimeToUtcTime(pastAscendingNodeTime).plusMinutes(10);
            // log.info(DateUtil.formatByDefault(pastAscendingNodeTime));
            pastAscendingNodeTimes.add(pastAscendingNodeTime);
        }
        return pastAscendingNodeTimes;
    }
}
