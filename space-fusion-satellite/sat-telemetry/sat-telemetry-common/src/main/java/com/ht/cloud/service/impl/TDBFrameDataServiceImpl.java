package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.dao.mapper.TDBFrameDataMapper;
import com.ht.cloud.factory.TelemetryFrameFactory;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.dto.telemetry.QueryFrameTdPageDTO;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.frame.ShowFramePackageVo;
import com.ht.cloud.model.vo.frame.ShowFrameVo;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.ITDBFrameDataService;
import com.ht.cloud.utils.*;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.SqlExecutor;
import com.sf.core.utils.ThreadUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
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
@DS("tdMaster")
public class TDBFrameDataServiceImpl implements ITDBFrameDataService {
    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private TDBFrameDataMapper tdFrameDataMapper;

    private final static List<TelemetryTypeEnum> typeEnumList = new ArrayList<>() {{
        add(TelemetryTypeEnum.REALTIME);
        add(TelemetryTypeEnum.DELAYED);
        add(TelemetryTypeEnum.CAN_REALTIME);
        add(TelemetryTypeEnum.CAN_DELAYED);
        add(TelemetryTypeEnum.MIXED);
        add(TelemetryTypeEnum.CAN_MIXED);

        add(TelemetryTypeEnum.AOS_MIXED);
    }};

    @Override
    public List<BFrameData> query(Long satelliteId, Long taskId,
                                  TimeTypeEnum timeType, Boolean includeCanData,
                                  LocalDateTime startTime, LocalDateTime endTime) {
        LocalDateTime startSatelliteTime;
        LocalDateTime endSatelliteTime;
        LocalDateTime startInsertTime;
        LocalDateTime endInsertTime;
        TelemetryTypeEnum[] typeEnums = includeCanData ? new TelemetryTypeEnum[]{TelemetryTypeEnum.CAN_MIXED, TelemetryTypeEnum.MIXED} : new TelemetryTypeEnum[]{TelemetryTypeEnum.MIXED};
        if (timeType == TimeTypeEnum.SATELLITE_TIME) {
            startSatelliteTime = startTime;
            endSatelliteTime = endTime;
            return tdFrameDataMapper.query(
                    satelliteId, taskId, typeEnums,
                    DateUtil.getUnixTime(startSatelliteTime), DateUtil.getUnixTime(endSatelliteTime),
                    null, null);
        } else if (timeType == TimeTypeEnum.INSERT_TIME) {
            startInsertTime = startTime;
            endInsertTime = endTime;
            /* 先根据星时查询（插入时间外扩3天），再根据插入时间查 */
            startSatelliteTime = startTime.minusDays(3);
            endSatelliteTime = endTime.plusDays(3);
            return tdFrameDataMapper.query(
                    satelliteId, taskId, typeEnums,
                    DateUtil.getUnixTime(startSatelliteTime), DateUtil.getUnixTime(endSatelliteTime),
                    DateUtil.getUnixTime(startInsertTime), DateUtil.getUnixTime(endInsertTime));
        }
        return null;
    }

    @Override
    public List<BFrameData> queryByCost(Long satelliteId, Set<Long> taskIds, LocalDateTime startTime, LocalDateTime endTime) {
        return tdFrameDataMapper.queryByCost(satelliteId, taskIds, TelemetryTypeEnum.MIXED, DateUtil.getUnixTime(startTime), DateUtil.getUnixTime(endTime));
    }

    @Override
    public BFrameData queryLatestSatelliteTime(Long satelliteId, TelemetryTypeEnum[] typeEnums, LocalDateTime t0) {
        return tdFrameDataMapper.queryLatest(satelliteId, typeEnums, DateUtil.getUnixTime(t0));
    }

