package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.dto.telemetry.ParamJoinParamDTO;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.param.ParamJoinParamVo;
import com.ht.cloud.service.IBParamDataService;
import com.ht.cloud.service.ITDBPackageDataService;
import com.ht.cloud.utils.ByteUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-28
 */
@Slf4j
@Service
public class TDBParamDataServiceImpl implements IBParamDataService {
    @Autowired
    private ITDBPackageDataService tdBPackageDataService;

    @Override
    public List<BParamData> queryFromPackage(Long[] paramIds,
                                             TimeTypeEnum timeType, TelemetryTypeEnum[] dataTypes, Boolean showErrorSatelliteTimeData,
                                             LocalDateTime startTime, LocalDateTime endTime) {
        TimeInterval timer = DateUtil.timer();

        /* 参数校验 */
        List<BParam> params = validateParam(Arrays.asList(paramIds));

        /* 参数分包归类 */
        Map<Long, List<BParam>> pkgIdBParamsMap = params.stream()
                .collect(Collectors.groupingBy(BParam::getPkgId));

        /* 查询遥测包数据并归类 */
        Long[] pkgIds = pkgIdBParamsMap.keySet().toArray(new Long[0]);
        Set<BPackageData> packageDataList = this.tdBPackageDataService
                .query(pkgIds, timeType, dataTypes, showErrorSatelliteTimeData, startTime, endTime);

        List<BParamData> paramDataList = produceByPackageDataList(pkgIdBParamsMap, packageDataList);
        log.info("遥测参数查询耗时:{}", timer.intervalMs());
        return paramDataList;
    }


    private List<BParam> validateParam(List<Long> paramIds) {
        return paramIds.stream().map(paramId -> {
            BParam param = CacheManager.getBParam(paramId);
            if (param == null) {
                log.error("错误的参数ID {}", paramId);
                throw new InvalidParamException("错误的参数ID " + paramId);
            }
            return param;
        }).collect(Collectors.toList());
    }

    @Override
    public List<ParamJoinParamVo> joinParam(ParamJoinParamDTO query) {
        /*  查询初始化 */
        query.initJoinTime();
        query.getSubParamList().add(query.getMainParamId());

        List<BParamData> paramDataList = queryFromPackage(query.getSubParamList().toArray(new Long[0]),
                query.getTimeType(), new TelemetryTypeEnum[]{query.getTelemetryType()},
                Boolean.FALSE, query.getStartTime(), query.getEndTime());

        // 查询结果为空，直接返回
        if (CollectionUtil.isEmpty(paramDataList)) {
            return new ArrayList<>();
        }

        // 按参数ID分组
        Map<Long, List<BParamData>> paramDataGroupList = paramDataList.stream().collect(Collectors.groupingBy(BParamData::getParamId));
        List<BParamData> mainDataList = paramDataGroupList.get(query.getMainParamId());
        paramDataGroupList.remove(query.getMainParamId());

        // 主参数为空，直接返回
        if (CollectionUtil.isEmpty(mainDataList)) {
            return new ArrayList<>();
        }
        // 实体转换
        List<ParamJoinParamVo> paramJoinParamVoList = mainDataList.stream().map(item -> ParamJoinParamVo.makeVo(query.getSatelliteId(), item)).collect(Collectors.toList());

        Map<Timestamp, ParamJoinParamVo> timeVoMap = paramJoinParamVoList.stream().collect(Collectors.toMap(ParamJoinParamVo::getSatelliteTime, Function.identity()));

        List<Timestamp> timeKeyList = timeVoMap.keySet().stream().sorted().collect(Collectors.toList());

        // 先进行时间相同的对齐,然后去除掉已经匹配上的
        paramDataGroupList.forEach((paramId, dataList) -> {
            Map<Timestamp, BParamData> timeDataMap = dataList.stream().collect(Collectors.toMap(BParamData::getSatelliteTime, Function.identity()));
            timeVoMap.forEach((time, vo) -> {
                BParamData paramData = timeDataMap.get(time);
                if (ObjectUtil.isNull(paramData)) {
                    vo.appendData(paramData);
                }
            });

            dataList.removeIf(item -> timeVoMap.containsKey(item.getSatelliteTime()));

            // 在时间范围内，进行数据补齐
            timeKeyList.forEach(timeKey -> {
                long curTime = timeKey.getTime();
                dataList.forEach(paramData -> {
                    long diffTime = DateUtil.durationSeconds(curTime, paramData.getSatelliteTime());
                    if (Math.abs(diffTime) <= query.getJoinTime()) {
                        timeVoMap.get(timeKey).appendFixData(diffTime, paramData);
                    }
                });
            });
        });

        return paramJoinParamVoList;
    }

    /**
     * 根据遥测包数据解析出遥测参数
     */
    public List<BParamData> produceByPackageDataList(Map<Long, List<BParam>> pkgIdBParamsMap,
                                                     Set<BPackageData> packageDataList) {
        /* 遥测包数据解析 */
        TimeInterval timer = DateUtil.timer(true);
        timer.start("遥测包解析耗时");
        // 初始化相关对象
        List<BParamData> result = Collections.synchronizedList(new ArrayList<>());
        int packageDataNum = packageDataList.size();
        AtomicLong paramDataCounter = new AtomicLong();
        // 遥测包数据解析
        packageDataList.forEach(packageData -> {
            // 获取本次解析遥测参数
            pkgIdBParamsMap
                    .get(packageData.getPackageId())
                    .forEach(param -> {
                        try {
                            BParamData paramData = CacheManager
                                    .getParamIdProtocolParamCache(param.getId())
                                    .unpack(null,
                                            packageData.getDelayFlagEnum(),
                                            packageData.getData(),
                                            packageData.getSatelliteTime(), packageData.getInsertTime());
                            if (paramData != null) {
                                result.add(paramData);
                                paramDataCounter.incrementAndGet();
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    });
        });
        log.info(String.format("遥测包解析耗时:%s ms", DateUtil.nano2ms(timer.interval("遥测包解析耗时"))));

        Double costMs = DateUtil.nano2ms(timer.interval());
        long paramDataCount = paramDataCounter.get();
        double speedPerSec = paramDataCount / costMs * 1000;
        double hoursPerSec = speedPerSec / 3600;
        log.info("解析遥测包数据{}个，解析遥测参数{}个，耗时{}ms，解析速度{}参/秒，平均可每秒解析单参{}小时数据",
                packageDataNum, paramDataCount, costMs, speedPerSec, hoursPerSec);
        return result;
    }
}
