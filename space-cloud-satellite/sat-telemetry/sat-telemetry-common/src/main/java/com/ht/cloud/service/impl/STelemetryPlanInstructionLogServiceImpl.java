package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.STelemetryPlanInstructionLogMapper;
import com.ht.cloud.model.dto.InstructionJoinParamDTO;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.STelemetryPlanInstructionLog;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.param.InstructionJoinParamVo;
import com.ht.cloud.service.IBParamDataService;
import com.ht.cloud.service.ISTelemetryPlanInstructionLogService;
import com.ht.cloud.utils.CommonUtil;
import com.sf.core.utils.DateUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-12-03
 */
@Service
public class STelemetryPlanInstructionLogServiceImpl extends ServiceImpl<STelemetryPlanInstructionLogMapper, STelemetryPlanInstructionLog> implements ISTelemetryPlanInstructionLogService {

    @Autowired
    private STelemetryPlanInstructionLogMapper telemetryPlanInstructionLogMapper;

    @Autowired
    private IBParamDataService paramDataService;

    @Override
    public Page<InstructionJoinParamVo> joinParam(InstructionJoinParamDTO query) {

        // 先找发送的指令集合
        Page<InstructionJoinParamVo> sendInstructionRecord = telemetryPlanInstructionLogMapper.sendInstructionList(query);

        List<InstructionJoinParamVo> joinParamVoList = sendInstructionRecord.getRecords();
        List<InstructionJoinParamVo> addRecordList = new ArrayList<>();

        if (CollectionUtil.isNotEmpty(sendInstructionRecord.getRecords())) {

            // 找出指令发送日志数集合
            Map<Long, List<STelemetryPlanInstructionLog>> instructionLogMap = lambdaQuery()
                    .select(STelemetryPlanInstructionLog::getInstructionId, STelemetryPlanInstructionLog::getSatelliteTime, STelemetryPlanInstructionLog::getInsertTime, STelemetryPlanInstructionLog::getNewDesc, STelemetryPlanInstructionLog::getNewValue)
                    .in(STelemetryPlanInstructionLog::getInstructionId, joinParamVoList.stream().map(InstructionJoinParamVo::getInsId).collect(Collectors.toList()))
                    .list().stream().collect(Collectors.groupingBy(STelemetryPlanInstructionLog::getInstructionId));

            // 先初始化列表，按星时对齐
            joinParamVoList.forEach(paramVo -> {

                String[] telemetryInfo = paramVo.getTelemetryCode().split("@");
                paramVo.setSatelliteId(Long.valueOf(telemetryInfo[1]));
                paramVo.setTelemetryCode(telemetryInfo[0]);

                Map<LocalDateTime, List<STelemetryPlanInstructionLog>> timeInstructionLogMap = instructionLogMap.get(paramVo.getInsId()).stream().collect(Collectors.groupingBy(STelemetryPlanInstructionLog::getSatelliteTime));
                List<LocalDateTime> timeKeyList = timeInstructionLogMap.keySet().stream().sorted().collect(Collectors.toList());

                for (int timeIdx = 0; timeIdx < timeKeyList.size(); timeIdx++) {
                    LocalDateTime dateTime = timeKeyList.get(timeIdx);
                    Timestamp sateTime = DateUtil.toTimestamp(dateTime);
                    InstructionJoinParamVo joinParamVo = paramVo;
                    if (timeIdx != 0) {
                        joinParamVo = new InstructionJoinParamVo(sateTime);
                        addRecordList.add(joinParamVo);
                    }
                    joinParamVo.setSatelliteTime(sateTime);
                    // 按插入时间排序
                    List<STelemetryPlanInstructionLog> instructionLogList = timeInstructionLogMap.get(dateTime);
                    Collections.sort(instructionLogList, Comparator.comparing(STelemetryPlanInstructionLog::getInsertTime));
                    joinParamVo.setSendLogList(instructionLogList);
                }
            });

            joinParamVoList.addAll(addRecordList);

            // 找出时间的参数集合
            List<BParamData> paramDataList = paramDataService.queryFromPackage(query.getParamIds().toArray(new Long[0]),
                    query.getTimeType(), new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME},
                    Boolean.FALSE, DateUtil.toLocalDateTime(joinParamVoList.getFirst().getSatelliteTime()).minusMinutes(1), DateUtil.toLocalDateTime(joinParamVoList.getLast().getSatelliteTime()).plusMinutes(1));

            // 按参数ID分组
            Map<Long, List<BParamData>> paramDataGroupList = paramDataList.stream().collect(Collectors.groupingBy(BParamData::getParamId));

            Map<Timestamp, InstructionJoinParamVo> timeVoMap = joinParamVoList.stream().collect(Collectors.toMap(InstructionJoinParamVo::getSatelliteTime, Function.identity()));

            List<Timestamp> timeKeyList = timeVoMap.keySet().stream().sorted().collect(Collectors.toList());

            // 先进行时间相同的对齐,然后去除掉已经匹配上的
            paramDataGroupList.forEach((paramId, dataList) -> {
                Map<Timestamp, BParamData> timeDataMap = dataList.stream().collect(Collectors.toMap(BParamData::getSatelliteTime, Function.identity()));
                timeVoMap.forEach((time, vo) -> {
                    BParamData paramData = timeDataMap.get(time);
                    if (ObjectUtil.isNotNull(paramData)) {
                        vo.appendData(paramData);
                    }
                });

                dataList.removeIf(item -> timeVoMap.containsKey(item.getSatelliteTime()));

                if (query.getJoinTime() > 0) {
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
                }
            });
        }
        return CommonUtil.copyPage(sendInstructionRecord, joinParamVoList);
    }
}