    /**
     * 执行批量保存操作，将指定的SQL语句执行入库操作。
     *
     * @param sql 要执行的SQL语句，用于批量保存数据
     * @throws Exception 如果执行过程中发生异常，则抛出Exception异常
     */
    @Override
    public void saveBatch(String sql) throws Exception {
        try {
            SqlExecutor.executeSqlOrThrow(sql);
        } catch (UncategorizedSQLException e) {
            log.error("遥测帧数据批量入库异常！");
            String cause = e.getCause().getMessage();
            /* 如果表不存在则自动建表 */
            if (cause.contains("Table does not exist")) {
                log.error("存在遥测帧表未分区！");
                this.partition();
                this.saveBatch(sql);
            }
            throw e;
        } catch (Exception e) {
            throw e;
        }
    }

    /**
     * 为指定的卫星ID集合创建分区表。
     *
     * @param satelliteIdList 要创建分区表的卫星ID集合
     */
    @Override
    public void partition(List<Long> satelliteIdList) {
        log.info("TD数据库：b_frame_data表开始分区...");
        /* 数据去重 */
        satelliteIdList = satelliteIdList.stream().distinct().collect(Collectors.toList());

        /* 遥测帧表分区 */
        int satelliteNum = satelliteIdList.size();
        CountDownLatch countDownLatch = new CountDownLatch(satelliteNum);
        for (int i = 0; i < satelliteNum; i++) {
            int finalI = i;
            List<Long> finalSatelliteIdList = satelliteIdList;
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                Long satelliteId = finalSatelliteIdList.get(finalI);
                typeEnumList.forEach(typeEnum -> {
                    try {
                        tdFrameDataMapper.createChildTable(satelliteId, typeEnum);
                        log.info("TD数据库：已创建表名为b_frame_data_{}_{}的分区", satelliteId, typeEnum.getType());
                    } catch (Exception e) {
                        log.error("TD数据库：已创建表名为b_frame_data_{}_{}的分区失败！", satelliteId, typeEnum.getType());
                        e.printStackTrace();
                    }
                });
                countDownLatch.countDown();
            });
        }

        ThreadUtil.safeAwait(countDownLatch);
    }

    /**
     * 为所有卫星ID集合创建分区表。
     */
    @Override
    public void partition() {
        List<Long> satelliteIds = satelliteService.list()
                .stream().map(BSatellite::getId)
                .collect(Collectors.toList());
        this.partition(satelliteIds);
    }

    /**
     * 创建TDengine数据库的超级表。
     */
    @Override
    public void createSTable() {
        this.tdFrameDataMapper.createSTable();
    }

    @Override
    public void dropTables(Long satelliteId) {
        for (TelemetryTypeEnum telemetryType : typeEnumList) {
            tdFrameDataMapper.dropTables(satelliteId, telemetryType.getType());
            log.info("删除卫星{} 类型{}", satelliteId, telemetryType.getDesc());
        }
    }

    @Override
    public Page<ShowFrameVo> listPage(QueryFrameTdPageDTO query) {
        query.initQuery();
        Page<BFrameData> frameDataPage = tdFrameDataMapper.listPage(query);
        List<ShowFrameVo> frameVoList = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(frameDataPage.getRecords())) {
            frameDataPage.getRecords().forEach(frameData -> {
                try {
                    FrameUnpackResult unpackResult = TelemetryFrameFactory.makeTelemetryFrame(new TelemetryFrameDataMessage(query.isDecryptData(), frameData.getSatelliteId(), frameData.getData())).unpack();
                    ShowFrameVo showFrameVo = ShowFrameVo.makeVo(unpackResult.getFrameData());
                    showFrameVo.setPackageVoList(
                            unpackResult.getPackageDataList().stream().map(pkgInfo -> ShowFramePackageVo.makeVo(pkgInfo)).collect(Collectors.toList())
                    );
                    frameVoList.add(showFrameVo);
                } catch (Exception e) {
                   throw new InvalidParamException(e.getMessage());
                }
            });
        }
        return CommonUtil.copyPage(frameDataPage, frameVoList);
    }


    @Override
    public void createTypeIndex() {
        this.tdFrameDataMapper.createTypeIndex();
    }

}
