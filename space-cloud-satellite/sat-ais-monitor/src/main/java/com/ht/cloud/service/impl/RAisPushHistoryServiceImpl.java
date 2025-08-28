package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.dao.mapper.RAisPushHistoryMapper;
import com.ht.cloud.model.bo.ais.AisExtractResult;
import com.ht.cloud.model.dto.data.AisHistoryPushDto;
import com.ht.cloud.model.dto.push.AisPushTotalDetailDto;
import com.ht.cloud.model.dto.push.AisPushTotalDto;
import com.ht.cloud.model.entity.BAisHistory;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.RAisPushHistory;
import com.ht.cloud.model.enums.AisPushChannelEnum;
import com.ht.cloud.model.enums.AisPushStatusEnum;
import com.ht.cloud.model.vo.TimeRangeVO;
import com.ht.cloud.model.vo.AisPushTotalDetailVo;
import com.ht.cloud.model.vo.AisPushTotalVo;
import com.ht.cloud.model.vo.total.ShipReceiveDetailVo;
import com.ht.cloud.model.vo.total.ShipReceiveTotalVo;
import com.ht.cloud.service.IBAisHistoryService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IRAisPushHistoryService;
import com.ht.cloud.thread.AisCxwPushThread;
import com.ht.cloud.utils.*;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-08-01
 */
@Service
public class RAisPushHistoryServiceImpl extends ServiceImpl<RAisPushHistoryMapper, RAisPushHistory> implements IRAisPushHistoryService {

    @Autowired
    public IBAisHistoryService aisHistoryService;


    @Autowired
    public IBSatelliteService satelliteService;

    @Autowired
    public RAisPushHistoryMapper aisPushHistoryMapper;

