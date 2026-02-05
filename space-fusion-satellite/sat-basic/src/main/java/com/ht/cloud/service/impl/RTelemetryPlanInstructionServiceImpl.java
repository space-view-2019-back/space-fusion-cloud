package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.RTelemetryPlanInstructionMapper;
import com.ht.cloud.model.dto.QueryInstructionRecordDTO;
import com.ht.cloud.model.dto.ins.InstructionJoinParamDTO;
import com.ht.cloud.model.dto.telemetry.QueryTelemetryListDto;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.entity.STelemetryPlanInstructionLog;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.ins.InstructionJoinParamVo;
import com.ht.cloud.model.vo.ins.InstructionRecordVo;
import com.ht.cloud.model.vo.telemetry.TelemetryVO;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatTelemetryStatisticsFeignService;
import com.ht.cloud.utils.CommonUtil;
import com.sf.core.model.vo.VueBigSelectVO;
import com.sf.core.model.vo.count.CountGroupVO;
import com.sf.core.utils.DateUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-01
 */
@Service
public class RTelemetryPlanInstructionServiceImpl extends ServiceImpl<RTelemetryPlanInstructionMapper, RTelemetryPlanInstruction> implements IRTelemetryPlanInstructionService {

    @Autowired
    private RTelemetryPlanInstructionMapper telemetryPlanInstructionMapper;

    @Autowired
    private SatTelemetryStatisticsFeignService satTelemetryStatisticsFeignService;

    @Autowired
    private IBInstructionService instructionService;

    @Autowired
    private ISTelemetryPlanInstructionLogService telemetryPlanInstructionLogService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Override
    public void updateUploadInstructionSort(Long satelliteId, Integer sort) {
        telemetryPlanInstructionMapper.updateUploadInstructionSort(satelliteId, sort);
    }

    @Override
    public List<InstructionJoinParamVo> joinParam(InstructionJoinParamDTO query) {
        query.initJoinTime();
        List<InstructionJoinParamVo> retList = new ArrayList<>();

        Map<Long, BInstruction> instructionMap = instructionService.lambdaQuery().select(BInstruction::getId, BInstruction::getCode, BInstruction::getName)
                .in(BInstruction::getId, query.getInstructionIds())
                .eq(BInstruction::getSatelliteId, query.getSatelliteId())
                .list()
                .stream().collect(Collectors.toMap(BInstruction::getId, e -> e));

        List<InstructionJoinParamVo> instructionJoinParamVoList = telemetryPlanInstructionMapper.queryInsSendLog(query);
        if (CollectionUtil.isEmpty(instructionMap)
                || CollectionUtil.isEmpty(instructionJoinParamVoList)) {
            return retList;
        }

        // 指令代号赋值
        instructionJoinParamVoList.forEach(item -> {
            BInstruction instruction = instructionMap.get(item.getInsId());
            if (ObjectUtil.isNotNull(instruction)) {
                item.setInsDesc(instruction.getName());
                item.setInsCode(instruction.getCode());
            }
            item.setSatelliteTimeFmt(LocalDateTimeUtil.format(item.getSatelliteTime(), DatePattern.NORM_DATETIME_MS_PATTERN));
        });

        Map<String, List<BParamData>> paramDataMap = satTelemetryStatisticsFeignService.queryParam(query.transQuery()).getInfo();
        Map<String, List<InstructionJoinParamVo>> joinVoMap = instructionJoinParamVoList.stream().collect(Collectors.groupingBy(InstructionJoinParamVo::getSatelliteTimeFmt));

        List<BParamData> emptyList = new ArrayList<>();
        // 时间合并排序
        List<String> timeList = new ArrayList<>();
        timeList.addAll(paramDataMap.keySet());
        timeList.addAll(joinVoMap.keySet());
        timeList.stream().sorted().collect(Collectors.toList());

        timeList.forEach(timeKey -> {
            List<InstructionJoinParamVo> joinVoList = joinVoMap.get(timeKey);
            InstructionJoinParamVo addJoinVo;
            if (CollectionUtil.isNotEmpty(joinVoList)) {
                // 日志合并
                addJoinVo = joinVoList.get(0);
                addJoinVo.setSendDescList(joinVoList.stream().sorted(Comparator.comparing(InstructionJoinParamVo::getInsertTime)).map(item -> item.getSendDesc()).collect(Collectors.toList()));
            } else {
                addJoinVo = InstructionJoinParamVo.emptyVo(timeKey);
            }
            addJoinVo.setParaDataGroup(paramDataMap.getOrDefault(addJoinVo.getSatelliteTimeFmt(), emptyList).stream().collect(Collectors.toMap(BParamData::getParamId, e -> e)));
            retList.add(addJoinVo);
        });
        return retList;
    }

    @Override
    public void updateApplicationInfo(Long applicationId, String updateMsg) {
//        telemetryPlanInstructionMapper.updateApplicationInfo(applicationId, SatStpUtil.getLoginInfo().getNickname(), updateMsg);
    }

