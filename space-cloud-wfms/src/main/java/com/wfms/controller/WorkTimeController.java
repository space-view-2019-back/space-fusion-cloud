package com.wfms.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.enums.ResponseEnum;
import com.sf.core.model.vo.user.SysUserDeptVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.model.vo.user.UserInfoVO;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.core.model.bo.CommonResponse;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.dto.CalcTimeDto;
import com.wfms.dto.process.QueryWbsProgressProcessDTO;
import com.wfms.dto.work.*;
import com.wfms.entity.*;
import com.wfms.enums.NodeJoinType;
import com.wfms.enums.WorkInputType;
import com.wfms.enums.WorkRecordType;
import com.wfms.service.*;
import com.wfms.service.feign.SpaceFusionBasicFeignService;
import com.wfms.util.CacheUtil;
import com.wfms.util.CommonUtil;
import com.wfms.util.TimeNumberConverUtil;
import com.wfms.vo.process.ProcessNodeNameVo;
import com.wfms.vo.userbusiness.UserBasicInfoBusinessVo;
import com.wfms.vo.work.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@RestController
@RequestMapping("/workTime")
@Api(tags = "工时填报接口")
@SatPermission(apiDesc = "工时填报接口")
public class WorkTimeController {

    @Autowired
    private ISWorkTimeRecordService workTimeRecordService;

    @Autowired
    private IBWorkTypeService workTypeService;

    @Autowired
    private IBProcessNodeService processNodeService;

    @Autowired
    private IBProcessService processService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

/*    @Autowired
    private IBDeptService deptService;*/

    @Autowired
    private IBDingClockRecordService dingClockRecordService;

    @Autowired
    private IRNodeJoinService nodeJoinService;

    @Autowired
    private IBDingAttendanceExceptionService dingAttendanceExceptionService;

    @Autowired
    private IBUserTechGroupService userTechGroupService;

    @Autowired
    private IBTechGroupService techGroupService;

    @Autowired
    private IBEstimateWorkDurationWeightService estimateWorkDurationWeightService;