    @Override
    public ShipReceiveTotalVo cxwTotal(AisPushTotalDto totalDto) {
        LocalDateTime startTime = LocalDateTimeUtil.beginOfDay(totalDto.getStartDate()), endTime = LocalDateTimeUtil.endOfDay(totalDto.getEndDate());
        totalDto.setStartTime(startTime);
        totalDto.setEndTime(endTime);

        List<TimeRangeVO> timeRangeVOList = splitQueryTime(totalDto);
        List<AisPushTotalVo> totalVoList = aisPushHistoryMapper.cxwTotal(totalDto);

        List<String> labelList = new ArrayList<>();
        timeRangeVOList.forEach(timeRangeVO -> {
            String labelFmt = LocalDateTimeUtil.format(timeRangeVO.getStartTime(), totalDto.getTotalType().getPattern());
            timeRangeVO.setTimeFmt(labelFmt);
            labelList.add(labelFmt);
        });
        ShipReceiveTotalVo shipReceiveTotalVo = new ShipReceiveTotalVo(labelList);

        List<Long> historyIds = totalVoList.stream().map(AisPushTotalVo::getHistoryId).collect(Collectors.toList());
        if (CollectionUtil.isEmpty(historyIds)) {
            return shipReceiveTotalVo;
        }

        Map<Long, Long> historySatMap = aisHistoryService.lambdaQuery().select(BAisHistory::getId, BAisHistory::getSatelliteId).in(BAisHistory::getId, historyIds).list()
                .stream().collect(Collectors.toMap(BAisHistory::getId, BAisHistory::getSatelliteId));

        totalVoList.forEach(item -> {
            item.setSatelliteId(historySatMap.get(item.getHistoryId()));
        });

        List<Long> showSatelliteIds = totalVoList.stream().map(AisPushTotalVo::getSatelliteId).sorted().collect(Collectors.toList());

        Map<Long, String> satelliteNameMap = satelliteService.lambdaQuery().select(BSatellite::getId, BSatellite::getCnName).
                in(BSatellite::getId, showSatelliteIds).list().stream().collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));


        Map<Long, List<AisPushTotalVo>> sateTimeVoList = totalVoList.stream().collect(Collectors.groupingBy(AisPushTotalVo::getSatelliteId));

        satelliteNameMap.keySet().stream().sorted().forEach(sateId -> {
            ShipReceiveDetailVo shipReceiveDetailVo = new ShipReceiveDetailVo(satelliteNameMap.get(sateId), sateId);
            List<AisPushTotalVo> calcTalVoList = sateTimeVoList.get(sateId);
            timeRangeVOList.forEach(timeRangeVO -> {
                List<AisPushTotalVo> caLcTotalVo = getTimeList(calcTalVoList, timeRangeVO);
                if (CollectionUtil.isNotEmpty(caLcTotalVo)) {
                    shipReceiveDetailVo.addReceiveInfo(timeRangeVO.getTimeFmt(), caLcTotalVo.stream().mapToInt(AisPushTotalVo::getPushTotal).sum());
                } else {
                    shipReceiveDetailVo.addReceiveInfo(timeRangeVO.getTimeFmt(), 0);
                }
            });
            shipReceiveTotalVo.getDetailList().add(shipReceiveDetailVo);
        });

        return shipReceiveTotalVo;
    }

    private List<AisPushTotalVo> getTimeList(List<AisPushTotalVo> totalVoList, TimeRangeVO timeRangeVO) {
        return totalVoList.stream().filter(item -> timeRangeVO.getStartTime().isBefore(item.getCalcTime()) && timeRangeVO.getEndTime().isAfter(item.getCalcTime())).collect(Collectors.toList());
    }

    @Override
    public ShipReceiveTotalVo cxwTotalDetail(AisPushTotalDetailDto totalDto) {
        List<AisPushTotalDetailVo> totalDetailVos = aisPushHistoryMapper.cxwTotalDetail(totalDto);

        List<String> labelList = new ArrayList<>();
        Map<Integer, String> labelMap = new HashMap<>();

        AisExtractUtil.getCxwAisTypeList().forEach(msgType -> {
            String labelFmt = String.format("消息:%s", msgType);
            labelList.add(labelFmt);
            labelMap.put(msgType, labelFmt);
        });
        ShipReceiveTotalVo shipReceiveTotalVo = new ShipReceiveTotalVo(labelList);
        Map<String, List<AisPushTotalDetailVo>> sateTimeVoList = totalDetailVos.stream().peek(AisPushTotalDetailVo::initMsgTotal).collect(Collectors.groupingBy(AisPushTotalDetailVo::getSateName));
        sateTimeVoList.keySet().stream().sorted().forEach(sateName -> {
            ShipReceiveDetailVo shipReceiveDetailVo = new ShipReceiveDetailVo(sateName, IdUtil.getSnowflakeNextId());
            List<AisPushTotalDetailVo> calcTalVoList = sateTimeVoList.get(sateName);

            AisExtractUtil.getCxwAisTypeList().forEach(msgType -> {
                String labelFmt = String.format("消息:%s", msgType);
                int sum = calcTalVoList.stream().mapToInt(item -> item.getMsgTotalMap().get(msgType).get()).sum();
                shipReceiveDetailVo.addReceiveInfo(labelFmt, sum);

            });
            shipReceiveTotalVo.getDetailList().add(shipReceiveDetailVo);
        });
        return shipReceiveTotalVo;
    }


    private List<TimeRangeVO> splitQueryTime(AisPushTotalDto totalDto) {
        LocalDateTime startTime = totalDto.getStartTime(), endTime = totalDto.getEndTime();
        List<TimeRangeVO> retList = new ArrayList<>();
        long betweenSize = LocalDateTimeUtil.between(startTime, endTime, totalDto.getTotalType().getUnit());
        for (int index = 0; index <= betweenSize; index++) {
            switch (totalDto.getTotalType()) {
                case HOUR -> {
                    retList.add(new TimeRangeVO(startTime.plusHours(index), startTime.plusHours(index + 1)));
                }
                case DAY -> {
                    retList.add(new TimeRangeVO(startTime.plusDays(index), startTime.plusDays(index + 1)));
                }
                case MONTH -> {
                    retList.add(new TimeRangeVO(startTime.plusMonths(index), startTime.plusMonths(index + 1)));
                }
            }
        }
        return retList;
    }

    @Override
    public void push(AisHistoryPushDto pushDto) {
        RAisPushHistory aisPushHistory = getById(pushDto.getDataId());
        if (ObjectUtil.isNull(aisPushHistory)) {
            throw new InvalidParamException("ID错误" + pushDto.getDataId());
        }

        switch (aisPushHistory.getPushChannel()) {
            case PUSH_CXY -> {
                if (pushDto.isResetPush()) {
                    aisPushHistory = RAisPushHistory.makeCxw(aisPushHistory.getHistoryId(), aisPushHistory.getAisTotalInfo(), 0, AisPushStatusEnum.WAIT, aisPushHistory.getPushObsPath());
                    aisPushHistory.appendDesc(String.format("【%s】重新推送", pushDto.getPushUser()));
                    save(aisPushHistory);
                } else {
                    aisPushHistory.setPushStartIdx(aisPushHistory.getPushEndIdx());
                    aisPushHistory.appendDesc(String.format("【%s】手动推送,下标_", pushDto.getPushUser()));
                    updateById(aisPushHistory);
                }
                AisExtractResult extractResult = JacksonUtil.parseObject(aisPushHistory.getAisTotalInfo(), AisExtractResult.class);
                if (extractResult.getAisTotal().get() == aisPushHistory.getPushCount()) {
                    throw new InvalidParamException("已到文件尾部，无需继续推送" + pushDto.getDataId());
                }
                ServiceUtil.instance.getNewSingleThreadPool().execute(new AisCxwPushThread(aisPushHistory));
            }
            case PUSH_OHX -> {
                BAisHistory aisHistory = aisHistoryService.getById(pushDto.getDataId());
                String aisPath = ServiceUtil.instance.getTempPath() + FileUtil.getName(aisHistory.getFileName());
                HWOBSUtil.multipartDownload(SatSystemGlobalConstant.AIS_BUCKET_NAME, aisHistory.getObsPath(), aisPath);
                aisHistoryService.pushOhx(aisHistory, new File(aisPath));
            }
        }
    }

    @Override
    public void pushExceptionData() {
        lambdaQuery().ne(RAisPushHistory::getPushStatus, AisPushStatusEnum.SUCCESS).eq(RAisPushHistory::getPushChannel, AisPushChannelEnum.PUSH_CXY).orderByAsc(RAisPushHistory::getPushTime).list()
                .forEach(aisPushHistory -> {
                    aisPushHistory.setPushStartIdx(aisPushHistory.getPushEndIdx());
                    aisPushHistory.appendDesc("服务重启续推,下标_" + aisPushHistory.getPushEndIdx());
                    ServiceUtil.instance.getNewSingleThreadPool().execute(new AisCxwPushThread(aisPushHistory));
                });
    }

}