    @Override
    public Page<InstructionRecordVo> sendList(QueryInstructionRecordDTO query) {

        query.initQuery(TimeTypeEnum.SATELLITE_TIME);
        Page<InstructionRecordVo> recordVoPage = telemetryPlanInstructionMapper.sendList(query);

        List<InstructionRecordVo> planInstructionList = recordVoPage.getRecords();

        if (CollectionUtil.isNotEmpty(planInstructionList)) {

            Map<Long, List<STelemetryPlanInstructionLog>> instructionLogMap = telemetryPlanInstructionLogService.lambdaQuery()
                    .select(STelemetryPlanInstructionLog::getInstructionId, STelemetryPlanInstructionLog::getSatelliteTime, STelemetryPlanInstructionLog::getInsertTime, STelemetryPlanInstructionLog::getNewDesc, STelemetryPlanInstructionLog::getNewValue)
                    .in(STelemetryPlanInstructionLog::getInstructionId, planInstructionList.stream().map(InstructionRecordVo::getInsId).collect(Collectors.toList()))
                    .list().stream().collect(Collectors.groupingBy(STelemetryPlanInstructionLog::getInstructionId));

            List<InstructionRecordVo> addRecordList = new ArrayList<>();

            planInstructionList.forEach(paramVo -> {

                String[] telemetryInfo = paramVo.getTelemetryCode().split("@");
                paramVo.setSatelliteId(Long.valueOf(telemetryInfo[1]));
                paramVo.setTelemetryCode(telemetryInfo[0]);

                Map<LocalDateTime, List<STelemetryPlanInstructionLog>> timeInstructionLogMap = instructionLogMap.get(paramVo.getInsId()).stream().collect(Collectors.groupingBy(STelemetryPlanInstructionLog::getSatelliteTime));

                List<LocalDateTime> timeKeyList = timeInstructionLogMap.keySet().stream().sorted().collect(Collectors.toList());

                for (int timeIdx = 0; timeIdx < timeKeyList.size(); timeIdx++) {
                    LocalDateTime dateTime = timeKeyList.get(timeIdx);
                    Timestamp sateTime = DateUtil.toTimestamp(dateTime);
                    InstructionRecordVo joinParamVo = paramVo;
                    if (timeIdx != 0) {
                        joinParamVo = new InstructionRecordVo(sateTime);
                        addRecordList.add(joinParamVo);
                    }
                    joinParamVo.setSatelliteTime(sateTime);
                    // 按插入时间排序
                    List<STelemetryPlanInstructionLog> instructionLogList = timeInstructionLogMap.get(dateTime);
                    Collections.sort(instructionLogList, Comparator.comparing(STelemetryPlanInstructionLog::getInsertTime));
                    joinParamVo.setSendLogList(instructionLogList);
                }
            });
            planInstructionList.addAll(addRecordList);
        }
        return CommonUtil.copyPage(recordVoPage, planInstructionList);
    }

    @Override
    public List<TelemetryVO> telemetryList(QueryTelemetryListDto query) {

        List<TelemetryVO> telemetryPlanList = telemetryPlanService.telemetryList(query);
        if (CollectionUtil.isNotEmpty(telemetryPlanList)) {

            Map<Long, List<RTelemetryPlanInstruction>> instructionMap =
                    lambdaQuery().select(RTelemetryPlanInstruction::getId, RTelemetryPlanInstruction::getTelemetryPlanId, RTelemetryPlanInstruction::getUpdateTime, RTelemetryPlanInstruction::getDescription, RTelemetryPlanInstruction::getContent)
                            .between(RTelemetryPlanInstruction::getUpdateTime, query.getStartTime(), query.getEndTime()).ge(RTelemetryPlanInstruction::getResendCount, 1)
                            .list().stream().collect(Collectors.groupingBy(RTelemetryPlanInstruction::getTelemetryPlanId));

            telemetryPlanList.stream().filter(item -> instructionMap.containsKey(item.getId())).forEach(item -> {
                List<VueBigSelectVO> instructionList = new ArrayList<>();
                instructionMap.get(item.getId()).stream().sorted(Comparator.comparing(RTelemetryPlanInstruction::getUpdateTime))
                        .forEach(subItem -> {
                            instructionList.add(VueBigSelectVO.makeVo(subItem.getContent(), subItem.getDescription(), subItem.getId()));
                        });
                item.setInstructionList(instructionList);
            });
        }
        telemetryPlanList.removeIf(item -> CollectionUtil.isEmpty(item.getInstructionList()));
        return telemetryPlanList;
    }

    @Override
    public Map<Long, Integer> planInsGroup(List<Long> list) {
        List<CountGroupVO> countGroupVOS =  telemetryPlanInstructionMapper.planInsGroup(list);
        if(CollectionUtil.isEmpty(countGroupVOS)) {
            return  new HashMap<>();
        }
        return countGroupVOS.stream().collect(Collectors.toMap(CountGroupVO::getGroupKey,CountGroupVO::getGroupCount));
    }

    @Override
    public void resetSort(Long telemetryPlanId) {
     List<RTelemetryPlanInstruction> telemetryPlanInstructions
             = lambdaQuery().select(RTelemetryPlanInstruction::getSort,RTelemetryPlanInstruction::getId).eq(RTelemetryPlanInstruction::getTelemetryPlanId, telemetryPlanId)
             .orderByAsc(RTelemetryPlanInstruction::getSort).list();

     if(CollectionUtil.isNotEmpty(telemetryPlanInstructions)) {
         AtomicInteger sort = new AtomicInteger(0);
         telemetryPlanInstructions.forEach(item -> {
             item.setSort(sort.incrementAndGet());
         });
         telemetryPlanInstructionMapper.resetSort(telemetryPlanInstructions);
     }

    }

}