    @ApiOperation(value = "修改填报记录")
    @PostMapping(value = "/updateRecord")
    @SatPermission(apiDesc = "修改填报记录")
    public CommonResponse<?> updateRecord(@RequestBody @Valid WorkRecordDTO recordDTO) {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        recordDTO.validSignKey(loginId);
        List<Long> cacheTypeIds = workTimeRecordService.lambdaQuery()
                .select(SWorkTimeRecord::getId)
                .eq(SWorkTimeRecord::getTypeId, recordDTO.getTypeId())
                .eq(SWorkTimeRecord::getCreateUserId, loginId)
                .eq(SWorkTimeRecord::getWorkDate, recordDTO.getWorkDate()).list().stream().map(SWorkTimeRecord::getId).collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(cacheTypeIds)) {
            //直接覆盖旧的填报工时
            recordDTO.setId(cacheTypeIds.get(0));
        }
        //节点直接更新
        workTimeRecordService.saveOrUpdate(recordDTO.transEty());
        return CommonResponse.success();
    }


    @ApiOperation(value = "新增型号填报记录")
    @PostMapping(value = "/addStyleRecord")
    @SatPermission(apiDesc = "新增型号填报记录")
    public CommonResponse<?> addStyleRecord(@RequestBody @Valid WorkModelRecordDTO recordDTO) {
        workTimeRecordService.save(recordDTO.transEty());
        return CommonResponse.success();
    }

    @ApiOperation(value = "删除填报记录")
    @PostMapping(value = "/removeRecord")
    @SatPermission(apiDesc = "删除填报记录")
    public CommonResponse<?> removeRecord(@ApiParam @RequestParam Long id) {
        boolean success = workTimeRecordService.lambdaUpdate().eq(SWorkTimeRecord::getId, id).eq(SWorkTimeRecord::getCreateUserId, SpaceFusionStpUtil.getLoginId()).remove();
        if (!success) {
            return CommonResponse.errorID();
        }
        return CommonResponse.success();
    }

    @ApiOperation(value = "获取填报统计(月)")
    @PostMapping(value = "/recordTotal")
    @SatPermission(apiDesc = "获取填报统计(月)")
    public CommonResponse<WorkRecordMonthTotalVo> recordTotal(@RequestBody @Valid QueryWorkRecordDTO recordDTO) {
        LocalDate startDate = recordDTO.getDate();
        LocalDate curTime = LocalDate.now();
        if (curTime.getYear() < startDate.getYear()) {
            return CommonResponse.error("年份不能超过:" + curTime.getYear());
        }
        // 获取当前月份的最后一天
        LocalDate endDate = startDate.with(TemporalAdjusters.lastDayOfMonth());
        List<WorkRecordDayTotalVo> totalVoList = new ArrayList<>();
        if (ObjectUtil.isNull(recordDTO.getUserId())) {
            recordDTO.setUserId(SpaceFusionStpUtil.getLoginId());
        }
        List<SWorkTimeRecord> workTimeRecordList = workTimeRecordService.lambdaQuery()
                .select(SWorkTimeRecord::getWorkTime,
                        SWorkTimeRecord::getWorkDate,
                        SWorkTimeRecord::getCreateUserId,
                        SWorkTimeRecord::getTypeId,
                        SWorkTimeRecord::getRecordType,
                        SWorkTimeRecord::getDescription,
                        SWorkTimeRecord::getInputType)
                .eq(SWorkTimeRecord::getCreateUserId, recordDTO.getUserId())
                .gt(SWorkTimeRecord::getWorkTime, 0)
                .between(SWorkTimeRecord::getWorkDate, startDate, endDate)
                .list();

        Map<LocalDate, List<SWorkTimeRecord>> timeRecordGroup = workTimeRecordList.stream().collect(Collectors.groupingBy(SWorkTimeRecord::getWorkDate));
        Map<Long, String> workTypeMap = workTypeService.lambdaQuery().select(BWorkType::getId, BWorkType::getName, BWorkType::isDelete).list().stream().collect(Collectors.toMap(BWorkType::getId, BWorkType::getName));

        //节点映射
        Map<Long, String> processNameMap = processNodeService.getProcessNodeInfoMap(workTimeRecordList.stream().filter(item -> WorkRecordType.NODE.equals(item.getRecordType())).map(SWorkTimeRecord::getTypeId).collect(Collectors.toSet()));
        Map<Long, String> otherNameMap = processService.getProcessInfoMap(workTimeRecordList.stream().filter(item -> WorkRecordType.NODE_CUSTOM.equals(item.getRecordType())).map(SWorkTimeRecord::getTypeId).collect(Collectors.toSet()));

        LocalDate pushDate = startDate;
        while (!pushDate.isAfter(endDate)) {
            WorkRecordDayTotalVo totalVo = new WorkRecordDayTotalVo(pushDate);

            totalVo.setDayCode(CacheUtil.instance.getDateCacheMap().get(pushDate).getDayCode());
            if (!pushDate.isAfter(curTime)) {
                if (pushDate.isEqual(curTime)) {
                    totalVo.setInputType(WorkInputType.WAIT);
                } else {
                    totalVo.setInputType(WorkInputType.MISSING);
                }
                List<SWorkTimeRecord> recordList = timeRecordGroup.get(pushDate);
                if (CollectionUtil.isNotEmpty(recordList)) {
                    recordList.sort(Comparator.comparing(SWorkTimeRecord::getInputType));
                    totalVo.setInputType(recordList.get(0).getInputType());
                    recordList.sort(Comparator.comparing(SWorkTimeRecord::getWorkTime).reversed());
                    Integer workTimeTotalMinutes =recordList.stream().mapToInt(SWorkTimeRecord::getWorkTime).sum();
                    totalVo.setWorkTimeTotal(TimeNumberConverUtil.minutesConvertToHours(workTimeTotalMinutes));
                    totalVo.setWorkTimeMinutesTotal(new BigDecimal(workTimeTotalMinutes));
                    totalVo.setDetailList(recordList.stream().map(item -> {
                        String name = workTypeMap.get(item.getTypeId());
                        switch (item.getRecordType()) {
                            case NODE:
                                name = processNameMap.get(item.getTypeId());
                                break;
                            case NODE_CUSTOM:
                                name = otherNameMap.get(item.getTypeId()) + StrUtil.SLASH + item.getDescription();
                                break;
                        }
                        return new WorkRecordDetailVo(name, TimeNumberConverUtil.minutesConvertToHours(item.getWorkTime()));
                    }).collect(Collectors.toList()));
                }
            }
            totalVoList.add(totalVo);
            pushDate = pushDate.plusDays(1);
        }
        return CommonResponse.success(new WorkRecordMonthTotalVo(totalVoList));
    }


    @ApiOperation(value = "钉钉工作时长（日）")
    @PostMapping(value = "/dingWorkTime")
    @SatPermission(apiDesc = "钉钉工作时长（日）")
    public CommonResponse<BigDecimal> dingWorkTime(@RequestBody @Valid QueryWorkRecordDTO recordDTO) {
        /*BDingClockRecord dingClockRecord = dingClockRecordService.lambdaQuery().eq(BDingClockRecord::getUserId, recordDTO.getUserId())
                .eq(BDingClockRecord::getWorkDate, recordDTO.getDate()).one();
        if (ObjectUtil.isNull(dingClockRecord)) {
            return CommonResponse.success(BigDecimal.ZERO);
        }
        if (ObjectUtil.isNotNull(dingClockRecord.getWorkTime())) {
            return CommonResponse.success(TimeNumberConverUtil.minutesConvertToHours(dingClockRecord.getWorkTime()));
        }
//        if (LocalDateTime.now().toLocalDate().equals(dingClockRecord.getOnWorkTime().toLocalDate())) {
//            dingClockRecord.setOffWorkTime(LocalDateTime.now());
//            long betHour = LocalDateTimeUtil.between(dingClockRecord.getOnWorkTime(), dingClockRecord.getOffWorkTime(), ChronoUnit.HOURS);
//            if (dingClockRecord.decrOneHour()) {
//                betHour -= 1;
//            }
//            return CommonResponse.success(Math.toIntExact(betHour));
//        }
        if(ObjectUtil.isNull(dingClockRecord.getOnWorkTime()) || ObjectUtil.isNull(dingClockRecord.getOffWorkTime())){
            return new CommonResponse<>(true, ResponseEnum.OK, "未打卡或请假", BigDecimal.valueOf(-100));
        }
        // 按分钟算，因为在流程节点填写分钟的话需要精确，所以直接改成分钟
        if (LocalDateTime.now().toLocalDate().equals(dingClockRecord.getOnWorkTime().toLocalDate())) {
            dingClockRecord.setOffWorkTime(LocalDateTime.now());
            long betMinutes = LocalDateTimeUtil.between(dingClockRecord.getOnWorkTime(), dingClockRecord.getOffWorkTime(), ChronoUnit.MINUTES);
            if (dingClockRecord.decrOneHour()) {
                betMinutes -= 60;
            }
            if(betMinutes < 0){
                betMinutes = 0;
            }
            return CommonResponse.success(TimeNumberConverUtil.minutesConvertToHours(Math.toIntExact(betMinutes)));
        }
        return CommonResponse.success(new BigDecimal(9));*/
        BigDecimal hours = dingAttendanceExceptionService.calculateWorkHoursForDate(recordDTO.getDate(), recordDTO.getUserId());
        return CommonResponse.success(hours);
    }


    @ApiOperation(value = "获取填报详情（日）")
    @PostMapping(value = "/recordDetail")
    @SatPermission(apiDesc = "获取填报详情（日）")
    public CommonResponse<List<WorkRecordInputVo>> recordDetail(@RequestBody @Valid QueryWorkRecordDTO recordDTO) {
        LocalDate queryDate = recordDTO.getDate();
        LocalDate curTime = LocalDate.now();
        if (queryDate.isAfter(curTime)) {
            return CommonResponse.success();
        }
        Long loginId = SpaceFusionStpUtil.getLoginId();
        if (ObjectUtil.isNull(recordDTO.getUserId())) {
            recordDTO.setUserId(loginId);
        }
        /* 当日已经填报的记录 */
        List<SWorkTimeRecord> timeRecordList = workTimeRecordService.lambdaQuery().eq(SWorkTimeRecord::getCreateUserId, recordDTO.getUserId()).eq(SWorkTimeRecord::getWorkDate, queryDate).list();

        /*  类型分类获取(显示的类型) */
        List<BWorkType> workTypeList = workTypeService.getShowType(loginId, SystemGlobalConstant.MODEL_PROJECT);
        Map<Long, String> workTypeMap = workTypeList.stream().collect(Collectors.toMap(BWorkType::getId, BWorkType::getName));

        //因为已经填报了的还可能会被隐藏掉，所以要追加进去(非型号)
        Set<Long> hideIds = timeRecordList.stream().filter(item -> WorkRecordType.WORK_TYPE.equals(item.getRecordType()) && !workTypeMap.containsKey(item.getTypeId())).map(SWorkTimeRecord::getTypeId).collect(Collectors.toSet());
//        if (CollectionUtil.isNotEmpty(hideIds)) {
//            workTypeList.addAll(workTypeService.lambdaQuery().select(BWorkType::getId, BWorkType::getParentId, BWorkType::getName, BWorkType::isDelete).in(BWorkType::getId, hideIds).list());
//        }
        appendRemoveWorkType(workTypeList, hideIds);
        //去除型号
        BWorkType modelType = workTypeList.stream().filter(workType -> workType.getLevel() == 1 && workType.getName().equals(SystemGlobalConstant.MODEL_PROJECT)).findFirst().get();

        Map<Long, List<BWorkType>> workTypeGroup = workTypeList.stream().collect(Collectors.groupingBy(BWorkType::getParentId));

        //去除型号
        workTypeList.removeIf(item -> item.getId().equals(modelType.getId()) || (StrUtil.isNotBlank(item.getPath()) && item.getPath().contains(modelType.getId().toString())));

        List<WorkRecordInputVo> recordInputVoList = new ArrayList<>();

        //获取已经填写了的型号节点和带填写的型号节点，进行去重和查询（流程节点）
        Set<Long> nodeIds = timeRecordList.stream().filter(item -> WorkRecordType.NODE.equals(item.getRecordType())).map(SWorkTimeRecord::getTypeId).collect(Collectors.toSet());
        Set<Long> assignNodes = processNodeService.assignUserNodes(loginId, queryDate);
        Set<Long> queryIds = CollectionUtil.unionDistinct(nodeIds, assignNodes);

        //根据型号分组
        Map<Long, List<ProcessNodeNameVo>> nodeNameVoMap = processNodeService.getProcessNodeInfoGroup(queryIds);

        //流程-自定义的类型
        Set<Long> nodeCustomIds = timeRecordList.stream().filter(item -> WorkRecordType.NODE_CUSTOM.equals(item.getRecordType())).map(SWorkTimeRecord::getTypeId).collect(Collectors.toSet());
        Map<Long, String> processNameMap = processService.getProcessInfoMap(nodeCustomIds);

        //型号相关的按型号分组
        Map<Long, List<SWorkTimeRecord>> timeRecordGroupMap = timeRecordList.stream().filter(item -> !WorkRecordType.WORK_TYPE.equals(item.getRecordType())).collect(Collectors.groupingBy(SWorkTimeRecord::getStyleId));
        WorkRecordInputVo workRecordInputModelVo = new WorkRecordInputVo(modelType.getName());
        workRecordInputModelVo.setModel(true);
        workRecordInputModelVo.setDetailList(workNodeGroup(loginId, workTypeGroup, modelType.getId(), timeRecordGroupMap, nodeNameVoMap, processNameMap));
        recordInputVoList.add(workRecordInputModelVo);

        //其他工作类型
        Map<Long, SWorkTimeRecord> timeRecordMap = timeRecordList.stream().filter(item -> WorkRecordType.WORK_TYPE.equals(item.getRecordType())).collect(Collectors.toMap(SWorkTimeRecord::getTypeId, Function.identity()));
        workTypeList.stream().filter(item -> item.getParentId().equals(SystemGlobalConstant.DEF_PARENT_ID))
                .sorted(Comparator.comparingInt(BWorkType::getSort)).forEach(bWorkType -> {
            WorkRecordInputVo workRecordInputVo = new WorkRecordInputVo(bWorkType.getName());
            workRecordInputVo.setDetailList(workOtherGroup(loginId, workTypeGroup, bWorkType.getId(), timeRecordMap));
            recordInputVoList.add(workRecordInputVo);
        });
        //空节点移除，不做展示
        recordInputVoList.stream().filter(item -> item.isModel()).forEach(item -> {
            item.getDetailList().removeIf(subItem -> CollectionUtil.isEmpty(subItem.getDetailList()));
        });
        recordInputVoList.removeIf(item -> CollectionUtil.isEmpty(item.getDetailList()));
        AtomicInteger atomicGroup = new AtomicInteger(1);
        recordInputVoList.forEach(item -> {
            item.setGroupName(atomicGroup.getAndIncrement() + StrUtil.DOT + item.getGroupName());
        });
        return CommonResponse.success(recordInputVoList);
    }

    private List<WorkRecordInputDetailVo> workNodeGroup(Long loginId, Map<Long, List<BWorkType>> workTypeGroup, Long parentId, Map<Long, List<SWorkTimeRecord>> timeRecordGroupMap, Map<Long, List<ProcessNodeNameVo>> nodeNameVoMap, Map<Long, String> processNameMap) {
        List<WorkRecordInputDetailVo> detailVoList = new ArrayList<>();
        List<BWorkType> workTypeDTOList = workTypeGroup.get(parentId);
        if (CollectionUtil.isNotEmpty(workTypeDTOList)) {
            workTypeDTOList = workTypeDTOList.stream()
                    .sorted(Comparator.comparing(BWorkType::getSort)) // 补充二级排序
                    .collect(Collectors.toList());
            //遍历2级节点
            workTypeDTOList.forEach(level2Dto -> {
                List<BWorkType> workTypeDTListLev3 = workTypeGroup.get(level2Dto.getId());
                if (CollectionUtil.isNotEmpty(workTypeDTListLev3)) {
                    workTypeDTListLev3 = workTypeDTListLev3.stream()
                            .sorted(Comparator.comparing(BWorkType::getSort)).collect(Collectors.toList()); // 补充三级排序
                    //遍历3级节点
                    workTypeDTListLev3.forEach(level3Dto -> {
                        WorkRecordInputDetailVo detailLev3Vo = new WorkRecordInputDetailVo(level2Dto.getName(), level3Dto.getId());
                        detailLev3Vo.setSubName(level3Dto.getName());
                        setModelInfo(loginId, level3Dto, detailLev3Vo, timeRecordGroupMap, nodeNameVoMap, processNameMap);
                        detailVoList.add(detailLev3Vo);
                    });
                } else {
                    WorkRecordInputDetailVo detailLev2Vo = new WorkRecordInputDetailVo(level2Dto.getName(), level2Dto.getId());
                    setModelInfo(loginId, level2Dto, detailLev2Vo, timeRecordGroupMap, nodeNameVoMap, processNameMap);
                    detailVoList.add(detailLev2Vo);

                }
            });
        }
        return detailVoList;
    }

    private void setModelInfo(Long loginId, BWorkType levelDto, WorkRecordInputDetailVo detailLevVo, Map<Long, List<SWorkTimeRecord>> timeRecordGroupMap, Map<Long, List<ProcessNodeNameVo>> nodeNameVoMap, Map<Long, String> processNameMap) {
        detailLevVo.calcSignKey(loginId);
        detailLevVo.setDelete(levelDto.isDelete());
        detailLevVo.changeModel();
        Long styleId = levelDto.getId();
        //获取流程的名称和节点名称，进行映射
        List<ProcessNodeNameVo> nodeNameVoList = nodeNameVoMap.get(styleId);
        Set<Long> nodeIdSet = new HashSet<>();
        //追加已经填写的记录
        List<SWorkTimeRecord> timeRecordList = timeRecordGroupMap.get(styleId);
        if (CollectionUtil.isNotEmpty(timeRecordList)) {
            timeRecordList.forEach(timeRecord -> {
                if (Objects.requireNonNull(timeRecord.getRecordType()) == WorkRecordType.NODE) {
                    if (CollectionUtil.isNotEmpty(nodeNameVoList)) {
                        Map<Long, ProcessNodeNameVo> nodeNameMap = nodeNameVoList.stream().collect(Collectors.toMap(ProcessNodeNameVo::getNodeId, Function.identity()));
                        if (ObjectUtil.isNotNull(nodeNameMap.get(timeRecord.getTypeId()))) {
                            WorkRecordInputDetailVo nodeDetailLev4Vo = new WorkRecordInputDetailVo(nodeNameMap.get(timeRecord.getTypeId()));
                            nodeDetailLev4Vo.resetWorkTime(timeRecord);
                            nodeDetailLev4Vo.calcSignKey(loginId);
                            detailLevVo.getDetailList().add(nodeDetailLev4Vo);
                            nodeIdSet.add(timeRecord.getTypeId());
                        }
                    }
                } else {
                    WorkRecordInputDetailVo nodeCustomDetailLev4Vo = new WorkRecordInputDetailVo(processNameMap.get(timeRecord.getTypeId()), timeRecord);
                    nodeCustomDetailLev4Vo.resetWorkTime(timeRecord);
                    nodeCustomDetailLev4Vo.setDeleteId(timeRecord.getId());
                    nodeCustomDetailLev4Vo.calcSignKey(loginId);
                    detailLevVo.getDetailList().add(nodeCustomDetailLev4Vo);
                }
            });
        }
        //未填写的记录（流程节点）
        if (CollectionUtil.isNotEmpty(nodeNameVoList)) {
            nodeNameVoList.removeIf(item -> nodeIdSet.contains(item.getNodeId()));
            nodeNameVoList.forEach(detailVo -> {
                WorkRecordInputDetailVo detailLev4Vo = new WorkRecordInputDetailVo(detailVo);
                detailLev4Vo.calcSignKey(loginId);
                detailLevVo.getDetailList().add(detailLev4Vo);
            });
        }
        detailLevVo.getDetailList().sort(Comparator.comparing(WorkRecordInputDetailVo::getRecordType));
    }


    private List<WorkRecordInputDetailVo> workOtherGroup(Long loginId, Map<Long, List<BWorkType>> workTypeGroup, Long parentId, Map<Long, SWorkTimeRecord> timeRecordMap) {
        List<WorkRecordInputDetailVo> detailVoList = new ArrayList<>();
        List<BWorkType> workTypeDTOList = workTypeGroup.get(parentId);
        if (CollectionUtil.isNotEmpty(workTypeDTOList)) {
            workTypeDTOList = workTypeDTOList.stream()
                    .sorted(Comparator.comparing(BWorkType::getSort))
                    .collect(Collectors.toList());
            //遍历2级节点
            workTypeDTOList.stream().sorted(Comparator.comparing(BWorkType::getSort)).forEach(level2Dto -> {
                List<BWorkType> workTypeDTListLev3 = workTypeGroup.get(level2Dto.getId());
                if (CollectionUtil.isNotEmpty(workTypeDTListLev3)) {
                    workTypeDTListLev3 = workTypeDTListLev3.stream()
                            .sorted(Comparator.comparing(BWorkType::getSort)).collect(Collectors.toList());
                    //遍历3级节点
                    workTypeDTListLev3.forEach(level3Dto -> {
                        WorkRecordInputDetailVo detailLev3Vo = new WorkRecordInputDetailVo(level2Dto.getName(), level3Dto.getId());
                        detailLev3Vo.resetWorkTime(timeRecordMap.get(level3Dto.getId()));
                        detailLev3Vo.setSubName(level3Dto.getName());
                        detailLev3Vo.setDelete(level3Dto.isDelete());
                        detailLev3Vo.calcSignKey(loginId);
                        detailVoList.add(detailLev3Vo);
                    });
                } else {
                    WorkRecordInputDetailVo detailLev2Vo = new WorkRecordInputDetailVo(level2Dto.getName(), level2Dto.getId());
                    detailLev2Vo.resetWorkTime(timeRecordMap.get(level2Dto.getId()));
                    detailLev2Vo.setDelete(level2Dto.isDelete());
                    detailLev2Vo.calcSignKey(loginId);
                    detailVoList.add(detailLev2Vo);
                }
            });
        }
        return detailVoList;
    }

    /**
     * 从 BProcessNode 中解析最终的专业组名称：
     * techGroupId 为空时直接取 techGroup 字段（历史数据兼容），不为空时从预加载的 Map 中获取。
     */
    private String resolveTechGroup(BProcessNode processNode, Map<Long, String> techGroupIdNameMap) {
        if (Objects.isNull(processNode.getTechGroupId())) {
            return processNode.getTechGroup();
        }
        return techGroupIdNameMap.getOrDefault(processNode.getTechGroupId(), processNode.getTechGroup());
    }

    @ApiOperation(value = "wbs工时报表")
    @PostMapping(value = "/wbsReportTotal")
    @SatPermission(apiDesc = "wbs工时报表")
    public CommonResponse<List<WorkWbsReportVo>> wbsReportTotal(@RequestBody @Valid QueryReportDTO reportDTO) {
        List<WorkWbsReportVo> wbsReportVoList = new ArrayList<>();

        /* 当日已经填报的记录 */
        List<SWorkTimeRecord> timeRecordList = workTimeRecordService.lambdaQuery()
                .eq(SWorkTimeRecord::getStyleId, reportDTO.getStyleId()).between(SWorkTimeRecord::getWorkDate, reportDTO.getStartDate(), reportDTO.getEndDate()).list();

        //流程ID
        Set<Long> processIds = timeRecordList.stream().filter(item -> WorkRecordType.NODE_CUSTOM.equals(item.getRecordType())).map(SWorkTimeRecord::getTypeId).collect(Collectors.toSet());
        //节点ID
        //筛选流程节点
        Map<Long, List<BProcessNode>> processNodeGroupMap = new HashMap<>();
        Set<Long> nodeIds = timeRecordList.stream().filter(item -> WorkRecordType.NODE.equals(item.getRecordType())).map(SWorkTimeRecord::getTypeId).collect(Collectors.toSet());
        if (CollectionUtil.isNotEmpty(nodeIds)) {
            List<BProcessNode> processNodes = processNodeService.lambdaQuery()
                    .select(BProcessNode::getProcessId, BProcessNode::getId, BProcessNode::getName,
                            BProcessNode::getTechGroupType, BProcessNode::getTechGroup, BProcessNode::getTechGroupId,
                            BProcessNode::getWorkType, BProcessNode::getEstimateWorkDuration)
                    .in(BProcessNode::getId, nodeIds).list();
            processIds.addAll(processNodes.stream().map(BProcessNode::getProcessId).collect(Collectors.toSet()));
            processNodeGroupMap.putAll(processNodes.stream().collect(Collectors.groupingBy(BProcessNode::getProcessId)));
        }
        if (CollectionUtil.isEmpty(processIds)) {
            return CommonResponse.success(wbsReportVoList);
        }
        // 一次性获取所有专业组信息，构建 id->techGroup 名称的 Map
        Map<Long, String> techGroupIdNameMap = techGroupService.lambdaQuery()
                .select(BTechGroup::getId, BTechGroup::getTechGroup)
                .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                .list().stream().collect(Collectors.toMap(BTechGroup::getId, BTechGroup::getTechGroup));
        //获取流程的相关信息
        List<BProcess> processList = processService.lambdaQuery().select(BProcess::getId, BProcess::getName, BProcess::getTechGroup, BProcess::getSystemGroup, BProcess::getStyleId).in(BProcess::getId, processIds).list();
        if (CollectionUtil.isEmpty(processList)) {
            return CommonResponse.success(wbsReportVoList);
        }

        // 加载预计工时加权配置，key = techGroupId_workType.type
        Map<String, BigDecimal> weightMap = new HashMap<>();
        List<BEstimateWorkDurationWeight> weightList = estimateWorkDurationWeightService.lambdaQuery()
                .eq(BEstimateWorkDurationWeight::getStyleId, reportDTO.getStyleId())
                .eq(BEstimateWorkDurationWeight::getDeleteFlag, Boolean.FALSE)
                .list();
        weightList.forEach(w -> {
            String key = w.getTechGroupId() + "_" + (w.getWorkType() != null ? w.getWorkType().getType() : "");
            weightMap.put(key, w.getWeight());
        });

        //流程节点映射
        Map<Long, List<SWorkTimeRecord>> nodeTimeRecordMap =
                timeRecordList.stream().filter(item -> WorkRecordType.NODE.equals(item.getRecordType()))
                        .collect(Collectors.groupingBy(SWorkTimeRecord::getTypeId));

        //流程映射
        Map<Long, List<SWorkTimeRecord>> customTimeRecordMap = timeRecordList.stream().filter(item -> WorkRecordType.NODE_CUSTOM.equals(item.getRecordType())).collect(Collectors.groupingBy(SWorkTimeRecord::getTypeId));

        //按分系统分组，做第一层统计
        AtomicInteger systemGroupAtomic = new AtomicInteger(1);
        Map<String, List<BProcess>> systemGroupMap = processList.stream().collect(Collectors.groupingBy(BProcess::getSystemGroup));
        Set<Long> userIdSet = new HashSet<>();
        systemGroupMap.forEach((systemGroup, systemProcessList) -> {
            String systemSeqNo = String.valueOf(systemGroupAtomic.getAndIncrement());
            WorkWbsReportVo wbsReportVoL1 = new WorkWbsReportVo(systemGroup, systemSeqNo);
            AtomicInteger processGroupAtomic = new AtomicInteger(1);
            //流程节遍历
            systemProcessList.forEach(process -> {
                String processSeqNo = systemSeqNo + StrUtil.DOT + processGroupAtomic.getAndIncrement();
                WorkWbsReportVo wbsReportVoL2 = new WorkWbsReportVo(process.getName(), processSeqNo);
                //流程节点遍历
                AtomicInteger processNodeAtomic = new AtomicInteger(1);
                processNodeGroupMap.getOrDefault(process.getId(), new ArrayList<>()).forEach(processNode -> {
                    //暂时未统计子节点和流程
                    String processNodeSeqNo = processSeqNo + StrUtil.DOT + processNodeAtomic.getAndIncrement();
                    WorkWbsReportVo wbsReportVoL3 = new WorkWbsReportVo(processNode.getName(), processNodeSeqNo);
                    List<SWorkTimeRecord> processNodeRecordList = nodeTimeRecordMap.get(processNode.getId());
                    SWorkTimeRecord processNodeRecord = processNodeRecordList.get(0);
                    processNodeRecord.setWorkTime(processNodeRecordList.stream().mapToInt(SWorkTimeRecord::getWorkTime).sum());
                    String resolvedTechGroup = resolveTechGroup(processNode, techGroupIdNameMap);
                    //时间逐级统计
                    wbsReportVoL3.putTotalInfo(processNodeRecord, resolvedTechGroup);
                    wbsReportVoL2.putTotalInfo(processNodeRecord, resolvedTechGroup);
                    wbsReportVoL1.putTotalInfo(processNodeRecord, resolvedTechGroup);
                    // 设置类型
                    if (processNode.getWorkType() != null) {
                        wbsReportVoL3.setWorkTypeName(processNode.getWorkType().getDesc());
                    }
                    // 设置通用工时和估计工时
                    if (processNode.getEstimateWorkDuration() != null) {
                        wbsReportVoL3.setGeneralEstimateWorkDuration(
                                TimeNumberConverUtil.minutesConvertToHours(new BigDecimal(processNode.getEstimateWorkDuration())).toString()
                        );
                        // 估计工时 = 权重 × 通用工时
                        String weightKey = processNode.getTechGroupId() + "_" +
                                (processNode.getWorkType() != null ? processNode.getWorkType().getType() : "");
                        BigDecimal weight = weightMap.get(weightKey);
                        if (weight != null) {
                            BigDecimal estimatedMinutesBd = weight.multiply(new BigDecimal(processNode.getEstimateWorkDuration()))
                                    .setScale(0, java.math.RoundingMode.HALF_UP);
                            wbsReportVoL3.setEstimatedWorkDurationMinutes(estimatedMinutesBd.longValue());
                            wbsReportVoL3.setEstimatedWorkDuration(
                                    TimeNumberConverUtil.minutesConvertToHours(estimatedMinutesBd).toString()
                            );
                        }
                    }
                    wbsReportVoL2.appendChildren(wbsReportVoL3);
                });
                customTimeRecordMap.getOrDefault(process.getId(), new ArrayList<>()).forEach(customRecord -> {
                    //暂时未统计子节点和流程
                    String processNodeSeqNo = processSeqNo + StrUtil.DOT + processNodeAtomic.getAndIncrement();
                    WorkWbsReportVo wbsReportVoL3 = new WorkWbsReportVo(customRecord.getDescription(), processNodeSeqNo);
                    //时间逐级统计
                    wbsReportVoL3.putTotalInfo(customRecord, StrUtil.EMPTY);
                    wbsReportVoL2.putTotalInfo(customRecord, StrUtil.EMPTY);
                    wbsReportVoL1.putTotalInfo(customRecord, StrUtil.EMPTY);
                    wbsReportVoL2.appendChildren(wbsReportVoL3);
                });
                wbsReportVoL2.putTotalInfo(SWorkTimeRecord.Null(), process.getTechGroup());
                wbsReportVoL2.transTechGroup();
                wbsReportVoL1.putTotalInfo(SWorkTimeRecord.Null(), process.getTechGroup());
                wbsReportVoL1.appendChildren(wbsReportVoL2);
            });
            if (CollectionUtil.isNotEmpty(wbsReportVoL1.getUserTimeMap())) {
                userIdSet.addAll(wbsReportVoL1.getUserTimeMap().keySet());
            }
            wbsReportVoL1.transTechGroup();
            wbsReportVoList.add(wbsReportVoL1);
        });

//        List<SUser> userList = userService.lambdaQuery().select(SUser::getId, SUser::getNickname).in(SUser::getId, userIdSet).orderByAsc(SUser::getNickname).list();
        com.sf.core.model.bo.CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap = spaceFusionBasicFeignService.getBasicInfoAll();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userBasicMap.getInfo();
        // 根据userIdSet从userBasicInfoVoMap获取数据
        List<UserBasicInfoBusinessVo> userList = userIdSet.stream()
                .map(userId -> {
                    UserBasicInfoVo vo = userBasicInfoVoMap.get(userId);
                    UserBasicInfoBusinessVo userBasicInfoBusinessVo = new UserBasicInfoBusinessVo();
                    BeanUtils.copyProperties(vo, userBasicInfoBusinessVo);
                    return userBasicInfoBusinessVo;
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(UserBasicInfoVo::getNickname))
                .collect(Collectors.toList());


                //先生成头部信息,并将用户信息打标
        WorkWbsReportVo headerReportVo = WorkWbsReportVo.headerReport();
        AtomicInteger sortIdxAtomic = new AtomicInteger(0);
        userList.forEach(user -> {
            headerReportVo.getDetailDataList().add(user.getNickname());
            user.setIndex(sortIdxAtomic.getAndIncrement());
        });

        Map<Long, Integer> userSortMap = userList.stream().collect(Collectors.toMap(UserBasicInfoBusinessVo::getId, UserBasicInfoBusinessVo::getIndex));
        AtomicInteger total = new AtomicInteger();
        //统一排序进行列转换
        wbsReportVoList.forEach(wbsReportVoL1 -> {
            wbsReportVoL1.calcWorkTime(userSortMap);
            wbsReportVoL1.getChildren().forEach(wbsReportVoL2 -> {
                wbsReportVoL2.calcWorkTime(userSortMap);
                wbsReportVoL2.getChildren().forEach(wbsReportVoL3 -> {
                    wbsReportVoL3.calcWorkTime(userSortMap);
                    wbsReportVoL3.calcDeviation();
                });
            });
            total.addAndGet(wbsReportVoL1.getWorkTimeTempTotal());
        });
        wbsReportVoList.add(0, headerReportVo);
        wbsReportVoList.add(WorkWbsReportVo.totalReport(TimeNumberConverUtil.minutesConvertToHours(total.get()), headerReportVo.getDetailDataList().size()));
        return CommonResponse.success(wbsReportVoList);
    }


    private Set<Long> getRemoveWorkTypeIds(List<BWorkType> workTypeList, List<SWorkTimeRecord> timeRecordList) {
        Set<Long> workTimeIds = workTypeList.stream().map(item -> item.getId()).collect(Collectors.toSet());
        Set<Long> appendStyleIds = new HashSet<>();
        timeRecordList.forEach(item -> {
            if (!workTimeIds.contains(item.getTypeId())) {
                appendStyleIds.add(item.getTypeId());
            }
        });
        return appendStyleIds;
    }

    private void appendRemoveWorkType(List<BWorkType> workTypeList, Set<Long> appendStyleIds) {
        if (CollectionUtil.isNotEmpty(appendStyleIds)) {
            Set<Long> workTimeIds = workTypeList.stream().map(item -> item.getId()).collect(Collectors.toSet());
            List<BWorkType> queryList = workTypeService.getPathWorkType(appendStyleIds);
            queryList.forEach(item -> {
                if (!workTimeIds.contains(item.getId())) {
                    workTypeList.add(item);
                }
            });
        }
    }


    @ApiOperation(value = "分类工时报表")
    @PostMapping(value = "/workTimeReportTotal")
    @SatPermission(apiDesc = "分类工时报表")
    public CommonResponse<List<WorkTypeReportVo>> excelReport(@RequestBody @Valid QueryWorkReportDTO reportDTO) {
        List<WorkTypeReportVo> workTypeReportVoList = new ArrayList<>();
        /* 当日已经填报的记录 */
        List<SWorkTimeRecord> timeRecordList = workTimeRecordService.lambdaQuery()
                .between(SWorkTimeRecord::getWorkDate, reportDTO.getStartDate(), reportDTO.getEndDate()).list();

        List<BWorkType> workTypeList = workTypeService.lambdaQuery().eq(BWorkType::isDelete, Boolean.FALSE).list();
        appendRemoveWorkType(workTypeList, getRemoveWorkTypeIds(workTypeList, timeRecordList));

        CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap = spaceFusionBasicFeignService.getBasicInfoAll();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userBasicMap.getInfo();
        //表头
        Map<Long, List<WorkTypeVo>> workTypeGroup = workTypeList.stream().map(item -> item.transShow(userBasicInfoVoMap)).collect(Collectors.groupingBy(WorkTypeVo::getParentId));
        workTypeGroup(workTypeGroup, SystemGlobalConstant.DEF_PARENT_ID);

        WorkTypeReportVo reportVoLin1 = WorkTypeReportVo.headerReport();
        WorkTypeReportVo reportVoLin2 = WorkTypeReportVo.headerReport();
        WorkTypeReportVo reportVoLin3 = WorkTypeReportVo.headerReport();

        Map<Long, List<SWorkTimeRecord>> customTimeRecordMap = timeRecordList.stream().filter(item -> WorkRecordType.NODE_CUSTOM.equals(item.getRecordType())).collect(Collectors.groupingBy(SWorkTimeRecord::getStyleId));

        AtomicInteger atomicL1 = new AtomicInteger(1);
        Map<Long, Integer> styleSortMap = new HashMap<>();
        List<String> totalGroupList = new ArrayList<>();

        //计算型号的下标
        AtomicInteger styleAtomic = new AtomicInteger(0);

        List<WorkTypeVo> level1Types = new ArrayList<>(workTypeGroup.get(SystemGlobalConstant.DEF_PARENT_ID));

        // 1. 分离固定型号和其他类型
        List<WorkTypeVo> modelProjects = level1Types.stream()
                .filter(t -> SystemGlobalConstant.MODEL_PROJECT.equals(t.getName()))
                .collect(Collectors.toList());

        List<WorkTypeVo> otherTypes = level1Types.stream()
                .filter(t -> !SystemGlobalConstant.MODEL_PROJECT.equals(t.getName()))
                .collect(Collectors.toList());

        // 2. 使用两个流合并，确保固定型号在前
        Stream.concat(
                modelProjects.stream(),
                otherTypes.stream()
        ).forEach(workTypeL1 -> {

            //1级信息,没有子节点的直接过滤掉
            List<WorkTypeVo> workTypeListL2 = workTypeGroup.get(workTypeL1.getId());
            if (CollectionUtil.isNotEmpty(workTypeListL2)) {
                workTypeL1.setName(atomicL1.getAndIncrement() + StrUtil.DOT + workTypeL1.getName());
                totalGroupList.add(workTypeL1.getName() + "合计");
                //2级信息
                workTypeListL2.forEach(workTypeL2 -> {
                    List<WorkTypeVo> workTypeListL3 = workTypeGroup.get(workTypeL2.getId());
                    if (CollectionUtil.isNotEmpty(workTypeListL3)) {
                        workTypeListL3.forEach(workTypeL3 -> {
                            //添加虚拟三级
                            if (customTimeRecordMap.containsKey(workTypeL3)) {
                                //没有3级节点，追加空数据
                                reportVoLin3.addEmptyData();
                                reportVoLin2.addData(workTypeL2.getName());
                                reportVoLin1.addData(workTypeL1.getName());
                                styleSortMap.put(workTypeL2.getId(), styleAtomic.getAndIncrement());
                            } else {
                                //3级信息
                                reportVoLin3.addData(workTypeL3.getName());
                                reportVoLin2.addData(workTypeL2.getName());
                                reportVoLin1.addData(workTypeL1.getName());
                                styleSortMap.put(workTypeL3.getId(), styleAtomic.getAndIncrement());
                            }
                        });
                    } else {
                        //没有3级节点，追加空数据
                        reportVoLin3.addEmptyData();
                        reportVoLin2.addData(workTypeL2.getName());
                        reportVoLin1.addData(workTypeL1.getName());
                        styleSortMap.put(workTypeL2.getId(), styleAtomic.getAndIncrement());
                    }
                });
            }
        });

        workTypeReportVoList.add(reportVoLin1);
        workTypeReportVoList.add(reportVoLin2);
        workTypeReportVoList.add(reportVoLin3);

        //根据用户及记录统计工时
        if (CollectionUtil.isNotEmpty(timeRecordList)) {
            Set<Long> userIdSet = timeRecordList.stream().map(SWorkTimeRecord::getCreateUserId).collect(Collectors.toSet());

            List<BUserTechGroup> userTechGroupList = userTechGroupService.lambdaQuery().in(BUserTechGroup::getUserId, userIdSet).eq(BUserTechGroup::getDeleteFlag, Boolean.FALSE).list();
            Map<Long, BUserTechGroup> userTechGroupMap = new HashMap<>();
            if(CollectionUtil.isNotEmpty(userTechGroupList)){
                userTechGroupMap.putAll(userTechGroupList.stream().collect(Collectors.toMap(BUserTechGroup::getUserId, item -> item)));
            }
            // 一次性获取所有专业组信息，构建 id->techGroup 名称的 Map
            Set<Long> userTechGroupIds = userTechGroupList.stream()
                    .map(BUserTechGroup::getTechGroupId).filter(Objects::nonNull).collect(Collectors.toSet());
            Map<Long, String> userTechGroupIdNameMap = new HashMap<>();
            if (CollectionUtil.isNotEmpty(userTechGroupIds)) {
                userTechGroupIdNameMap.putAll(techGroupService.lambdaQuery()
                        .select(BTechGroup::getId, BTechGroup::getTechGroup)
                        .in(BTechGroup::getId, userTechGroupIds)
                        .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                        .list().stream().collect(Collectors.toMap(BTechGroup::getId, BTechGroup::getTechGroup)));
            }

//            List<SUser> userList = userService.lambdaQuery().select(SUser::getId, SUser::getNickname, SUser::getDeptId, SUser::getTechGroup).in(SUser::getId, userIdSet).orderByAsc(SUser::getNickname).list();

            // 单独获取所在的所有科室
            List<Long> userIdList = userIdSet.stream().toList();
            CommonResponse<List<SysUserDeptVO>> userListDeptResp = spaceFusionBasicFeignService.getUserListDept(userIdList);
            List<SysUserDeptVO> userListDept = userListDeptResp.getInfo();
            Map<Long, String> userDeptNamesMap = new HashMap<>();   // 不为null，逗号隔开
            if(CollectionUtil.isNotEmpty(userListDept)){
                userDeptNamesMap.putAll(userListDept.stream().collect(Collectors.groupingBy(SysUserDeptVO::getUserId, Collectors.mapping(SysUserDeptVO::getDeptName, Collectors.joining(",")))));
            }

            // 根据userIdSet从userBasicInfoVoMap获取数据
            List<UserBasicInfoBusinessVo> userList = userIdSet.stream()
                    .map(userId -> {
                        UserBasicInfoVo vo = userBasicInfoVoMap.get(userId);
                        UserBasicInfoBusinessVo userBasicInfoBusinessVo = new UserBasicInfoBusinessVo();
                        BeanUtils.copyProperties(vo, userBasicInfoBusinessVo);
                        BUserTechGroup bUserTechGroup = userTechGroupMap.get(userId);
                        if (Objects.nonNull(bUserTechGroup) && Objects.nonNull(bUserTechGroup.getTechGroupId())) {
                            userBasicInfoBusinessVo.setTechGroup(userTechGroupIdNameMap.get(bUserTechGroup.getTechGroupId()));
                        }
                        return userBasicInfoBusinessVo;
                    })
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing(UserBasicInfoVo::getNickname))
                    .collect(Collectors.toList());

            com.sf.core.model.bo.CommonResponse<Map<Long, String>> mapCommonResponse = spaceFusionBasicFeignService.nameMapped();
            Map<Long, String> nameMapped = mapCommonResponse.getInfo();

/*            Map<Long, String> deptName = deptService.lambdaQuery().select(BDept::getId, BDept::getDeptInfo).in(BDept::getId, userList.stream().map(UserBasicInfoBusinessVo::getDeptId).collect(Collectors.toSet()))
                    .list().stream().collect(Collectors.toMap(BDept::getId, BDept::getDeptInfo));*/

            // Map<String,BDingClockRecord> clockRecordMap = dingClockRecordService.lambdaQuery()
            //         .between(BDingClockRecord::getWorkDate, reportDTO.getStartDate(), reportDTO.getEndDate()).list().stream().collect(Collectors.toMap(BDingClockRecord::userDayKey,Function.identity()));

            Map<Long, List<SWorkTimeRecord>> userTimeRecordMap = timeRecordList.stream().collect(Collectors.groupingBy(SWorkTimeRecord::getCreateUserId));
            //型号记录映射
            AtomicInteger userAtomic = new AtomicInteger(1);
            userList.forEach(user -> {
                WorkTypeReportVo userReportVo = WorkTypeReportVo.userReport(nameMapped.getOrDefault(user.getDeptId(), "未知-未知"), user, userAtomic.getAndIncrement(), userDeptNamesMap);
                List<SWorkTimeRecord> userRecordList = userTimeRecordMap.get(user.getId());
                if (CollectionUtil.isNotEmpty(userRecordList)) {
                    userRecordList.forEach(timeRecord -> {
                        userReportVo.putTotalInfo(timeRecord, null);
                    });
                    userReportVo.calcWorkTime(styleSortMap);
                }
                workTypeReportVoList.add(userReportVo);
            });
        }
        return CommonResponse.success(workTypeReportVoList);
    }

    private void workTypeGroup(Map<Long, List<WorkTypeVo>> workTypeGroup, Long parentId) {
        List<WorkTypeVo> workTypeDTOList = workTypeGroup.get(parentId);
        if (CollectionUtil.isNotEmpty(workTypeDTOList)) {
            workTypeDTOList.sort(Comparator.comparing(WorkTypeVo::getSort));
            workTypeDTOList.forEach(item -> {
                List<WorkTypeVo> childrenList = workTypeGroup.get(item.getId());
                if (CollectionUtil.isNotEmpty(childrenList)) {
                    childrenList.forEach(subItem -> {
                        subItem.setPath(item.getPath());
                    });
                    item.setChildren(childrenList);
                    workTypeGroup(workTypeGroup, item.getId());
                }
            });
        }
    }


    @ApiOperation(value = "单人工时报表")
    @PostMapping(value = "/userWorkTimeReport")
    @SatPermission(apiDesc = "单人工时报表")
    public CommonResponse<List<WorkUserReportTotalVo>> userWorkTimeReport(@RequestBody @Valid QueryUserWorkReportDTO reportDTO) {

//        List<SUser> userList = userService.lambdaQuery().select(SUser::getId, SUser::getNickname).in(SUser::getId, reportDTO.getUserIds()).orderByAsc(SUser::getNickname).list();

        CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap = spaceFusionBasicFeignService.getBasicInfoAll();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userBasicMap.getInfo();
        // 根据userIdSet从userBasicInfoVoMap获取数据
        List<UserBasicInfoBusinessVo> userList = reportDTO.getUserIds().stream()
                .map(userId -> {
                    UserBasicInfoVo vo = userBasicInfoVoMap.get(userId);
                    UserBasicInfoBusinessVo userBasicInfoBusinessVo = new UserBasicInfoBusinessVo();
                    BeanUtils.copyProperties(vo, userBasicInfoBusinessVo);
                    return userBasicInfoBusinessVo;
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(UserBasicInfoVo::getNickname))
                .collect(Collectors.toList());

        List<WorkUserReportTotalVo> userReportTotalVos = new ArrayList<>();

        if (CollectionUtil.isEmpty(userList)) {
            return CommonResponse.success(userReportTotalVos);
        }
        // 清洗掉异常ID
        reportDTO.setUserIds(userList.stream().map(UserBasicInfoBusinessVo::getId).collect(Collectors.toList()));

        List<LocalDate> dateList = CommonUtil.getDatesBetween(reportDTO.getStartDate(), reportDTO.getEndDate());

        /* 当日已经填报的记录 */
        List<SWorkTimeRecord> timeRecordList = workTimeRecordService.lambdaQuery()
                .in(SWorkTimeRecord::getCreateUserId, reportDTO.getUserIds())
                .between(SWorkTimeRecord::getWorkDate, reportDTO.getStartDate(), reportDTO.getEndDate()).list();
        if (CollectionUtil.isEmpty(timeRecordList)) {
            return CommonResponse.success(userReportTotalVos);
        }
        Map<String, BDingClockRecord> clockRecordMap = dingClockRecordService.lambdaQuery()
                .in(BDingClockRecord::getUserId, reportDTO.getUserIds())
                .between(BDingClockRecord::getWorkDate, reportDTO.getStartDate(), reportDTO.getEndDate()).list().stream().collect(Collectors.toMap(BDingClockRecord::userDayKey, Function.identity()));

        List<BWorkType> workTypeList = workTypeService.lambdaQuery().eq(BWorkType::isDelete, Boolean.FALSE).list();
        appendRemoveWorkType(workTypeList, getRemoveWorkTypeIds(workTypeList, timeRecordList));

        // 表头
        Map<Long, List<WorkTypeVo>> workTypeGroup = workTypeList.stream().map(bWorkType -> bWorkType.transShow(userBasicInfoVoMap)).collect(Collectors.groupingBy(WorkTypeVo::getParentId));

        workTypeGroup(workTypeGroup, SystemGlobalConstant.DEF_PARENT_ID);

        AtomicInteger atomicL1 = new AtomicInteger(1);
        Map<Long, Integer> styleSortMap = new HashMap<>();
        List<String> totalGroupList = new ArrayList<>();

        WorkUserReportVo reportVoLin1 = WorkUserReportVo.headerReport();
        WorkUserReportVo reportVoLin2 = WorkUserReportVo.headerReport();
        WorkUserReportVo reportVoLin3 = WorkUserReportVo.headerReport();

        Map<Long, List<SWorkTimeRecord>> customTimeRecordMap =
                timeRecordList.stream().filter(item -> WorkRecordType.NODE_CUSTOM.equals(item.getRecordType())).collect(Collectors.groupingBy(SWorkTimeRecord::getStyleId));

        // 计算型号的下标
        AtomicInteger styleAtomic = new AtomicInteger(0);
        workTypeGroup.get(SystemGlobalConstant.DEF_PARENT_ID).forEach(workTypeL1 -> {

            // 1级信息,没有子节点的直接过滤掉
            List<WorkTypeVo> workTypeListL2 = workTypeGroup.get(workTypeL1.getId());
            if (CollectionUtil.isNotEmpty(workTypeListL2)) {
                workTypeL1.setName(atomicL1.getAndIncrement() + StrUtil.DOT + workTypeL1.getName());
                totalGroupList.add(workTypeL1.getName() + "合计");
                // 2级信息
                workTypeListL2.forEach(workTypeL2 -> {
                    List<WorkTypeVo> workTypeListL3 = workTypeGroup.get(workTypeL2.getId());
                    if (CollectionUtil.isNotEmpty(workTypeListL3)) {
                        workTypeListL3.forEach(workTypeL3 -> {
                            // 添加虚拟三级
                            if (customTimeRecordMap.containsKey(workTypeL3)) {
                                // 没有3级节点，追加空数据
                                reportVoLin3.addEmptyData();
                                reportVoLin2.addData(workTypeL2.getName());
                                reportVoLin1.addData(workTypeL1.getName());
                                styleSortMap.put(workTypeL2.getId(), styleAtomic.getAndIncrement());
                            } else {
                                // 3级信息
                                reportVoLin3.addData(workTypeL3.getName());
                                reportVoLin2.addData(workTypeL2.getName());
                                reportVoLin1.addData(workTypeL1.getName());
                                styleSortMap.put(workTypeL3.getId(), styleAtomic.getAndIncrement());
                            }
                        });
                    } else {
                        // 没有3级节点，追加空数据
                        reportVoLin3.addEmptyData();
                        reportVoLin2.addData(workTypeL2.getName());
                        reportVoLin1.addData(workTypeL1.getName());
                        styleSortMap.put(workTypeL2.getId(), styleAtomic.getAndIncrement());
                    }
                });
            }
        });

        userList.forEach(user -> {
            WorkUserReportTotalVo userReportTotalVo = new WorkUserReportTotalVo(user.getNickname());
            // 按人
            List<SWorkTimeRecord> userRcordList = timeRecordList.stream().filter(item -> item.getCreateUserId().equals(user.getId())).collect(Collectors.toList());

            WorkUserReportVo userReportVoLin1 = reportVoLin1.copyHeaderReport(user.getNickname());
            WorkUserReportVo userReportVoLin2 = reportVoLin2.copyHeaderReport(user.getNickname());
            WorkUserReportVo userReportVoLin3 = reportVoLin3.copyHeaderReport(user.getNickname());

            userReportTotalVo.getReportVos().add(userReportVoLin1);
            userReportTotalVo.getReportVos().add(userReportVoLin2);
            userReportTotalVo.getReportVos().add(userReportVoLin3);

            Map<LocalDate, List<SWorkTimeRecord>> userTimeRecordMap = userRcordList.stream().collect(Collectors.groupingBy(SWorkTimeRecord::getWorkDate));

            // 行号
            AtomicInteger lineAtomic = new AtomicInteger(1);

            // 按天拆分
            dateList.forEach(workDate -> {
                WorkUserReportVo dayReportVo = WorkUserReportVo.userReport(LocalDateTimeUtil.format(workDate, DatePattern.PURE_DATE_PATTERN), lineAtomic.getAndIncrement());
                List<SWorkTimeRecord> userRecordList = userTimeRecordMap.get(workDate);
                if (CollectionUtil.isNotEmpty(userRecordList)) {
                    userRecordList.forEach(timeRecord -> {
                        dayReportVo.putTotalInfo(timeRecord);
                    });
                    String userDayKey = String.format("%s_%s", user.getId(), LocalDateTimeUtil.format(workDate, DatePattern.PURE_DATE_PATTERN));
                    dayReportVo.calcWorkTime(styleSortMap, clockRecordMap.get(userDayKey));
                } else {
                    reportVoLin3.addLineEmptyData(dayReportVo);
                }
                userReportTotalVo.getReportVos().add(dayReportVo);
            });
            userReportTotalVo.calcTotal();
            userReportTotalVos.add(userReportTotalVo);
        });
        return CommonResponse.success(userReportTotalVos);
    }

    @PostMapping(value = "/testTime")
    @SatPermission(apiDesc = "testTime")
    public CommonResponse<?> testTime(@RequestBody @Valid CalcTimeDto timeDto) {
        LocalDateTime localDateTime = CommonUtil.calcTime(timeDto.getDateTime(), timeDto.getCalcHour(), timeDto.getHolidayCfg(), timeDto.isPlus());
        return CommonResponse.success(localDateTime);
    }

    @ApiOperation(value = "wbs进度统计报表")
    @PostMapping(value = "/wbsProgressReport")
    @SatPermission(apiDesc = "wbs进度统计报表")
    public CommonResponse<List<WorkWbsNodeReportVo>> wbsProgressReport(@RequestBody @Valid QueryReportDTO reportDTO) {
        List<WorkWbsNodeReportVo> workWbsNodeReportVos = new ArrayList<>();
        // 获取所有的主流程  !!!!!!!!    根据型号查所有流程
        QueryWbsProgressProcessDTO queryWbsProgressProcessDTO = new QueryWbsProgressProcessDTO();
        queryWbsProgressProcessDTO.setStyleId(reportDTO.getStyleId());
        List<BProcess> processList = processService.getWbsProgressProcess(queryWbsProgressProcessDTO);
        if (CollectionUtil.isEmpty(processList)) {
            return CommonResponse.success();
        }
        // 获取根据型号查到的所有流程的id
        List<Long> processIdList = processList.stream().map(BProcess::getId).collect(Collectors.toList());
        // 查询所有wbs的节点数据
        List<BProcessNode> processNodeMainList = processNodeService.getShowWbsNode(processIdList);
        Map<Long, List<BProcessNode>> processNodeGroupMap = processNodeMainList.stream().collect(Collectors.groupingBy(BProcessNode::getProcessId));
        // 子流程节点先暂存，等后续一起解析 techGroup
        //查找关联子流程
        List<Long> subProcessList = null;
        // 转换成主流程节点id对应子流程id的Map
        Map<Long,Long> processNodeJoinProcessIdMap = new HashMap<>();
        // 获取所有流程的卡片对应的子流程关联信息
        List<RNodeJoin> subProcessNodeJoinList = nodeJoinService.lambdaQuery().eq(RNodeJoin::getJoinType, NodeJoinType.JOIN_PROCESS).in(RNodeJoin::getProcessId, processIdList).list();
        if(CollectionUtil.isNotEmpty(subProcessNodeJoinList)){
            subProcessList = subProcessNodeJoinList.stream().map(RNodeJoin::getTarNodeId).collect(Collectors.toList());
            // 转换成主流程节点id对应子流程id的Map
            processNodeJoinProcessIdMap.putAll(subProcessNodeJoinList.stream().collect(Collectors.toMap(RNodeJoin::getNodeId, RNodeJoin::getTarNodeId)));
            // 节点对应子流程processId赋值
            if(CollectionUtil.isNotEmpty(processNodeMainList)){
                processNodeMainList.forEach(processNode -> {
                    processNode.setJoinProcessId(processNodeJoinProcessIdMap.get(processNode.getId()));
                });
            }
        }
        // 子流程Map
        Map<Long, List<BProcessNode>> childProcessNodeGroupMap = new HashMap<>();
        List<BProcessNode> subProcessNodeList = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(subProcessList)) {
            // 查询所有子流程节点
            subProcessNodeList = processNodeService.getShowWbsNode(subProcessList);
            subProcessNodeList.stream().collect(Collectors.groupingBy(BProcessNode::getProcessId)).forEach((processId, processNodeList) -> {
                childProcessNodeGroupMap.put(processId, processNodeList);
            });
        }
        // 一次性获取所有节点（主+子）涉及的专业组，构建 id->name Map，避免重复查库
        Set<Long> wbsTechGroupIds = Stream.concat(processNodeMainList.stream(), subProcessNodeList.stream())
                .map(BProcessNode::getTechGroupId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> wbsTechGroupIdNameMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(wbsTechGroupIds)) {
            wbsTechGroupIdNameMap.putAll(techGroupService.lambdaQuery()
                    .select(BTechGroup::getId, BTechGroup::getTechGroup)
                    .in(BTechGroup::getId, wbsTechGroupIds)
                    .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                    .list().stream().collect(Collectors.toMap(BTechGroup::getId, BTechGroup::getTechGroup)));
        }
        // 预先将 techGroupId 对应的 techGroup 名称回填到节点上，供后续 VO 构建直接使用
        Stream.concat(processNodeMainList.stream(), subProcessNodeList.stream()).forEach(node -> {
            if (Objects.nonNull(node.getTechGroupId())) {
                node.setTechGroup(wbsTechGroupIdNameMap.getOrDefault(node.getTechGroupId(), node.getTechGroup()));
            }
        });
        //第1层：先按分系统聚合
        AtomicInteger atomicL1 = new AtomicInteger();
        processList.stream().collect(Collectors.groupingBy(BProcess::getSystemGroup)).forEach((systemGroup, processGruopList) -> {
            WorkWbsNodeReportVo reportVoL1 = new WorkWbsNodeReportVo(atomicL1.incrementAndGet());
            //第2层：主流程
            AtomicInteger atomicL2 = new AtomicInteger();
            processGruopList.stream().sorted(Comparator.comparing(BProcess::getName)).forEach(process -> {
                WorkWbsNodeReportVo reportVoL2 = new WorkWbsNodeReportVo(reportVoL1.appendSeqNo(atomicL2.incrementAndGet()), process.getName());
                //第3层：流程节点
                AtomicInteger atomicL3 = new AtomicInteger();
                try {
                    processNodeGroupMap.getOrDefault(process.getId(), new ArrayList<>()).stream().sorted(Comparator.comparing(BProcessNode::getScheduledStartTime)).forEach(processNode -> {
                        WorkWbsNodeReportVo reportVoL3 = new WorkWbsNodeReportVo(reportVoL2.appendSeqNo(atomicL3.incrementAndGet()), processNode);
                        //查看是否含有子流程，如果有就把子流程的卡片放在当前卡片下面
                        if (ObjectUtil.isNotNull(processNode.getJoinProcessId())) {
                            AtomicInteger atomicL4 = new AtomicInteger();
                            childProcessNodeGroupMap.getOrDefault(processNode.getJoinProcessId(), new ArrayList<>()).stream().sorted(Comparator.comparing(BProcessNode::getScheduledStartTime)).forEach(processSubNode -> {
                                WorkWbsNodeReportVo reportVoL4 = new WorkWbsNodeReportVo(reportVoL3.appendSeqNo(atomicL4.incrementAndGet()), processSubNode);
                                //查看是否含有子流程
                                reportVoL3.appendChildren(reportVoL4);
                            });
                            reportVoL3.calcChildren();
                        }
                        reportVoL2.appendChildren(reportVoL3);
                    });
                    reportVoL2.calcChildren();
                    reportVoL1.appendChildren(reportVoL2);
                } catch (Exception e) {
                    log.info("11111111111", e);
                }
            });
            reportVoL1.getChildren().removeIf(item -> CollectionUtil.isEmpty(item.getChildren()));
            reportVoL1.calcChildren();
            reportVoL1.setTaskName(systemGroup);
            workWbsNodeReportVos.add(reportVoL1);
        });
        workWbsNodeReportVos.removeIf(item -> CollectionUtil.isEmpty(item.getChildren()));
        return CommonResponse.success(workWbsNodeReportVos);
    }


}
