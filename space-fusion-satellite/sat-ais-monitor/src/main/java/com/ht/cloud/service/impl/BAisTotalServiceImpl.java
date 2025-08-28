package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BAisTotalMapper;
import com.ht.cloud.model.dto.QueryDayTotalDto;
import com.ht.cloud.model.dto.QueryTotalDto;
import com.ht.cloud.model.entity.BAisHistory;
import com.ht.cloud.model.entity.BAisTotal;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.vo.total.ShipReceiveDetailVo;
import com.ht.cloud.service.IBAisHistoryService;
import com.ht.cloud.service.IBAisTotalService;
import com.ht.cloud.model.vo.total.ShipReceiveTotalVo;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.AisExtractUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@Service
public class BAisTotalServiceImpl extends ServiceImpl<BAisTotalMapper, BAisTotal> implements IBAisTotalService {


    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBAisHistoryService aisHistoryService;


    @Override
    public ShipReceiveTotalVo calcTotal(QueryTotalDto totalDto) {
        List<String> labelList = new ArrayList<>();
        List<LocalDate> dateList = getDataList(totalDto.getStartTime(), totalDto.getEndTime());
        Map<LocalDate, String> datMap = new HashMap<>();
        dateList.forEach(date -> {
            String dateFmt = LocalDateTimeUtil.formatNormal(date);
            labelList.add(dateFmt);
            datMap.put(date, dateFmt);
        });
        ShipReceiveTotalVo shipReceiveTotalVo = new ShipReceiveTotalVo(labelList);
        List<BSatellite> satelliteList = satelliteService.lambdaQuery().in(CollectionUtil.isNotEmpty(totalDto.getSatelliteIds()), BSatellite::getId, totalDto.getSatelliteIds()).isNotNull(BSatellite::getAisConfig).select(BSatellite::getId, BSatellite::getCnName).orderByAsc(BSatellite::getCnName).list();
        if (CollectionUtil.isEmpty(satelliteList)) {
            return shipReceiveTotalVo;
        }
        Map<Long, String> satelliteNameMap = satelliteList.stream().collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));
        List<BAisTotal> aisTotalList = lambdaQuery().in(CollectionUtil.isNotEmpty(totalDto.getSatelliteIds()), BAisTotal::getSatelliteId, totalDto.getSatelliteIds()).eq(BAisTotal::getTotalType, 1).list();
        Map<Long, List<BAisTotal>> sateTotalGroupMap = aisTotalList.stream().collect(Collectors.groupingBy(BAisTotal::getSatelliteId));
        satelliteList.forEach(satellite -> {
            Long satId = satellite.getId();
            List<BAisTotal> satTotalList = sateTotalGroupMap.get(satId);
            if (CollectionUtil.isNotEmpty(satTotalList)) {
                ShipReceiveDetailVo receiveDetailVo = new ShipReceiveDetailVo(satelliteNameMap.get(satId), satId);
                Map<LocalDate, List<BAisTotal>> dateTotalGroupMap = satTotalList.stream().collect(Collectors.groupingBy(BAisTotal::groupDate));
                dateList.forEach(date -> {
                    List<BAisTotal> aisDayTotalList = dateTotalGroupMap.get(date);
                    if (CollectionUtil.isNotEmpty(aisDayTotalList)) {
                        receiveDetailVo.addReceiveInfo(datMap.get(date),
                                aisDayTotalList.stream().mapToInt(BAisTotal::getAisTotal).sum());
                    } else {
                        receiveDetailVo.addReceiveInfo(datMap.get(date), 0);
                    }

                });
                shipReceiveTotalVo.getDetailList().add(receiveDetailVo);
            }
        });
        return shipReceiveTotalVo;
    }


    @Override
    public ShipReceiveTotalVo calcFileTotal(QueryDayTotalDto dayTotalDto) {

        List<BAisHistory> historyList = aisHistoryService.lambdaQuery().select(BAisHistory::getId, BAisHistory::getFileName, BAisHistory::getSatelliteId)
                .between(BAisHistory::getCreateTime, LocalDateTimeUtil.beginOfDay(dayTotalDto.getDate()), LocalDateTimeUtil.endOfDay(dayTotalDto.getDate()))
                .eq(BAisHistory::getSatelliteId, dayTotalDto.getSatelliteId())
                .orderByAsc(BAisHistory::getCreateTime).list();

        List<Long> historyIdList = historyList.stream().map(BAisHistory::getId).sorted().collect(Collectors.toList());
        List<BAisTotal> aisTotalList = lambdaQuery().in(BAisTotal::getHistoryId, historyIdList).eq(BAisTotal::getTotalType, 2).orderByAsc(BAisTotal::getCreateTime).list();
        Map<Long, String> historyNameMap = historyList.stream().collect(Collectors.toMap(BAisHistory::getId, BAisHistory::showName));

        List<String> labelList = new ArrayList<>();
        historyIdList.forEach(historyId -> {
            labelList.add(historyNameMap.get(historyId));
        });
        BAisTotal emptyTotal = BAisTotal.empty();
        ShipReceiveTotalVo shipReceiveTotalVo = new ShipReceiveTotalVo(labelList);
        Map<Integer, List<BAisTotal>> historyGroupMap = aisTotalList.stream().collect(Collectors.groupingBy(BAisTotal::getMsgType));
        historyGroupMap.keySet().stream().sorted().forEach(msgType -> {
            ShipReceiveDetailVo receiveDetailVo = new ShipReceiveDetailVo(String.format("消息:%s", msgType), msgType.longValue());
            List<BAisTotal> aisMsgTotalList = historyGroupMap.get(msgType);
            if (CollectionUtil.isNotEmpty(aisMsgTotalList)) {
                Map<Long, BAisTotal> dateTotalMap = historyGroupMap.get(msgType).stream().collect(Collectors.toMap(BAisTotal::getHistoryId, Function.identity()));
                historyIdList.forEach((historyId) -> {
                    BAisTotal aisTotal = dateTotalMap.getOrDefault(historyId, emptyTotal);
                    receiveDetailVo.addReceiveInfo(historyNameMap.get(historyId), aisTotal);
                });
            } else {
                historyIdList.forEach((historyId) -> {
                    receiveDetailVo.addReceiveInfo(historyNameMap.get(historyId), 0);
                });
            }
            shipReceiveTotalVo.getDetailList().add(receiveDetailVo);
        });
        historyGroupMap.forEach((historyId, satTotalList) -> {

        });
        return shipReceiveTotalVo;
    }

    @Override
    public ShipReceiveTotalVo calcMsgTotal(QueryDayTotalDto dayTotalDto) {

        List<BAisHistory> historyList = aisHistoryService.lambdaQuery().select(BAisHistory::getId, BAisHistory::getFileName, BAisHistory::getSatelliteId)
                .between(BAisHistory::getCreateTime, LocalDateTimeUtil.beginOfDay(dayTotalDto.getDate()), LocalDateTimeUtil.endOfDay(dayTotalDto.getDate()))
                .eq(BAisHistory::getSatelliteId, dayTotalDto.getSatelliteId())
                .orderByAsc(BAisHistory::getCreateTime).list();

        List<Long> historyIdList = historyList.stream().map(BAisHistory::getId).sorted().collect(Collectors.toList());
        List<BAisTotal> aisTotalList = lambdaQuery().in(BAisTotal::getHistoryId, historyIdList).eq(BAisTotal::getTotalType, 2).orderByAsc(BAisTotal::getCreateTime).list();
        Map<Long, String> historyNameMap = historyList.stream().collect(Collectors.toMap(BAisHistory::getId, BAisHistory::showName));

        List<String> labelList = new ArrayList<>();
        Map<Integer, String> labelMap = new HashMap<>();
        AisExtractUtil.getQxAisTypeList().forEach(msgType -> {
            String labelFmt = String.format("消息:%s", msgType);
            labelList.add(labelFmt);
            labelMap.put(msgType, labelFmt);
        });
        BAisTotal emptyTotal = BAisTotal.empty();
        ShipReceiveTotalVo shipReceiveTotalVo = new ShipReceiveTotalVo(labelList);
        Map<Long, List<BAisTotal>> historyGroupMap = aisTotalList.stream().collect(Collectors.groupingBy(BAisTotal::getHistoryId));
        historyGroupMap.keySet().stream().sorted().forEach(historyId -> {
            ShipReceiveDetailVo receiveDetailVo = new ShipReceiveDetailVo(historyNameMap.get(historyId), historyId);
            Map<Integer, BAisTotal> dateTotalMap = historyGroupMap.get(historyId).stream().collect(Collectors.toMap(BAisTotal::getMsgType, Function.identity()));
            AisExtractUtil.getQxAisTypeList().forEach(msgType -> {
                BAisTotal aisTotal = dateTotalMap.getOrDefault(msgType, emptyTotal);
                receiveDetailVo.addReceiveInfo(labelMap.get(msgType), aisTotal);
            });
            shipReceiveTotalVo.getDetailList().add(receiveDetailVo);
        });
        return shipReceiveTotalVo;
    }

    private List<LocalDate> getDataList(LocalDate startTime, LocalDate endTime) {
        List<LocalDate> dateList = new ArrayList<>();
        dateList.add(startTime);

        while (startTime.isBefore(endTime)) {
            startTime = startTime.plusDays(1);
            dateList.add(startTime);
        }
        return dateList;
    }

}
