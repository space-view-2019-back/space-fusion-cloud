package com.wfms.lifecycle;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.net.URLEncodeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.dingtalk.api.response.OapiAttendanceListResponse;
import com.dingtalk.api.response.OapiProcessinstanceGetResponse;
import com.dingtalk.api.response.OapiV2DepartmentListsubResponse;
import com.dingtalk.api.response.OapiV2UserListResponse;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.DingCardTypeEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.taobao.api.ApiException;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.entity.*;
import com.wfms.enums.HolidayType;
import com.wfms.enums.ProcessNodeTypeEnum;
import com.wfms.enums.ProcessTechGroupTypeEnum;
import com.wfms.properties.QxProperties;
import com.wfms.service.*;
import com.wfms.service.feign.SpaceFusionBasicFeignService;
import com.wfms.util.CacheUtil;
import com.wfms.util.DingDingUtil;
import com.wfms.util.JacksonUtil;
import com.wfms.vo.WorkInputNotifyVO;
import com.wfms.vo.work.UserUnWriteWorkRecordVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.math.BigDecimal;


@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {



    @Autowired
    private IBDateService dateService;

    @Autowired
    private IBProcessNodeService processNodeService;

    @Autowired
    private IBProcessService processService;

    @Autowired
    private IBDingClockRecordService dingClockRecordService;

    @Autowired
    private IBDingAttendanceRecordService dingAttendanceRecordService;

    @Autowired
    private IBDingAttendanceExceptionService dingAttendanceExceptionService;

    @Autowired
    private ISDingAttendanceDailySummaryService dingAttendanceDailySummaryService;

    @Autowired
    private IBDingLeaveOriginRecordService dingLeaveOriginRecordService;

    @Autowired
    private QxProperties qxProperties;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    public IRocketMQService rocketMQService;
    @Autowired
    private DingDingUtil dingDingUtil;

    @Override
    public void run(ApplicationArguments args) throws ApiException {
//        DingDingUtil.dingUtil.getUserId("18998919813");
        cacheWorkDate();
//        initDingClockRecord("2024-07-21");
        syncDingApprovalDataJob();
//        syncDingClockRecord(LocalDate.now(),null);
//        initUserSelect();
//        workInputNotify();
//        autoSyncDingUser();
    }

    private void cacheWorkDate() {
        log.info("初始化工作周期--开始");
        CacheUtil.instance.setDateCacheMap(dateService.list().stream().collect(Collectors.toMap(BDate::getDate, Function.identity())));
        log.info("初始化工作周期--完成");
    }

/*    private void initUserSelect() {
        log.info("初始化用户基础信息");
        CacheUtil.instance.getUserGroupList().clear();
        List<SUser> userList = userService.lambdaQuery().select(SUser::getDeptId, SUser::getMobile, SUser::getId, SUser::getDingId, SUser::getNickname).list();
        initUserDingId(userList);
    }*/

    private void initUserDingId(List<SUser> userList) {
        userList.stream().filter(item -> StrUtil.isNotEmpty(item.getDingId())).forEach(sUser -> {
            CacheUtil.instance.getUserDingIdMap().put(sUser.getId(), sUser.getDingId());
            CacheUtil.instance.getUserNameMap().put(sUser.getId(), sUser.getNickname());
        });
    }

/*    private void fixNodeBug() {
        List<BProcessNode> processNodeList = processNodeService.lambdaQuery().isNotNull(BProcessNode::getHandleUserId).list();
        Map<Long, BProcess> processMap = processService.lambdaQuery().in(BProcess::getId, processNodeList.stream().map(item -> item.getProcessId()).collect(Collectors.toSet())).list().stream().collect(Collectors.toMap(BProcess::getId, e -> e));
        Map<Long, SUser> allUser = userController.getAllUser().getInfo();
        processNodeList.forEach(processNode -> {
            if (processNode.getNodeStatus().equals(ProcessNodeTypeEnum.QUALITY)) {
                processNode.setTechGroupType(ProcessTechGroupTypeEnum.TRIANGLE);
            } else {
                BProcess bProcess = processMap.get(processNode.getProcessId());
                if (allUser.get(processNode.getHandleUserId()).getTechGroup().contains("," + bProcess.getTechGroup())) {
                    processNode.setTechGroupType(ProcessTechGroupTypeEnum.STAR);
                } else {
                    processNode.setTechGroupType(ProcessTechGroupTypeEnum.SQUARE);
                }
            }
        });
        processNodeService.updateBatchById(processNodeList);
    }*/

    private void initWorkDate(String dateTime) {
        LocalDate localDate = LocalDateTimeUtil.parseDate(dateTime, DatePattern.NORM_DATE_PATTERN);
        int year = localDate.getYear();
        while (localDate.getYear() == year) {
            initWorkDate(localDate);
            localDate = localDate.plusMonths(1);
        }
    }

    private void initDingClockRecord(String dateTime) {
        LocalDate localDate = LocalDateTimeUtil.parseDate(dateTime, DatePattern.NORM_DATE_PATTERN);
        LocalDate now = LocalDate.now();
        while (!localDate.equals(now)) {
            syncDingClockRecord(localDate, null);
            localDate = localDate.plusDays(1);
        }
    }

    private void initWorkDate(LocalDate localDate) {
        List<BDate> dateList = new ArrayList<>();
        String retJson = HttpUtil.get("https://apis.tianapi.com/jiejiari/index?key=b858fd4a916b7b6dabc5f93a61e40a7a&type=2&date=" + LocalDateTimeUtil.formatNormal(localDate));
        JSONArray jsonArray = JSON.parseObject(retJson).getJSONObject("result").getJSONArray("list");
        for (int index = 0; index < jsonArray.size(); index++) {
            JSONObject jsonObject = jsonArray.getJSONObject(index);
            BDate addDate = new BDate();
            addDate.setDate(LocalDateTimeUtil.parseDate(jsonObject.getString("date"), DatePattern.NORM_DATE_PATTERN));
            addDate.setName(jsonObject.getString("name"));
            addDate.setInfo(jsonObject.getString("info"));
            addDate.setIsNotWork(jsonObject.getInteger("isnotwork"));
            addDate.setCnWeekDay(jsonObject.getString("cnweekday"));
            addDate.setDayCode(HolidayType.getEnumByType(jsonObject.getInteger("daycode")));
            dateList.add(addDate);
        }
        dateService.saveBatch(dateList);
    }

/*
    @Scheduled(cron = "0 30 09 * * ?")
    private void autoSyncDingUser() {
        log.info("开始同步钉钉用户");
        List<SUser> allUserList = userService.list();
        Set<String> userMobileSet = allUserList.stream().map(item -> item.getMobile()).collect(Collectors.toSet());
        Map<String, Long> userNameMap = allUserList.stream().collect(Collectors.toMap(SUser::getNickname, SUser::getId));
        List<SUser> batchAddUser = new ArrayList<>();
        try {
            List<OapiV2DepartmentListsubResponse.DeptBaseResponse> deptBaseResponseList = DingDingUtil.dingUtil.departmentListSub();
            deptBaseResponseList.stream().filter(item -> !item.getName().equals("党政工团")).forEach(deptInfo -> {
                try {
                    log.info("查询{}#{}部门 用户", deptInfo.getName(), deptInfo.getDeptId());
                    List<OapiV2UserListResponse.ListUserResponse> userResponseList = DingDingUtil.dingUtil.getUserList(deptInfo.getDeptId());
                    addDingUser(userResponseList, deptInfo.getDeptId(), userMobileSet, batchAddUser, userNameMap);
                    initSubDept(deptInfo.getDeptId(), userMobileSet, batchAddUser, userNameMap);
                } catch (ApiException e) {
                    log.error("查询 {} 部门列表失败》》", deptInfo.getName(), e);
                }
            });
            if (CollectionUtil.isNotEmpty(batchAddUser)) {
                batchAddUser.forEach(addUser -> {
                    addUser.setDeptId(SystemGlobalConstant.DEF_PARENT_ID);
                });
                userService.saveBatch(batchAddUser);
                log.info("用户同步完毕，共计添加{}人", batchAddUser.size());
            }
        } catch (Exception e) {
            log.error("查询部门列表失败》》", e);
        }
        initUserSelect();
    }
*/

/*    private void initSubDept(Long deptId, Set<String> userMobileSet, List<SUser> batchAddUser, Map<String, Long> userNameMap) throws ApiException {
        List<Long> deptBaseResponseList = DingDingUtil.dingUtil.departmentListSubLevel(deptId);
        log.info("查询 {}子部门 {} ", deptId, deptBaseResponseList);
        if (CollectionUtil.isNotEmpty(deptBaseResponseList)) {
            deptBaseResponseList.forEach(subDeptId -> {
                try {
                    String deptInfo = DingDingUtil.dingUtil.getDeptInfo(subDeptId);
                    log.info("查询 {}#{}子部门下的用户", deptInfo, subDeptId);
                    List<OapiV2UserListResponse.ListUserResponse> userResponseList = DingDingUtil.dingUtil.getUserList(subDeptId);
                    addDingUser(userResponseList, subDeptId, userMobileSet, batchAddUser, userNameMap);
                    initSubDept(subDeptId, userMobileSet, batchAddUser, userNameMap);
                } catch (ApiException e) {
                    log.error("查询 {} 部门列表失败》》", subDeptId, e);
                }
            });
        }
    }*/

/*    private void addDingUser(List<OapiV2UserListResponse.ListUserResponse> userResponseList, Long deptId, Set<String> userMobileSet, List<SUser> batchAddUser, Map<String, Long> userNameMap) {
        if (CollectionUtil.isNotEmpty(userResponseList)) {
            userResponseList.forEach(userInfo -> {
                SUser addUser = new SUser(userInfo.getName(), userInfo.getAvatar(), userInfo.getMobile(), userInfo.getTitle(), userInfo.getUserid());
                addUser.setId(userNameMap.get(addUser.getNickname()));
                //校验用户是否存在组织调整
                if (ObjectUtil.isNull(addUser.getId())) {
                    batchAddUser.add(addUser);
                } else {
                    log.info("更新用户 {} 的基础信息 {}", addUser.getNickname(), userInfo.getMobile());
                    userService.lambdaUpdate()
                            .eq(SUser::getId, addUser.getId())
                            .set(SUser::getMobile, userInfo.getMobile())
                            .update();
                }
            });
        }
    }*/

    private String workTimeCardTemplateId = "568807e7-d5c4-400b-8935-29a642c2e437.schema";

    private String yesterdayWorkTimeCardTemplateId = "25fb0374-d2a2-43a3-883d-fe2b4d4994eb.schema";

    /**
     * 每日早上8点半定时推送昨天未填写工作时报的同学
     */
    @Scheduled(cron = "0 30 8 * * ?")
    public void workInputNotify() {
        LocalDateTime now = LocalDateTime.now();

        BDate bDate = CacheUtil.instance.getDateCacheMap().get(now.toLocalDate());
        HolidayType holidayType = bDate.getDayCode();
        if(HolidayType.HOLIDAY.equals(holidayType)
                || HolidayType.WEEK_END.equals(holidayType)  ){
            log.info("节假日和双休日，不进行公式填表推送，早上8点半");
            return;
        }

        //获取前一天（非节假日或周末）
        LocalDate yesterdayLocal = now.toLocalDate().minusDays(1);
        while(isNonWorkingDay(yesterdayLocal)){
            yesterdayLocal = yesterdayLocal.minusDays(1);
        }
        final LocalDate yesterdayLocalFinal = yesterdayLocal;
        List<UserUnWriteWorkRecordVO> userList = processNodeService.unWriteWorkRecordUser(yesterdayLocal);
        userList.forEach(user -> {
            // 格式化yesterdayLocalFinal为年月日
            String title = String.format("您于%s还未填报工时，请按时填写！节点是%s 。", yesterdayLocalFinal.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日")), user.getNodeNames());
            try {
                DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeNotify(SystemCodeEnum.DIGITAL_BOARD,title, Arrays.asList(user.getId()),0L, DingCardRedirectEnum.DIGITAL_BOARD);
                rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);
            } catch (Exception e) {
                log.error("【{}】 的工作时报填写调用推送MQ失败", user.getId());
            }
        });
    }

    /**
     * 每日下午5：30定时推送给未填写工作时报的同学
     */
    @Scheduled(cron = "0 30 17 * * ?")
    public void workInputNotifyToday() {
        LocalDateTime now = LocalDateTime.now();
        //判断当前时间是属于工作日还是节假日
        BDate bDate = CacheUtil.instance.getDateCacheMap().get(now.toLocalDate());
        HolidayType holidayType = bDate.getDayCode();
        if(HolidayType.HOLIDAY.equals(holidayType)
                || HolidayType.WEEK_END.equals(holidayType)  ){
            log.info("节假日和双休日，不进行公式填表推送");
            return;
        }

        List<UserUnWriteWorkRecordVO> userList = processNodeService.unWriteWorkRecordUser(now.toLocalDate());
        userList.forEach(user -> {
            String title = String.format("您今日还未填报工时，请按时填写！节点是%s 。", user.getNodeNames());
            try {
                DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeNotify(SystemCodeEnum.DIGITAL_BOARD,title, Arrays.asList(user.getId()),0L, DingCardRedirectEnum.DIGITAL_BOARD);
                rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);
            } catch (Exception e) {
                log.error("【{}】 的工作时报填写调用推送MQ失败", user.getId());
            }
        });
    }

    private boolean isNonWorkingDay(LocalDate checkTime) {
        List<HolidayType> holidayTypeList = Arrays.asList(HolidayType.HOLIDAY, HolidayType.WEEK_END);
        // 是否工作日按设定的来判断
        BDate bDate = CacheUtil.instance.getDateCacheMap().get(checkTime);
        if (holidayTypeList.contains(bDate.getDayCode())) {
            return true;
        }
        return false;
    }

    public static void main(String[] args) {
        System.out.println(URLEncodeUtil.encode("http://10.67.206.152:3000/#/phone/documentManage?processId=1895786544927055873&authCode=71361712732ED455F827CCA23959AC9921D24FB915774A28161E01CF76D2562235520598473D1A9F81FF4173530A32D4D2051723D6BB4386E335F8F0330778D18CDDF39DFADB2C4091946347AA3609D23C76F8956D8C9C9C82304F27CCEDADF7"));
    }

    /**
     * 打卡同步策略：
     * 上班 8:00-9:40  5分钟同步一次
     * 下班 A: 17:30-次日 20:30  5分钟同步一次(高峰)
     * B: 20:30-次日 07:50  20分钟同步一次（加班）
     * 补卡：每天晚上10:12点同步前一天的补卡数据
     */
    private AtomicInteger dingJobAtomic = new AtomicInteger();

    @Scheduled(cron = "0 0/5 * * * ?")
    public void syncDingClockRecordJob() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate nowDate = now.toLocalDate();
        Integer hourInfo = Integer.parseInt(LocalDateTimeUtil.format(now, "HHmm"));
        if ((hourInfo > 800 && hourInfo < 940)
                || (hourInfo > 1730 && hourInfo < 2030)) {
            log.info("同步#【上+下】班");
            syncDingClockRecord(nowDate, null);
        } else if (hourInfo > 2030 || hourInfo < 750) {
            if (dingJobAtomic.incrementAndGet() == 4) {
                dingJobAtomic.set(0);
                if (hourInfo < 750) {
                    nowDate = nowDate.plusDays(1);
                }
                log.info("同步#下班【加班】");
                syncDingClockRecord(nowDate, null);
            }
        }
    }

    /**
     * 每晚上10点12分同步一次
     */
    @Scheduled(cron = "0 12 22 * * ?")
    public void syncFixDingClockRecordJob() {
        LocalDate checkDate = LocalDate.now().plusDays(1);
        dingClockRecordService.lambdaQuery()
                .select(BDingClockRecord::getUserId, BDingClockRecord::getWorkDate).le(BDingClockRecord::getWorkDate, checkDate)
                .list().stream().collect(Collectors.groupingBy(BDingClockRecord::getWorkDate)).forEach((workDate, dingRecordList) -> {
                    log.info("同步#补卡【{}】", LocalDateTimeUtil.formatNormal(workDate));
                    syncDingClockRecord(workDate, dingRecordList.stream().map(BDingClockRecord::getUserId).collect(Collectors.toList()));
                });
    }

    /**
     * 上班打卡 ,需要考虑
     * 1.加班
     * 2.多次打卡的情况
     * 3.还要考虑到补卡的("sourceType": "APPROVE",)
     *
     * @date: 具体某天的打卡情况
     * @userIds: 特殊查询的用户ID，不传查所有
     */

    public void syncDingClockRecord(LocalDate date, List<Long> userIds) {
        String logKey = LocalDateTimeUtil.formatNormal(date);

        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        List<UserBasicInfoVo> userList = new ArrayList<>();
        if(CollectionUtil.isNotEmpty(userIds)){
            // 从userBasicInfoVoMap筛选出userIds的信息List
            userList = userIds.stream().map(userId -> userBasicInfoVoMap.get(userId)).collect(Collectors.toList());
        } else {
            userList = userBasicInfoVoMap.values().stream().collect(Collectors.toList());
        }
        Map<String, Long> dingIdMap = userList.stream().collect(Collectors.toMap(UserBasicInfoVo::getDingId, UserBasicInfoVo::getId));
        //把当天所有人的打卡记录拿下来
        Map<String, BDingClockRecord> dingClockRecordMap = dingClockRecordService.lambdaQuery().eq(BDingClockRecord::getWorkDate, date).list().stream().collect(Collectors.toMap(BDingClockRecord::getDingId, Function.identity()));
        LocalDateTime now = LocalDateTime.now();
        List<BDingClockRecord> updateClockList = new ArrayList<>(), addClockList = new ArrayList<>();
        CollectionUtil.split(userList, 15).forEach(queryUserList -> {
            List<String> queryDingList = queryUserList.stream().map(UserBasicInfoVo::getDingId).collect(Collectors.toList());
            try {
                List<OapiAttendanceListResponse.Recordresult> recordresultList = DingDingUtil.dingUtil.attendanceList(queryDingList, date);
                /* 过滤掉未打开的情况 */
                recordresultList.stream().filter(item -> !"NotSigned".equals(item.getLocationResult())).collect(Collectors.groupingBy(OapiAttendanceListResponse.Recordresult::getUserId)).forEach((dingId, dingRecordList) -> {
                    Map<String, OapiAttendanceListResponse.Recordresult> recordresultMap = dingRecordList.stream().collect(Collectors.toMap(OapiAttendanceListResponse.Recordresult::getCheckType, Function.identity()));
                    BDingClockRecord dingClockRecord = dingClockRecordMap.getOrDefault(dingId, new BDingClockRecord());
                    boolean isAdd = ObjectUtil.isNull(dingClockRecord.getId());
                    //新增
                    if (isAdd) {
                        OapiAttendanceListResponse.Recordresult recordresult = dingRecordList.get(0);
                        dingClockRecord.setDingId(recordresult.getUserId());
                        dingClockRecord.setUserId(dingIdMap.get(dingClockRecord.getDingId()));
                        dingClockRecord.setWorkDate(date);
                        dingClockRecord.setCreateTime(now);
                        addClockList.add(dingClockRecord);
                    } else {
                        /* 这里频繁更新，是为了兼容到多次打卡的情况 */
                        updateClockList.add(dingClockRecord);
                    }
                    /* OnDuty：上班 * OffDuty：下班 */
                    OapiAttendanceListResponse.Recordresult onDutyResult = recordresultMap.get("OnDuty"), offDutyResult = recordresultMap.get("OffDuty");
                    dingClockRecord.setUpdateTime(now);
                    if (ObjectUtil.isNotNull(onDutyResult)) {
                        dingClockRecord.setOnWorkTime(DateUtil.toLocalDateTime(onDutyResult.getUserCheckTime()));
                    }
                    if (ObjectUtil.isNotNull(offDutyResult)) {
                        dingClockRecord.setOffWorkTime(DateUtil.toLocalDateTime(offDutyResult.getUserCheckTime()));
                    }
                    if (ObjectUtil.isNotNull(onDutyResult) && ObjectUtil.isNotNull(offDutyResult)) {
//                        long betHour = LocalDateTimeUtil.between(dingClockRecord.getOnWorkTime(), dingClockRecord.getOffWorkTime(), ChronoUnit.HOURS);
//                        if (dingClockRecord.decrOneHour()) {
//                            betHour -= 1;
//                        }
//                        dingClockRecord.setWorkTime((int) betHour);
                        // 按分钟算，因为在流程节点填写分钟的话需要精确，所以直接改成分钟
                        long betMinutes = LocalDateTimeUtil.between(dingClockRecord.getOnWorkTime(), dingClockRecord.getOffWorkTime(), ChronoUnit.MINUTES);
                        if (dingClockRecord.decrOneHour()) {
                            // 减去1小时
                            betMinutes -= 60;
                        }
                        dingClockRecord.setWorkTime((int) betMinutes);
                    }
                });
            } catch (Exception e) {
                log.error(logKey + " 钉钉打卡获取失败：", e);
            }
        });
        log.info("{} 新增打卡记录{}条", logKey, addClockList.size());
        dingClockRecordService.saveBatch(addClockList);
        log.info("{} 补全打卡记录{}条", logKey, updateClockList.size());
        dingClockRecordService.updateBatchById(updateClockList);
    }

    // ========================================
    // 新增：钉钉考勤系统定时任务
    // ========================================
    
    /**
     * 审批流程代码配置（需要根据实际的钉钉审批模板配置）
     * 请在钉钉管理后台查看对应的审批模板代码
     */
    private static final String PROCESS_CODE_LEAVE = "PROC-1F57D535-0406-4743-8718-41E5759089A7";        // 请假审批
    private static final String PROCESS_CODE_BUSINESS_TRIP = "PROC-0B22080F-6C03-4835-8B48-2A5EEB93B67E"; // 出差审批
    private static final String PROCESS_CODE_FIELD_WORK = "PROC-B44D3E42-B19B-4A38-905C-7F0368ADEDD7";   // 外勤审批（公出）
    private static final String PROCESS_CODE_OVERTIME = "PROC-F297D4B4-1983-44A3-BF36-CC684F15ECC7";  // 加班审批
    
    /**
     * 同步钉钉审批数据
     * 每天凌晨00:30执行，同步前一天的审批数据
     */
    @Scheduled(cron = "0 30 0 * * ?")
    public void syncDingApprovalDataJob() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
/*        LocalDate start = LocalDate.of(2025,1,1);
        LocalDate end = LocalDate.of(2025,12,31);*/
        log.info("【新考勤】开始同步审批数据 - {}", yesterday);

        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        // 转换成dingId UserBasicInfoVo map,过滤掉dingId是null的
        Map<String, UserBasicInfoVo> dingIdUserBasicInfoVoMap = userBasicInfoVoMap.values().stream().filter(item -> ObjectUtil.isNotNull(item.getDingUnionId())).collect(Collectors.toMap(UserBasicInfoVo::getDingUnionId, item -> item));

        
        // 同步各类审批数据
        //循环每一天
/*        for (LocalDate date = start; date.isBefore(end); date = date.plusDays(1)) {
            syncLeaveApproval(date, dingIdUserBasicInfoVoMap);
        }*/
        syncLeaveApproval(yesterday, dingIdUserBasicInfoVoMap);
        syncBusinessTripApproval(yesterday, dingIdUserBasicInfoVoMap);
        syncFieldWorkApproval(yesterday, dingIdUserBasicInfoVoMap);
        syncOvertimeApproval(yesterday, dingIdUserBasicInfoVoMap);
        
        log.info("【新考勤】审批数据同步完成 - {}", yesterday);
    }

    /**
     * 同步钉钉打卡记录到新表
     * 每5分钟执行一次（上班时间和下班时间频繁同步）
     */
    @Scheduled(cron = "0 0/5 * * * ?")
    public void syncNewDingAttendanceRecordJob() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate nowDate = now.toLocalDate();
        Integer hourInfo = Integer.parseInt(LocalDateTimeUtil.format(now, "HHmm"));

        // 上班高峰期：8:00-9:40，下班高峰期：17:30-20:30
        if ((hourInfo >= 800 && hourInfo <= 940) || (hourInfo >= 1730 && hourInfo <= 2030)) {
            log.info("【新考勤】同步打卡记录 - {}", nowDate);
            syncNewDingAttendanceRecord(nowDate, null);
        }
        // 加班时段：20:30-次日07:50，每20分钟同步一次
        else if (hourInfo > 2030 || hourInfo < 750) {
            if (dingJobAtomic.get() % 4 == 0) {
                if (hourInfo < 750) {
                    nowDate = nowDate.minusDays(1);
                }
                log.info("【新考勤】同步加班打卡记录 - {}", nowDate);
                syncNewDingAttendanceRecord(nowDate, null);
            }
        }
    }

    /**
     * 每晚22:30同步补卡数据
     * 优化方案：同步本月和上月最后7天所有已有打卡记录的日期，这样可以捕获到任何时候的补卡
     * 场景说明：
     * 1. 员工1号缺卡，月末才补卡 -> 能捕获（查询本月所有日期）
     * 2. 员工上月末缺卡，本月初才补卡 -> 能捕获（查询上月最后7天）
     */
    @Scheduled(cron = "0 30 22 * * ?")
    public void syncNewDingMakeupRecordJob() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1); // 本月1号
        LocalDate searchStart = monthStart.minusDays(7); // 上月最后7天也同步一下
        
        log.info("【新考勤】开始同步补卡数据，日期范围：{} 至 {}", searchStart, today);
        
        try {
            // 查询本月和上月最后7天所有已有打卡记录的日期（去重）
            List<LocalDate> existingDates = dingAttendanceRecordService.lambdaQuery()
                .select(BDingAttendanceRecord::getWorkDate)
                .ge(BDingAttendanceRecord::getWorkDate, searchStart)
                .le(BDingAttendanceRecord::getWorkDate, today)
                .list()
                .stream()
                .map(BDingAttendanceRecord::getWorkDate)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
            
            if (CollectionUtil.isEmpty(existingDates)) {
                log.info("【新考勤】暂无需要同步的打卡记录");
                return;
            }
            
            log.info("【新考勤】共有 {} 个日期需要同步补卡数据", existingDates.size());
            
            // 重新同步这些日期的打卡数据（可能包含新的补卡）
            for (LocalDate workDate : existingDates) {
                log.info("【新考勤】同步补卡记录 - {}", workDate);
                syncNewDingAttendanceRecord(workDate, null);
                
                // 同步完补卡后，重新计算该日期的考勤汇总
                try {
                    calculateDailySummaryForDate(workDate);
                    log.info("【新考勤】重新计算考勤汇总 - {}", workDate);
                } catch (Exception e) {
                    log.error("【新考勤】计算考勤汇总失败 - {}", workDate, e);
                }
            }
            
            log.info("【新考勤】补卡数据同步完成");
            
        } catch (Exception e) {
            log.error("【新考勤】同步补卡数据失败", e);
        }
    }

    /**
     * 同步钉钉打卡记录到新的考勤表
     * @param date 工作日期
     * @param userIds 指定用户ID列表，为空则同步所有用户
     */
    public void syncNewDingAttendanceRecord(LocalDate date, List<Long> userIds) {
        String logKey = LocalDateTimeUtil.formatNormal(date);
        LocalDateTime now = LocalDateTime.now();
        
        try {
            // 1. 获取用户信息
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            List<UserBasicInfoVo> userList = new ArrayList<>();
            if (CollectionUtil.isNotEmpty(userIds)) {
                userList = userIds.stream()
                    .map(userBasicInfoVoMap::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            } else {
                userList = new ArrayList<>(userBasicInfoVoMap.values());
            }
            
            if (CollectionUtil.isEmpty(userList)) {
                log.warn("{} 无可同步的用户", logKey);
                return;
            }
            
            Map<String, Long> dingIdMap = userList.stream()
                .collect(Collectors.toMap(UserBasicInfoVo::getDingId, UserBasicInfoVo::getId));
            
            // 2. 获取当天已有的打卡记录
            Map<String, List<BDingAttendanceRecord>> existingRecordsMap = dingAttendanceRecordService.lambdaQuery()
                .eq(BDingAttendanceRecord::getWorkDate, date)
                .list()
                .stream()
                .collect(Collectors.groupingBy(r -> r.getDingId() + "_" + r.getCheckType()));
            
            List<BDingAttendanceRecord> addList = new ArrayList<>();
            List<BDingAttendanceRecord> updateList = new ArrayList<>();
            
            // 3. 分批查询钉钉打卡记录（每次15人）
            CollectionUtil.split(userList, 15).forEach(queryUserList -> {
                List<String> queryDingList = queryUserList.stream()
                    .map(UserBasicInfoVo::getDingId)
                    .collect(Collectors.toList());
                
                try {
                    List<OapiAttendanceListResponse.Recordresult> recordresultList = 
                        DingDingUtil.dingUtil.attendanceList(queryDingList, date);
                    
                    // 过滤掉未打卡的情况
                    recordresultList.stream()
                        .filter(item -> !"NotSigned".equals(item.getLocationResult()))
                        .forEach(record -> {
                            String recordKey = record.getUserId() + "_" + record.getCheckType();
                            List<BDingAttendanceRecord> existingRecords = existingRecordsMap.get(recordKey);
                            
                            // 判断是否跨月补卡
                            LocalDate recordWorkDate = date;
                            LocalDate currentMonth = LocalDate.now().withDayOfMonth(1);
                            LocalDate workMonth = recordWorkDate.withDayOfMonth(1);
                            boolean isCrossMonth = currentMonth.isAfter(workMonth);
                            
                            if (CollectionUtil.isEmpty(existingRecords)) {
                                // 新增记录
                                BDingAttendanceRecord newRecord = new BDingAttendanceRecord();
                                newRecord.setUserId(dingIdMap.get(record.getUserId()));
                                newRecord.setDingId(record.getUserId());
                                newRecord.setWorkDate(date);
                                newRecord.setCheckType(record.getCheckType());
                                newRecord.setSourceType(record.getSourceType());
                                newRecord.setTimeResult(record.getTimeResult());
                                newRecord.setLocationResult(record.getLocationResult());
                                newRecord.setUserCheckTime(DateUtil.toLocalDateTime(record.getUserCheckTime()));
                                newRecord.setBaseCheckTime(DateUtil.toLocalDateTime(record.getBaseCheckTime()));
                                // newRecord.setUserAddress(record.getUserAddress()); // 钉钉API可能没有这个字段
                                newRecord.setApproveId(record.getProcInstId());
                                newRecord.setIsValid(true);
                                newRecord.setCreateTime(now);
                                newRecord.setUpdateTime(now);
                                
                                // 补卡相关字段
                                if ("APPROVE".equals(record.getSourceType())) {
                                    newRecord.setMakeupApproveTime(now);
                                    newRecord.setIsCrossMonthMakeup(isCrossMonth);
                                }
                                
                                addList.add(newRecord);
                            } else {
                                // 更新记录（可能是补卡更新）
                                BDingAttendanceRecord existingRecord = existingRecords.get(0);
                                existingRecord.setSourceType(record.getSourceType());
                                existingRecord.setTimeResult(record.getTimeResult());
                                existingRecord.setLocationResult(record.getLocationResult());
                                existingRecord.setUserCheckTime(DateUtil.toLocalDateTime(record.getUserCheckTime()));
                                existingRecord.setBaseCheckTime(DateUtil.toLocalDateTime(record.getBaseCheckTime()));
                                // existingRecord.setUserAddress(record.getUserAddress()); // 钉钉API可能没有这个字段
                                existingRecord.setUpdateTime(now);
                                
                                // 如果变成补卡，更新补卡信息
                                if ("APPROVE".equals(record.getSourceType()) && 
                                    !"APPROVE".equals(existingRecord.getSourceType())) {
                                    existingRecord.setMakeupApproveTime(now);
                                    existingRecord.setIsCrossMonthMakeup(isCrossMonth);
                                }
                                
                                updateList.add(existingRecord);
                            }
                        });
                } catch (Exception e) {
                    log.error("{} 调用钉钉API失败", logKey, e);
                }
            });
            
            // 4. 批量保存
            if (CollectionUtil.isNotEmpty(addList)) {
                dingAttendanceRecordService.saveBatch(addList);
                log.info("{} 新增打卡记录 {} 条", logKey, addList.size());
            }
            if (CollectionUtil.isNotEmpty(updateList)) {
                dingAttendanceRecordService.updateBatchById(updateList);
                log.info("{} 更新打卡记录 {} 条", logKey, updateList.size());
            }
            
        } catch (Exception e) {
            log.error("{} 同步打卡记录失败", logKey, e);
        }
    }

    /**
     * 计算每日考勤汇总
     * 每天凌晨1点计算前一天的考勤汇总
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void calculateDailySummaryJob() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        log.info("【新考勤】开始计算考勤汇总 - {}", yesterday);
        calculateDailySummaryForDate(yesterday);
    }

    /**
     * 计算指定日期的考勤汇总
     * @param workDate 工作日期
     */
    public void calculateDailySummaryForDate(LocalDate workDate) {
        String logKey = LocalDateTimeUtil.formatNormal(workDate);
        
        try {
            // 1. 获取所有用户
            Map<Long, UserBasicInfoVo> userMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            
            // 2. 获取日期信息
            BDate bDate = CacheUtil.instance.getDateCacheMap().get(workDate);
            if (bDate == null) {
                log.warn("{} 未找到日期配置信息", logKey);
                return;
            }
            
            boolean isWorkday = (bDate.getIsNotWork() == 0 || bDate.getDayCode() == HolidayType.COM_DAY_OFF);
            boolean isHoliday = (bDate.getDayCode() == HolidayType.HOLIDAY);
            boolean isWeekend = (bDate.getDayCode() == HolidayType.WEEK_END);
            
            // 3. 获取当天所有打卡记录
            Map<Long, List<BDingAttendanceRecord>> recordsMap = dingAttendanceRecordService.lambdaQuery()
                .eq(BDingAttendanceRecord::getWorkDate, workDate)
                .list()
                .stream()
                .collect(Collectors.groupingBy(BDingAttendanceRecord::getUserId));
            
            // 4. 获取当天所有异常记录（请假、出差等）
            Map<Long, List<BDingAttendanceException>> exceptionsMap = dingAttendanceExceptionService.lambdaQuery()
                .le(BDingAttendanceException::getStartTime, workDate.atTime(23, 59, 59))
                .ge(BDingAttendanceException::getEndTime, workDate.atStartOfDay())
                .eq(BDingAttendanceException::getApproveStatus, "APPROVED")
                .list()
                .stream()
                .collect(Collectors.groupingBy(BDingAttendanceException::getUserId));
            
            List<SDingAttendanceDailySummary> summaryList = new ArrayList<>();
            LocalDateTime now = LocalDateTime.now();
            
            // 5. 遍历所有用户计算考勤
            for (Long userId : userMap.keySet()) {
                SDingAttendanceDailySummary summary = calculateUserDailySummary(
                    userId, workDate, bDate, isWorkday, isHoliday, isWeekend,
                    recordsMap.getOrDefault(userId, new ArrayList<>()),
                    exceptionsMap.getOrDefault(userId, new ArrayList<>()),
                    now
                );
                
                if (summary != null) {
                    summaryList.add(summary);
                }
            }
            
            // 6. 保存或更新汇总记录
            if (CollectionUtil.isNotEmpty(summaryList)) {
                // 先查询已存在的记录
                List<SDingAttendanceDailySummary> existingSummaries = dingAttendanceDailySummaryService.lambdaQuery()
                    .eq(SDingAttendanceDailySummary::getWorkDate, workDate)
                    .list();
                
                Map<Long, SDingAttendanceDailySummary> existingMap = existingSummaries.stream()
                    .collect(Collectors.toMap(SDingAttendanceDailySummary::getUserId, Function.identity()));
                
                List<SDingAttendanceDailySummary> addList = new ArrayList<>();
                List<SDingAttendanceDailySummary> updateList = new ArrayList<>();
                
                for (SDingAttendanceDailySummary summary : summaryList) {
                    SDingAttendanceDailySummary existing = existingMap.get(summary.getUserId());
                    if (existing == null) {
                        addList.add(summary);
                    } else {
                        summary.setId(existing.getId());
                        summary.setCreateTime(existing.getCreateTime());
                        updateList.add(summary);
                    }
                }
                
                if (CollectionUtil.isNotEmpty(addList)) {
                    dingAttendanceDailySummaryService.saveBatch(addList);
                    log.info("{} 新增考勤汇总 {} 条", logKey, addList.size());
                }
                if (CollectionUtil.isNotEmpty(updateList)) {
                    dingAttendanceDailySummaryService.updateBatchById(updateList);
                    log.info("{} 更新考勤汇总 {} 条", logKey, updateList.size());
                }
            }
            
            log.info("{} 考勤汇总计算完成", logKey);
            
        } catch (Exception e) {
            log.error("{} 计算考勤汇总失败", logKey, e);
        }
    }

    /**
     * 计算单个用户的每日考勤汇总
     */
    private SDingAttendanceDailySummary calculateUserDailySummary(
            Long userId, LocalDate workDate, BDate bDate,
            boolean isWorkday, boolean isHoliday, boolean isWeekend,
            List<BDingAttendanceRecord> records,
            List<BDingAttendanceException> exceptions,
            LocalDateTime now) {
        
        SDingAttendanceDailySummary summary = new SDingAttendanceDailySummary();
        summary.setUserId(userId);
        summary.setWorkDate(workDate);
        summary.setIsWorkday(isWorkday);
        summary.setIsWeekend(isWeekend);
        summary.setIsHoliday(isHoliday);
        summary.setDateType(bDate.getInfo());
        summary.setHolidayName(bDate.getName());
        summary.setCreateTime(now);
        summary.setUpdateTime(now);
        
        // 获取上下班打卡记录
        BDingAttendanceRecord onDuty = records.stream()
            .filter(r -> "OnDuty".equals(r.getCheckType()))
            .findFirst().orElse(null);
        BDingAttendanceRecord offDuty = records.stream()
            .filter(r -> "OffDuty".equals(r.getCheckType()))
            .findFirst().orElse(null);
        
        // 优先判断全天异常情况
        BDingAttendanceException fullDayLeave = findFullDayException(exceptions, workDate, "LEAVE");
        if (fullDayLeave != null) {
            summary.setAttendanceStatus("LEAVE");
            summary.setLeaveHours(fullDayLeave.getDurationHours());
            summary.setLeaveType(fullDayLeave.getSubType());
            summary.setEffectiveWorkMinutes(0);
            summary.setCalculationNote("全天请假");
            summary.setExceptionIds(fullDayLeave.getId().toString());
            return summary;
        }
        
        BDingAttendanceException businessTrip = findFullDayException(exceptions, workDate, "BUSINESS_TRIP");
        if (businessTrip != null) {
            summary.setAttendanceStatus("BUSINESS_TRIP");
            summary.setBusinessTripHours(businessTrip.getDurationHours());
            summary.setEffectiveWorkMinutes(480); // 出差按8小时
            summary.setCalculationNote("全天出差，按8小时计算");
            summary.setExceptionIds(businessTrip.getId().toString());
            return summary;
        }
        
        // 非工作日（周末、节假日）
        if (!isWorkday) {
            // 检查是否有加班
            if (onDuty != null && offDuty != null) {
                // 有打卡，计算加班工时
                LocalDateTime onTime = onDuty.getUserCheckTime();
                LocalDateTime offTime = offDuty.getUserCheckTime();
                if (offTime.isBefore(onTime)) {
                    offTime = offTime.plusDays(1);
                }
                
                int actualMinutes = (int) ChronoUnit.MINUTES.between(onTime, offTime);
                int deductLunch = (actualMinutes > 360 && onTime.getHour() < 12 && offTime.getHour() >= 13) ? 60 : 0;
                int effectiveMinutes = actualMinutes - deductLunch;
                
                summary.setAttendanceStatus("OVERTIME");
                summary.setIsOvertimeWork(true);
                summary.setOnWorkTime(onTime);
                summary.setOffWorkTime(offTime);
                summary.setOnWorkSourceType(onDuty.getSourceType());
                summary.setOffWorkSourceType(offDuty.getSourceType());
                summary.setIsComplete(true);
                summary.setActualWorkMinutes(actualMinutes);
                summary.setDeductLunchMinutes(deductLunch);
                summary.setOvertimeWorkMinutes(effectiveMinutes);
                summary.setEffectiveWorkMinutes(effectiveMinutes);
                summary.setCalculationNote(String.format("非工作日加班：实际%d分钟（%.1f小时）", 
                    effectiveMinutes, effectiveMinutes / 60.0));
                summary.setNeedManualReview(true);
            } else {
                // 无打卡，正常休息
                summary.setAttendanceStatus(isHoliday ? "HOLIDAY" : "WEEKEND");
                summary.setEffectiveWorkMinutes(0);
                summary.setCalculationNote(isHoliday ? "节假日休息" : "周末休息");
            }
            return summary;
        }
        
        // 工作日处理
        if (onDuty == null || offDuty == null) {
            // 缺卡
            summary.setIsComplete(false);
            summary.setAttendanceStatus("ABSENT");
            summary.setEffectiveWorkMinutes(0);
            
            if (onDuty == null && offDuty == null) {
                summary.setCalculationNote("全天缺勤（上下班均未打卡）");
            } else if (onDuty == null) {
                summary.setCalculationNote("上午缺勤（缺上班卡）");
            } else {
                summary.setCalculationNote("下午缺勤（缺下班卡）");
            }
            summary.setNeedManualReview(true);
        } else {
            // 完整打卡
            LocalDateTime onTime = onDuty.getUserCheckTime();
            LocalDateTime offTime = offDuty.getUserCheckTime();
            if (offTime.isBefore(onTime)) {
                offTime = offTime.plusDays(1);
            }
            
            int actualMinutes = (int) ChronoUnit.MINUTES.between(onTime, offTime);
            int deductLunch = (onTime.getHour() < 12 && offTime.getHour() >= 13) ? 60 : 0;
            int effectiveMinutes = actualMinutes - deductLunch;
            
            summary.setIsComplete(true);
            summary.setOnWorkTime(onTime);
            summary.setOffWorkTime(offTime);
            summary.setOnWorkSourceType(onDuty.getSourceType());
            summary.setOffWorkSourceType(offDuty.getSourceType());
            summary.setActualWorkMinutes(actualMinutes);
            summary.setDeductLunchMinutes(deductLunch);
            summary.setEffectiveWorkMinutes(Math.max(0, effectiveMinutes));
            summary.setAttendanceStatus("NORMAL");
            
            // 检查补卡
            boolean hasMakeup = "APPROVE".equals(onDuty.getSourceType()) || 
                               "APPROVE".equals(offDuty.getSourceType());
            summary.setHasMakeup(hasMakeup);
            
            if (hasMakeup) {
                // 检查是否跨月补卡
                boolean isCrossMonth = (onDuty.getIsCrossMonthMakeup() != null && onDuty.getIsCrossMonthMakeup()) ||
                                     (offDuty.getIsCrossMonthMakeup() != null && offDuty.getIsCrossMonthMakeup());
                
                if (isCrossMonth) {
                    summary.setCalculationNote("正常工作（包含跨月补卡，需重点审核）");
                } else {
                    summary.setCalculationNote("正常工作（包含补卡，建议审核）");
                }
                summary.setNeedManualReview(true);
            } else {
                summary.setCalculationNote("正常工作");
            }
        }
        
        return summary;
    }

    /**
     * 查找全天异常记录
     */
    private BDingAttendanceException findFullDayException(
            List<BDingAttendanceException> exceptions, 
            LocalDate workDate, 
            String exceptionType) {
        
        LocalDateTime dayStart = workDate.atStartOfDay();
        LocalDateTime dayEnd = workDate.atTime(23, 59, 59);
        
        return exceptions.stream()
            .filter(e -> exceptionType.equals(e.getExceptionType()))
            .filter(e -> !e.getStartTime().isAfter(dayStart) && !e.getEndTime().isBefore(dayEnd))
            .filter(e -> "APPROVED".equals(e.getApproveStatus()))
            .findFirst()
            .orElse(null);
    }

    // ========================================
    // 审批数据同步方法
    // ========================================

    /**
     * 同步请假审批数据
     * 注意：需要先在钉钉管理后台配置请假审批模板，并获取 processCode
     */
    private void syncLeaveApproval(LocalDate targetDate, Map<String, UserBasicInfoVo> dingIdUserBasicInfoVoMap) {
        String logKey = "请假审批-" + targetDate;
        
        try {
            // 可以在钉钉管理后台 -> OA审批 -> 找到对应的审批模板 -> 查看processCode
            if ("PROC-XXX-LEAVE".equals(PROCESS_CODE_LEAVE)) {
                log.warn("【新考勤】{} - 未配置审批流程代码，跳过同步", logKey);
                return;
            }
            
            LocalDateTime startTime = targetDate.atStartOfDay();
            LocalDateTime endTime = targetDate.atTime(23, 59, 59);

/*            LocalDateTime startTime = LocalDateTime.of(2025,5,1,0,0);
            LocalDateTime endTime = LocalDateTime.of(2025,12,31,23,59);*/
            
            // 使用新的 getWorkflowList 方式获取流程实例列表
            List<String> instanceIds = DingDingUtil.dingUtil.getWorkflowList(
                PROCESS_CODE_LEAVE, 
                startTime,
                endTime
            );
            
            log.info("【新考勤】{} - 获取到 {} 条审批记录", logKey, instanceIds.size());
            
            for (String instanceId : instanceIds) {
                try {
                    // 获取审批详情
                    com.dingtalk.api.response.OapiProcessinstanceGetResponse.ProcessInstanceTopVo instance = 
                        DingDingUtil.dingUtil.getApprovalInstanceDetail(instanceId);
                    
                    if (instance == null || !"COMPLETED".equals(instance.getStatus())) {
                        continue; // 只处理已完成的审批
                    }

                    if(!"agree".equals(instance.getResult())){
                        continue;
                    }
                    
                    // 解析审批表单数据
                    // 根据实际的审批表单字段来解析
                    // 这里需要根据你的钉钉审批表单的实际字段来调整
                    BDingAttendanceException exception = parseLeaveApproval(instance, dingIdUserBasicInfoVoMap);
                    
                    if (exception != null) {
                        // 检查是否已存在
                        BDingAttendanceException existing = dingAttendanceExceptionService.lambdaQuery()
                            .eq(BDingAttendanceException::getApproveId, instanceId)
                            .one();
                        
                        if (existing == null) {
                            dingAttendanceExceptionService.save(exception);
                            log.info("【新考勤】{} - 新增审批记录: {}", logKey, instanceId);
                        } else {
                            exception.setId(existing.getId());
                            exception.setCreateTime(existing.getCreateTime());
                            dingAttendanceExceptionService.updateById(exception);
                            log.info("【新考勤】{} - 更新审批记录: {}", logKey, instanceId);
                        }
                    }
                    
                } catch (Exception e) {
                    log.error("【新考勤】{} - 处理审批实例 {} 失败", logKey, instanceId, e);
                }
            }
            
        } catch (Exception e) {
            log.error("【新考勤】{} - 同步失败", logKey, e);
        }
    }

    /**
     * 同步出差审批数据
     */
    private void syncBusinessTripApproval(LocalDate targetDate, Map<String, UserBasicInfoVo> dingIdUserBasicInfoVoMap) {
        String logKey = "出差审批-" + targetDate;
        
        try {
            if ("PROC-XXX-TRIP".equals(PROCESS_CODE_BUSINESS_TRIP)) {
                log.warn("【新考勤】{} - 未配置审批流程代码，跳过同步", logKey);
                return;
            }
            
            /*LocalDateTime startTime = targetDate.atStartOfDay();
            LocalDateTime endTime = targetDate.atTime(23, 59, 59);*/

            LocalDateTime startTime = LocalDateTime.of(2025,5,29,0,0);
            LocalDateTime endTime = LocalDateTime.of(2025,5,30,0,0);
            
            // 使用新的 getWorkflowList 方式获取流程实例列表
            List<String> instanceIds = DingDingUtil.dingUtil.getWorkflowList(
                PROCESS_CODE_BUSINESS_TRIP, 
                startTime,
                endTime
            );
            
            log.info("【新考勤】{} - 获取到 {} 条审批记录", logKey, instanceIds.size());
            for (String instanceId : instanceIds) {
                try {
                    // 获取审批详情
                    com.dingtalk.api.response.OapiProcessinstanceGetResponse.ProcessInstanceTopVo instance =
                            DingDingUtil.dingUtil.getApprovalInstanceDetail(instanceId);

                    if (instance == null || !"COMPLETED".equals(instance.getStatus())) {
                        continue; // 只处理已完成的审批
                    }

                    if(!"agree".equals(instance.getResult())){
                        continue;
                    }

                    // 解析审批表单数据
                    // 根据实际的审批表单字段来解析
                    // 这里需要根据你的钉钉审批表单的实际字段来调整
                    List<BDingAttendanceException> tripExceptionList = parseTripApprovalApproval(instance, dingIdUserBasicInfoVoMap);

                    if (CollectionUtil.isNotEmpty(tripExceptionList)) {
                        for (BDingAttendanceException exception : tripExceptionList) {
                            // 检查是否已存在
                            BDingAttendanceException existing = dingAttendanceExceptionService.lambdaQuery()
                                    .eq(BDingAttendanceException::getApproveId, exception.getApproveId())
                                    .eq(BDingAttendanceException::getUserId, exception.getUserId())
                                    .one();

                            if (existing == null) {
                                dingAttendanceExceptionService.save(exception);
                                log.info("【新考勤】{} - 新增审批记录: {} - 用户: {}", logKey, exception.getApproveId(), exception.getUserId());
                            } else {
                                exception.setId(existing.getId());
                                exception.setCreateTime(existing.getCreateTime());
                                dingAttendanceExceptionService.updateById(exception);
                                log.info("【新考勤】{} - 更新审批记录: {} - 用户: {}", logKey, exception.getApproveId(), exception.getUserId());
                            }
                        }
                    }

                } catch (Exception e) {
                    log.error("【新考勤】{} - 处理审批实例 {} 失败", logKey, instanceId, e);
                }
            }
            log.info("【新考勤】{} - 同步完成", logKey);
            
        } catch (Exception e) {
            log.error("【新考勤】{} - 同步失败", logKey, e);
        }
    }

    /**
     * 同步公出审批数据（外勤）
     */
    private void syncFieldWorkApproval(LocalDate targetDate, Map<String, UserBasicInfoVo> dingIdUserBasicInfoVoMap) {
        String logKey = "公出审批-" + targetDate;
        
        try {
            if ("PROC-XXX-FIELD".equals(PROCESS_CODE_FIELD_WORK)) {
                log.warn("【新考勤】{} - 未配置审批流程代码，跳过同步", logKey);
                return;
            }
            
/*            LocalDateTime startTime = targetDate.atStartOfDay();
            LocalDateTime endTime = targetDate.atTime(23, 59, 59);*/

            LocalDateTime startTime = LocalDateTime.of(2025,7,31,0,0);
            LocalDateTime endTime = LocalDateTime.of(2025,7,31,23,59);
            
            // 使用新的 getWorkflowList 方式获取流程实例列表
            List<String> instanceIds = DingDingUtil.dingUtil.getWorkflowList(
                PROCESS_CODE_FIELD_WORK, 
                startTime,
                endTime
            );
            
            log.info("【新考勤】{} - 获取到 {} 条审批记录", logKey, instanceIds.size());
            for (String instanceId : instanceIds) {
                try {
                    // 获取审批详情
                    com.dingtalk.api.response.OapiProcessinstanceGetResponse.ProcessInstanceTopVo instance =
                            DingDingUtil.dingUtil.getApprovalInstanceDetail(instanceId);

                    if (instance == null || !"COMPLETED".equals(instance.getStatus())) {
                        continue; // 只处理已完成的审批
                    }

                    if(!"agree".equals(instance.getResult())){
                        continue;
                    }

                    // 解析审批表单数据
                    List<BDingAttendanceException> fieldWorkExceptionList = parseFieldWorkApproval(instance, dingIdUserBasicInfoVoMap);

                    if (CollectionUtil.isNotEmpty(fieldWorkExceptionList)) {
                        for (BDingAttendanceException exception : fieldWorkExceptionList) {
                            // 检查是否已存在
                            BDingAttendanceException existing = dingAttendanceExceptionService.lambdaQuery()
                                    .eq(BDingAttendanceException::getApproveId, exception.getApproveId())
                                    .eq(BDingAttendanceException::getUserId, exception.getUserId())
                                    .one();

                            if (existing == null) {
                                dingAttendanceExceptionService.save(exception);
                                log.info("【新考勤】{} - 新增审批记录: {} - 用户: {}", logKey, exception.getApproveId(), exception.getUserId());
                            } else {
                                exception.setId(existing.getId());
                                exception.setCreateTime(existing.getCreateTime());
                                dingAttendanceExceptionService.updateById(exception);
                                log.info("【新考勤】{} - 更新审批记录: {} - 用户: {}", logKey, exception.getApproveId(), exception.getUserId());
                            }
                        }
                    }

                } catch (Exception e) {
                    log.error("【新考勤】{} - 处理审批实例 {} 失败", logKey, instanceId, e);
                }
            }
            log.info("【新考勤】{} - 同步完成", logKey);
            
        } catch (Exception e) {
            log.error("【新考勤】{} - 同步失败", logKey, e);
        }
    }


    /**
     * 同步加班审批数据
     */
    private void syncOvertimeApproval(LocalDate targetDate, Map<String, UserBasicInfoVo> dingIdUserBasicInfoVoMap) {
        String logKey = "加班审批-" + targetDate;
        
        try {
            if ("PROC-XXX-OVERTIME".equals(PROCESS_CODE_OVERTIME)) {
                log.warn("【新考勤】{} - 未配置审批流程代码，跳过同步", logKey);
                return;
            }
            
/*            LocalDateTime startTime = targetDate.atStartOfDay();
            LocalDateTime endTime = targetDate.atTime(23, 59, 59);*/

            LocalDateTime startTime = LocalDateTime.of(2025,8,1,0,0);
            LocalDateTime endTime = LocalDateTime.of(2025,8,3,0,0);
            
            // 使用新的 getWorkflowList 方式获取流程实例列表
            List<String> instanceIds = DingDingUtil.dingUtil.getWorkflowList(
                PROCESS_CODE_OVERTIME, 
                startTime,
                endTime
            );
            
            log.info("【新考勤】{} - 获取到 {} 条审批记录", logKey, instanceIds.size());
            for (String instanceId : instanceIds) {
                try {
                    // 获取审批详情
                    com.dingtalk.api.response.OapiProcessinstanceGetResponse.ProcessInstanceTopVo instance =
                            DingDingUtil.dingUtil.getApprovalInstanceDetail(instanceId);

                    if (instance == null || !"COMPLETED".equals(instance.getStatus())) {
                        continue; // 只处理已完成的审批
                    }

                    if(!"agree".equals(instance.getResult())){
                        continue;
                    }

                    // 解析审批表单数据
                    // 根据实际的审批表单字段来解析
                    // 这里需要根据你的钉钉审批表单的实际字段来调整
                    List<BDingAttendanceException> exceptionList = parseOvertimeApproval(instance, dingIdUserBasicInfoVoMap);
                    for(BDingAttendanceException exception : exceptionList) {
                        if (exception != null) {
                            // 检查是否已存在
                            BDingAttendanceException existing = dingAttendanceExceptionService.lambdaQuery()
                                    .eq(BDingAttendanceException::getApproveId, exception.getApproveId())
                                    .eq(BDingAttendanceException::getUserId, exception.getUserId())
                                    .one();

                            if (existing == null) {
                                dingAttendanceExceptionService.save(exception);
                                log.info("【新考勤】{} - 新增审批记录: {}", logKey, instanceId);
                            } else {
                                exception.setId(existing.getId());
                                exception.setCreateTime(existing.getCreateTime());
                                dingAttendanceExceptionService.updateById(exception);
                                log.info("【新考勤】{} - 更新审批记录: {}", logKey, instanceId);
                            }
                        }
                    }
                } catch (Exception e) {
                    log.error("【新考勤】{} - 处理审批实例 {} 失败", logKey, instanceId, e);
                }
            }
            log.info("【新考勤】{} - 同步完成", logKey);
            
        } catch (Exception e) {
            log.error("【新考勤】{} - 同步失败", logKey, e);
        }
    }

    /**
     * 解析请假审批数据
     * TODO: 需要根据实际的钉钉审批表单字段来实现
     * 
     * 示例：假设请假审批表单有以下字段：
     * - 请假类型（TextField_XXXXX）: 病假/事假/年假
     * - 开始时间（DateField_XXXXX）
     * - 结束时间（DateField_XXXXX）
     * - 请假时长（NumberField_XXXXX）
     * - 请假事由（TextareaField_XXXXX）
     */
    private BDingAttendanceException parseLeaveApproval(
            com.dingtalk.api.response.OapiProcessinstanceGetResponse.ProcessInstanceTopVo instance
            , Map<String, UserBasicInfoVo> dingIdUserBasicInfoVoMap) {
        
        try {
            BDingAttendanceException exception = new BDingAttendanceException();
            exception.setExceptionType("LEAVE");
            // 使用业务ID作为审批ID
            exception.setApproveId(instance.getBusinessId());
            exception.setApproveStatus("APPROVED");
            
            // 获取发起人ID（钉钉ID转系统用户ID）
            String originatorUserid = instance.getOriginatorUserid();

            String dingId = DingDingUtil.dingUtil.getUserUnionId(originatorUserid);

            UserBasicInfoVo userBasicInfoVo = dingIdUserBasicInfoVoMap.get(dingId);
            if(Objects.isNull(userBasicInfoVo)){
                return null;
            }
             Long userId = userBasicInfoVo.getId();
             exception.setUserId(userId);
            
            // 解析表单字段
            List<com.dingtalk.api.response.OapiProcessinstanceGetResponse.FormComponentValueVo> formValues = 
                instance.getFormComponentValues();
            
            if (CollectionUtil.isNotEmpty(formValues)) {
                BDingLeaveOriginRecord leaveRecord = new BDingLeaveOriginRecord();
                leaveRecord.setResponseJson(JacksonUtil.toJsonString(instance));
                leaveRecord.setValueJson(JacksonUtil.toJsonString(formValues));
                for (com.dingtalk.api.response.OapiProcessinstanceGetResponse.FormComponentValueVo field : formValues) {
                    String id = field.getId();
                    String fieldName = field.getName();
                    String fieldValue = field.getValue();

                    // 示例：
                    // 请假内容，如value=["2026-01-04 08:00","2026-01-04 18:00",7.5,"hour","调休","请假类型"]

                     if ("DDHolidayField-J2BWEN12".equals(id)) {
                         List<String> leaveInfoList = JacksonUtil.jsonToList(fieldValue, String.class);
                         // 判断并处理 "上午" 和 "下午" 的情况
                         if (leaveInfoList.get(0).contains("上午")) {
                             String dateStr = leaveInfoList.get(0).replace(" 上午", "");
                             LocalDateTime startTime = LocalDateTimeUtil.parse(dateStr + " 08:30", "yyyy-MM-dd HH:mm");
                             leaveRecord.setStartTimeStr(leaveInfoList.get(0));
                             leaveRecord.setStartTime(startTime);
                             exception.setStartTime(startTime);
                         } else if (leaveInfoList.get(0).contains("下午")) {
                             String dateStr = leaveInfoList.get(0).replace(" 下午", "");
                             LocalDateTime startTime = LocalDateTimeUtil.parse(dateStr + " 13:30", "yyyy-MM-dd HH:mm");
                             leaveRecord.setStartTimeStr(leaveInfoList.get(0));
                             leaveRecord.setStartTime(startTime);
                             exception.setStartTime(startTime);
                         } else {
                             // 默认处理标准时间格式
                             String timePart = extractTimePart(leaveInfoList.get(0)); // 提取时间部分
                             String dateStr = leaveInfoList.get(0).replace(" " + timePart, ""); // 去除时间部分
                             if (timePart.isEmpty()) {
                                 timePart = "08:30"; // 如果没有时间，默认设为 08:30
                             }
                             LocalDateTime startTime = LocalDateTimeUtil.parse(dateStr + " " + timePart, "yyyy-MM-dd HH:mm");
                             leaveRecord.setStartTimeStr(leaveInfoList.get(0));
                             leaveRecord.setStartTime(startTime);
                             exception.setStartTime(startTime);
                         }

                         if (leaveInfoList.get(1).contains("上午")) {
                             String dateStr = leaveInfoList.get(1).replace(" 上午", "");
                             LocalDateTime endTime = LocalDateTimeUtil.parse(dateStr + " 12:00", "yyyy-MM-dd HH:mm");
                             leaveRecord.setEndTimeStr(leaveInfoList.get(1));
                             leaveRecord.setEndTime(endTime);
                             exception.setEndTime(endTime);
                         } else if (leaveInfoList.get(1).contains("下午")) {
                             String dateStr = leaveInfoList.get(1).replace(" 下午", "");
                             LocalDateTime endTime = LocalDateTimeUtil.parse(dateStr + " 17:30", "yyyy-MM-dd HH:mm");
                             leaveRecord.setEndTimeStr(leaveInfoList.get(1));
                             leaveRecord.setEndTime(endTime);
                             exception.setEndTime(endTime);
                         } else {
                             // 默认处理标准时间格式
                             String timePart = extractTimePart(leaveInfoList.get(1)); // 提取时间部分
                             String dateStr = leaveInfoList.get(1).replace(" " + timePart, ""); // 去除时间部分
                             if (timePart.isEmpty()) {
                                 timePart = "17:30"; // 如果没有时间，默认设为 17:30
                             }
                             LocalDateTime endTime = LocalDateTimeUtil.parse(dateStr + " " + timePart, "yyyy-MM-dd HH:mm");
                             leaveRecord.setEndTimeStr(leaveInfoList.get(1));
                             leaveRecord.setEndTime(endTime);
                             exception.setEndTime(endTime);
                         }
                         leaveRecord.setDuration(new BigDecimal(leaveInfoList.get(2)));
                         leaveRecord.setDurationType(leaveInfoList.get(3));
                         leaveRecord.setLeaveTypeCh(leaveInfoList.get(4));

                         String durationType = leaveInfoList.get(3);
                         if("day".equals(durationType)){
                             exception.setDurationDays(new BigDecimal(leaveInfoList.get(2)));
                         }else if("halfDay".equals(durationType)){
                             exception.setDurationDays(new BigDecimal(leaveInfoList.get(2)));
                         } else if("hour".equals(durationType)){
                             exception.setDurationHours(new BigDecimal(leaveInfoList.get(2)));
                         } else {
                             return null;
                         }

                         // 从 extValue 解析 durationInDay、durationInHour、开始/结束时间 到 leaveRecord
                         String extValue = field.getExtValue();
                         if (StrUtil.isNotBlank(extValue)) {
                             try {
                                 JSONObject extJson = JSON.parseObject(extValue);
                                 if (extJson != null) {
                                     BigDecimal durationInDay = extJson.getBigDecimal("durationInDay");
                                     if (durationInDay != null) {
                                         leaveRecord.setDurationDays(durationInDay);
                                         exception.setDurationDays(durationInDay);
                                     }
                                     BigDecimal durationInHour = extJson.getBigDecimal("durationInHour");
                                     if (durationInHour != null) {
                                         leaveRecord.setDurationHours(durationInHour);
                                         exception.setDurationHours(durationInHour);
                                     }
                                     // 从 detailList[0].approveInfo.fromTime/toTime 解析开始/结束时间
                                     JSONArray detailList = extJson.getJSONArray("detailList");
                                     if (detailList != null && !detailList.isEmpty()) {
                                         JSONObject approveInfo = detailList.getJSONObject(0).getJSONObject("approveInfo");
                                         if (approveInfo != null) {
                                             Long fromTime = approveInfo.getLong("fromTime");
                                             Long toTime = approveInfo.getLong("toTime");
                                             if (fromTime != null) {
                                                 leaveRecord.setExtStartTime(LocalDateTimeUtil.of(new java.util.Date(fromTime)));
                                             }
                                             if (toTime != null) {
                                                 leaveRecord.setExtEndTime(LocalDateTimeUtil.of(new java.util.Date(toTime)));
                                             }
                                         }
                                     }
                                 }
                             } catch (Exception e) {
                                 log.error("parseLeaveApproval DDHolidayField-J2BWEN12 extValue parse fail, extValue={}", extValue, e);
                             }
                         }

                     } else if ("请假事由".equals(id)) {
                         leaveRecord.setLeaveReason(fieldValue);

                         exception.setReason(fieldValue);
                     }

                }
                dingLeaveOriginRecordService.save(leaveRecord);
            } else {
                return null;
            }
            
            // 获取审批人和时间
            if (CollectionUtil.isNotEmpty(instance.getOperationRecords())) {
                // 找到最后一个审批通过的记录
                instance.getOperationRecords().stream()
                    .filter(r -> "AGREE".equals(r.getOperationType()))
                    .reduce((first, second) -> second)
                    .ifPresent(lastApprove -> {
                        exception.setApproveTime(DateUtil.toLocalDateTime(lastApprove.getDate()));
                    });
            }
            
            exception.setCreateTime(LocalDateTime.now());
            exception.setUpdateTime(LocalDateTime.now());

            return exception;
            
        } catch (Exception e) {
            log.error("【新考勤】解析请假审批失败", e);
            return null;
        }
    }

    private String extractTimePart(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.isEmpty()) {
            return "";
        }
        // 匹配时间格式 HH:mm 或 H:mm
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\d{1,2}:\\d{2}");
        java.util.regex.Matcher matcher = pattern.matcher(dateTimeStr);
        if (matcher.find()) {
            return matcher.group();
        }
        return ""; // 没有匹配到时间则返回空字符串
    }


    private List<BDingAttendanceException> parseOvertimeApproval(
            com.dingtalk.api.response.OapiProcessinstanceGetResponse.ProcessInstanceTopVo instance
            , Map<String, UserBasicInfoVo> dingIdUserBasicInfoVoMap) {

        List<BDingAttendanceException> overtimeExceptionList = new ArrayList<>();

        try {

            // 解析表单字段
            List<com.dingtalk.api.response.OapiProcessinstanceGetResponse.FormComponentValueVo> formValues =
                    instance.getFormComponentValues();

            if (CollectionUtil.isNotEmpty(formValues)) {

                BDingLeaveOriginRecord leaveRecord = new BDingLeaveOriginRecord();
                leaveRecord.setResponseJson(JacksonUtil.toJsonString(instance));
                leaveRecord.setValueJson(JacksonUtil.toJsonString(formValues));
                for (com.dingtalk.api.response.OapiProcessinstanceGetResponse.FormComponentValueVo field : formValues) {
                    String id = field.getId();
                    String fieldName = field.getName();
                    String fieldValue = field.getValue();

                    if("DDBizSuite-K0Z00CNN".equals(id)){
                        // 解析 JSON
                        JSONArray jsonArray = JSON.parseArray(fieldValue);

                        // 初始化变量
                        String startTime = null;
                        String finishTime = null;
                        BigDecimal duration = null;
                        String unit = null;
                        BigDecimal extDurationDays = null;
                        BigDecimal extDurationHours = null;
                        List<String> overtimers = new ArrayList<>();
                        List<String> overtimeEmpIds = new ArrayList<>(); // 存储加班人的dingId
                        List<String> overtimeDingIds = new ArrayList<>(); // 存储加班人的dingId
                        List<Long> overtimeUserIds = new ArrayList<>(); // 存储加班人的dingId

                        // 遍历 JSON 数组
                        for (int i = 0; i < jsonArray.size(); i++) {
                            JSONObject component = jsonArray.getJSONObject(i);
                            String componentName = component.getString("componentName");
                            String idInner = component.getJSONObject("props").getString("id");

                            if ("DDDateField".equals(componentName) && "DDDateField-K0Z00H28".equals(idInner)) {
                                startTime = component.getString("value"); // 开始时间
                            } else if ("DDDateField".equals(componentName) && "DDDateField-K0Z00H29".equals(idInner)) {
                                finishTime = component.getString("value"); // 结束时间
                            } else if ("NumberField".equals(componentName) && "NumberField-K0Z00H28".equals(idInner)) {
                                duration = component.getBigDecimal("value"); // 时长
                                String extValue = component.getString("extValue");
                                if (StrUtil.isNotBlank(extValue)) {
                                    JSONObject extJson = JSON.parseObject(extValue);
                                    if (extJson != null) {
                                        if ("HOUR".equalsIgnoreCase(extJson.getString("unit"))) {
                                            unit = "hour";
                                        }
                                        extDurationDays = extJson.getBigDecimal("durationInDay");
                                        extDurationHours = extJson.getBigDecimal("durationInHour");
                                    }
                                }
                            } else if ("InnerContactField".equals(componentName) && "InnerContactField-K0Z00H26".equals(idInner)) {
                                // 单子提交人是不算入加班的，必须在加班人信息里面有才算加班
                                // 解析加班人信息
                                String extValue = component.getString("extValue");
                                if (extValue != null) {
                                    JSONArray emplArray = JSON.parseArray(extValue);
                                    for (int j = 0; j < emplArray.size(); j++) {
                                        JSONObject emplObj = emplArray.getJSONObject(j);
                                        String name = emplObj.getString("name");
                                        String emplId = emplObj.getString("emplId"); // 获取dingId
                                        String dingId = DingDingUtil.dingUtil.getUserUnionId(emplId);
                                        overtimeDingIds.add(dingId);
                                        UserBasicInfoVo userBasicInfoVo = dingIdUserBasicInfoVoMap.get(dingId);
                                        overtimers.add(name);
                                        overtimeEmpIds.add(emplId); // 添加dingId到列表
                                        overtimeUserIds.add(userBasicInfoVo.getId());
                                    }
                                }
                            }
                        }

                        leaveRecord.setDurationDays(extDurationDays);
                        leaveRecord.setDurationHours(extDurationHours != null ? extDurationHours : duration);

                        // 输出结果
                        log.info("加班开始时间: " + startTime);
                        log.info("加班结束时间: " + finishTime);
                        log.info("加班时长: " + duration);
                        log.info("加班单位: " + unit);
                        log.info("加班人: " + String.join(",", overtimers));
                        log.info("加班人empId: " + String.join(",", overtimeEmpIds)); // 输出empId
                        log.info("加班人dingId: " + String.join(",", overtimeDingIds));
                        log.info("加班人userId: " + String.join(",", String.valueOf(overtimeUserIds))); // 输出empId

                        for(Long userId : overtimeUserIds){
                            BDingAttendanceException exception = new BDingAttendanceException();
                            exception.setExceptionType("OVERTIME");
                            // 使用业务ID作为审批ID
                            exception.setApproveId(instance.getBusinessId());
                            exception.setApproveStatus("APPROVED");

                            exception.setStartTime(LocalDateTimeUtil.parse(startTime, "yyyy-MM-dd HH:mm"));
                            exception.setEndTime(LocalDateTimeUtil.parse(finishTime, "yyyy-MM-dd HH:mm"));
                            exception.setDurationHours(extDurationHours != null ? extDurationHours : duration);
                            exception.setDurationDays(extDurationDays);
                            exception.setUserId(userId);
                            // 获取审批人和时间
                            if (CollectionUtil.isNotEmpty(instance.getOperationRecords())) {
                                // 找到最后一个审批通过的记录
                                instance.getOperationRecords().stream()
                                        .filter(r -> "AGREE".equals(r.getOperationType()))
                                        .reduce((first, second) -> second)
                                        .ifPresent(lastApprove -> {
                                            exception.setApproveTime(DateUtil.toLocalDateTime(lastApprove.getDate()));
                                        });
                            }

                            exception.setCreateTime(LocalDateTime.now());
                            exception.setUpdateTime(LocalDateTime.now());
                            overtimeExceptionList.add(exception);
                        }
                    }

                }
            }
            return overtimeExceptionList;
        } catch (Exception e) {
            log.error("【新考勤】解析加班审批失败", e);
            return null;
        }
    }



    private List<BDingAttendanceException> parseTripApprovalApproval(
            com.dingtalk.api.response.OapiProcessinstanceGetResponse.ProcessInstanceTopVo instance
            , Map<String, UserBasicInfoVo> dingIdUserBasicInfoVoMap) {

        try {
            List<BDingAttendanceException> tripExceptionList = new ArrayList<>();

            String originatorUserid = instance.getOriginatorUserid();

            // 获取发起人ID（钉钉ID转系统用户ID）
            String dingId = DingDingUtil.dingUtil.getUserUnionId(originatorUserid);

            UserBasicInfoVo userBasicInfoVo = dingIdUserBasicInfoVoMap.get(dingId);
            if(Objects.isNull(userBasicInfoVo)){
                return null;
            }
            Long submitUserId = userBasicInfoVo.getId();

            // 解析表单字段
            List<com.dingtalk.api.response.OapiProcessinstanceGetResponse.FormComponentValueVo> formValues =
                    instance.getFormComponentValues();

            if (CollectionUtil.isNotEmpty(formValues)) {
                BDingLeaveOriginRecord leaveRecord = new BDingLeaveOriginRecord();
                leaveRecord.setResponseJson(JacksonUtil.toJsonString(instance));
                leaveRecord.setValueJson(JacksonUtil.toJsonString(formValues));

                // 解析出差审批单字段
                log.info("=== 检测到出差审批单(DDBizSuite-J4NUHWH9)，开始解析 ===");

                List<String> tripDingIds = new ArrayList<>();
                List<String> tripEmpIds = new ArrayList<>();
                List<Long> tripUserIds = new ArrayList<>();
                LocalDateTime startTime = null;
                LocalDateTime endTime = null;
                BigDecimal duration = null;
                String unit = null;
                String dateStartStr = null;
                String dateEndStr = null;
                BigDecimal durationInDay = null;
                BigDecimal durationInHour = null;

                for (com.dingtalk.api.response.OapiProcessinstanceGetResponse.FormComponentValueVo field : formValues) {
                        String id = field.getId();
                        String fieldValue = field.getValue();
                        
                        // 解析DDBizSuite-J4NUHWH9字段的value（包含所有子字段）
                        if ("DDBizSuite-J4NUHWH9".equals(id)) {
                            log.info("找到DDBizSuite-J4NUHWH9字段，开始解析fieldValue");
                            
                            if (StrUtil.isNotBlank(fieldValue)) {
                                JSONArray componentsArray = JSON.parseArray(fieldValue);
                                log.info("组件总数: {}", componentsArray.size());
                                
                                for (int i = 0; i < componentsArray.size(); i++) {
                                    JSONObject component = componentsArray.getJSONObject(i);
                                    JSONObject props = component.getJSONObject("props");
                                    if (props == null) {
                                        continue;
                                    }
                                    String componentId = props.getString("id");
                                    String componentValue = component.getString("value");
                                    String componentExtValue = component.getString("extValue");
                                    
                                    // 解析行程信息(TableField)
                                    if ("TableField-J8PP4YU0".equals(componentId)) {
                                        log.info("找到行程字段");
                                        
                                        if (StrUtil.isNotBlank(componentValue)) {
                                            JSONArray itineraryArray = JSON.parseArray(componentValue);
                                            log.info("行程总数: {}", itineraryArray.size());
                                            
                                            for (int k = 0; k < itineraryArray.size(); k++) {
                                                JSONObject itinerary = itineraryArray.getJSONObject(k);
                                                JSONArray rowValue = itinerary.getJSONArray("rowValue");
                                                
                                                log.info("=== 解析第 {} 条行程 ===", k + 1);



                                                
                                                for (int j = 0; j < rowValue.size(); j++) {
                                                    JSONObject item = rowValue.getJSONObject(j);
                                                    String bizAlias = item.getString("bizAlias");
                                                    
                                                    // 开始时间
                                                    if ("startTime".equals(bizAlias)) {
                                                        dateStartStr = item.getString("value");
                                                        // 使用DateTimeFormatter解析日期并设置时间为00:00:00
                                                        LocalDate localDate = LocalDate.parse(dateStartStr);
                                                        startTime = localDate.atStartOfDay();
                                                        log.info("开始时间: {}", startTime);
                                                    }
                                                    
                                                    // 结束时间
                                                    if ("endTime".equals(bizAlias)) {
                                                        dateEndStr = item.getString("value");
                                                        // 使用DateTimeFormatter解析日期并设置时间为23:59:59
                                                        LocalDate localDate = LocalDate.parse(dateEndStr);
                                                        endTime = localDate.atTime(23, 59, 59);
                                                        log.info("结束时间: {}", endTime);
                                                    }
                                                    
                                                    // 时长和单位
                                                    if ("duration".equals(bizAlias)) {
                                                        duration = item.getBigDecimal("value");
                                                        log.info("时长: {}", duration);
                                                        
                                                        // 解析extendValue获取单位
                                                        JSONObject extendValue = item.getJSONObject("extendValue");
                                                        if (extendValue != null) {
                                                            unit = extendValue.getString("unit");
                                                            log.info("单位: {}", unit);
                                                            
                                                            // 还可以获取详细的时长信息
                                                            durationInDay = extendValue.getBigDecimal("durationInDay");
                                                            durationInHour = extendValue.getBigDecimal("durationInHour");
                                                            log.info("时长(天): {}, 时长(小时): {}", durationInDay, durationInHour);
                                                        }
                                                    }
                                                }
                                                
                                                log.info("第 {} 条行程解析完成: 开始={}, 结束={}, 时长={}, 单位={}", 
                                                        k + 1, dateStartStr, dateEndStr, duration, unit);
                                            }
                                        }
                                    }
                                    
                                    // 解析同行人信息(InnerContactField)
                                    if ("InnerContactField-J8PP4YUC".equals(componentId)) {
                                        log.info("找到同行人字段");
                                        
                                        // 同行人姓名列表(逗号分隔)
                                        log.info("同行人姓名列表: {}", componentValue);
                                        
                                        // 解析同行人详细信息
                                        if (StrUtil.isNotBlank(componentExtValue)) {
                                            JSONArray partnersArray = JSON.parseArray(componentExtValue);
                                            log.info("同行人总数: {}", partnersArray.size());
                                            
                                            for (int m = 0; m < partnersArray.size(); m++) {
                                                JSONObject partner = partnersArray.getJSONObject(m);
                                                String emplId = partner.getString("emplId");
                                                String name = partner.getString("name");
                                                String avatar = partner.getString("avatar");
                                                String selectDeptName = partner.getString("selectDeptName");
                                                
                                                log.info("同行人[{}] - ID: {}, 姓名: {}, 部门: {}, 头像: {}", 
                                                        m + 1, emplId, name, selectDeptName, avatar);

                                                String inDingId = DingDingUtil.dingUtil.getUserUnionId(emplId);
                                                tripDingIds.add(inDingId);
                                                UserBasicInfoVo userBasicInfoInVo = dingIdUserBasicInfoVoMap.get(inDingId);
                                                tripEmpIds.add(emplId); // 添加dingId到列表
                                                tripUserIds.add(userBasicInfoInVo.getId());
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                for(Long userId : tripUserIds){
                    makeTripExceptionData(instance, userId, startTime, endTime, durationInHour, durationInDay, tripExceptionList);
                }
                // 空或者没有符合的
                if(CollectionUtil.isEmpty(tripExceptionList) || tripExceptionList.stream().noneMatch(e -> e.getUserId().equals(submitUserId))){
                    makeTripExceptionData(instance, submitUserId, startTime, endTime, durationInHour, durationInDay, tripExceptionList);
                }
                log.info("=== 出差审批单解析完成 ===");
            } else {
                return null;
            }

            return tripExceptionList;

        } catch (Exception e) {
            log.error("【新考勤】解析出差审批失败", e);
            return null;
        }
    }

    private void makeTripExceptionData(OapiProcessinstanceGetResponse.ProcessInstanceTopVo instance, Long userId, LocalDateTime startTime, LocalDateTime endTime, BigDecimal durationInHour, BigDecimal durationInDay, List<BDingAttendanceException> tripExceptionList) {
        BDingAttendanceException exception = new BDingAttendanceException();
        exception.setExceptionType("BUSINESS_TRIP");
        // 使用业务ID+用户ID作为审批ID，区分同一出差单的不同用户
        exception.setApproveId(instance.getBusinessId());
        exception.setApproveStatus("APPROVED");

        exception.setStartTime(startTime);
        exception.setEndTime(endTime);
        exception.setDurationHours(durationInHour);
        exception.setDurationDays(durationInDay);
        exception.setUserId(userId);
        // 获取审批人和时间
        if (CollectionUtil.isNotEmpty(instance.getOperationRecords())) {
            // 找到最后一个审批通过的记录
            instance.getOperationRecords().stream()
                    .filter(r -> "AGREE".equals(r.getOperationType()))
                    .reduce((first, second) -> second)
                    .ifPresent(lastApprove -> {
                        exception.setApproveTime(DateUtil.toLocalDateTime(lastApprove.getDate()));
                    });
        }

        exception.setCreateTime(LocalDateTime.now());
        exception.setUpdateTime(LocalDateTime.now());
        tripExceptionList.add(exception);
    }

    /**
     * 解析公出审批数据（外勤）
     * 
     * 公出审批表单字段：
     * - DDGooutField-K2BK8XY5: 公出时间字段
     *   value格式: ["2025-08-01 08:30","2025-08-01 17:30",7.5,"hour","","外出类型"]
     *   包含：开始时间、结束时间、时长、单位（hour/day）、空字段、公出类型
     *   
     * - InnerContactField_KKJ7BH91: 同行人字段
     *   extValue格式: [{"nick":"姓名","emplId":"员工ID","name":"姓名",...}]
     *   可能包含多个同行人员
     * 
     * 解析逻辑：
     * 1. 获取审批单的发起人作为默认公出人员
     * 2. 解析公出时间字段，获取开始/结束时间、时长、公出类型
     * 3. 解析同行人员列表，获取所有参与公出的人员
     * 4. 如果没有同行人，使用审批发起人
     * 5. 为每个公出人员生成一条 BDingAttendanceException 记录
     * 6. 设置异常类型为 "FIELD_WORK"（公出）
     * 7. 审批ID格式: businessId + "_" + userId
     * 
     * @param instance 审批实例详情
     * @param dingIdUserBasicInfoVoMap 钉钉ID到用户信息的映射
     * @return 公出异常记录列表
     */
    private List<BDingAttendanceException> parseFieldWorkApproval(
            com.dingtalk.api.response.OapiProcessinstanceGetResponse.ProcessInstanceTopVo instance,
            Map<String, UserBasicInfoVo> dingIdUserBasicInfoVoMap) {
        
        try {
            List<BDingAttendanceException> fieldWorkExceptionList = new ArrayList<>();
            
            // 获取审批发起人信息
            String originatorUserid = instance.getOriginatorUserid();
            String dingId = DingDingUtil.dingUtil.getUserUnionId(originatorUserid);
            UserBasicInfoVo userBasicInfoVo = dingIdUserBasicInfoVoMap.get(dingId);
            if(Objects.isNull(userBasicInfoVo)){
                log.warn("公出审批发起人未找到对应系统用户 - emplId: {}", originatorUserid);
                return null;
            }
            Long submitUserId = userBasicInfoVo.getId();
            
            // 解析表单字段
            List<com.dingtalk.api.response.OapiProcessinstanceGetResponse.FormComponentValueVo> formValues =
                    instance.getFormComponentValues();
            
            if (CollectionUtil.isEmpty(formValues)) {
                log.warn("公出审批表单字段为空");
                return null;
            }
            
            // 定义需要解析的字段变量
            List<Long> fieldWorkUserIds = new ArrayList<>();  // 公出人员ID列表
            LocalDateTime startTime = null;                   // 开始时间
            LocalDateTime endTime = null;                     // 结束时间
            BigDecimal durationInHour = null;                 // 时长（小时）
            BigDecimal durationInDay = null;                  // 时长（天）
            String fieldWorkType = null;                      // 公出类型
            
            // 遍历表单字段进行解析
            for (com.dingtalk.api.response.OapiProcessinstanceGetResponse.FormComponentValueVo field : formValues) {
                String fieldId = field.getId();
                String fieldName = field.getName();
                String fieldValue = field.getValue();
                String extValue = field.getExtValue();
                
                // 解析公出时间字段 (DDGooutField-K2BK8XY5)
                // value=["2025-08-01 08:30","2025-08-01 17:30",7.5,"hour","","外出类型"]
                if ("DDGooutField-K2BK8XY5".equals(fieldId)) {
                    log.info("找到公出时间字段，开始解析");
                    
                    if (StrUtil.isNotBlank(fieldValue)) {
                        List<String> gooutInfoList = JacksonUtil.jsonToList(fieldValue, String.class);
                        
                        if (CollectionUtil.isNotEmpty(gooutInfoList) && gooutInfoList.size() >= 4) {
                            // 解析开始时间
                            String startTimeStr = gooutInfoList.get(0);
                            if (startTimeStr.contains("上午")) {
                                String dateStr = startTimeStr.replace(" 上午", "");
                                startTime = LocalDateTimeUtil.parse(dateStr + " 08:30", "yyyy-MM-dd HH:mm");
                            } else if (startTimeStr.contains("下午")) {
                                String dateStr = startTimeStr.replace(" 下午", "");
                                startTime = LocalDateTimeUtil.parse(dateStr + " 13:30", "yyyy-MM-dd HH:mm");
                            } else {
                                startTime = LocalDateTimeUtil.parse(startTimeStr, "yyyy-MM-dd HH:mm");
                            }
                            
                            // 解析结束时间
                            String endTimeStr = gooutInfoList.get(1);
                            if (endTimeStr.contains("上午")) {
                                String dateStr = endTimeStr.replace(" 上午", "");
                                endTime = LocalDateTimeUtil.parse(dateStr + " 12:00", "yyyy-MM-dd HH:mm");
                            } else if (endTimeStr.contains("下午")) {
                                String dateStr = endTimeStr.replace(" 下午", "");
                                endTime = LocalDateTimeUtil.parse(dateStr + " 17:30", "yyyy-MM-dd HH:mm");
                            } else {
                                endTime = LocalDateTimeUtil.parse(endTimeStr, "yyyy-MM-dd HH:mm");
                            }
                            
                            // 解析时长
                            durationInHour = new BigDecimal(gooutInfoList.get(2));
                            
                            // 解析单位
                            String unit = gooutInfoList.get(3);
                            if ("day".equals(unit)) {
                                durationInDay = new BigDecimal(gooutInfoList.get(2));
                            } else if ("hour".equals(unit)) {
                                // 小时不需要额外处理，已经设置了 durationInHour
                            }
                            
                            // 解析公出类型（第6个元素）
                            if (gooutInfoList.size() >= 6) {
                                fieldWorkType = gooutInfoList.get(5);
                            }
                            
                            log.info("公出时间解析完成 - 开始: {}, 结束: {}, 时长: {}小时, 类型: {}", 
                                    startTime, endTime, durationInHour, fieldWorkType);
                        }
                    }
                    
                    // 从extValue中获取更详细的信息
                    if (StrUtil.isNotBlank(extValue)) {
                        JSONObject extJson = JSON.parseObject(extValue);
                        if (extJson.containsKey("durationInDay")) {
                            durationInDay = extJson.getBigDecimal("durationInDay");
                        }
                        if (extJson.containsKey("durationInHour")) {
                            durationInHour = extJson.getBigDecimal("durationInHour");
                        }
                    }
                }
                
                // 解析同行人字段 (InnerContactField_KKJ7BH91)
                // extValue=[{"nick":"黄旭","emplId":"01244829041286057","name":"黄旭",...}]
                else if ("InnerContactField_KKJ7BH91".equals(fieldId)) {
                    log.info("找到同行人字段，开始解析");
                    
                    if (StrUtil.isNotBlank(extValue)) {
                        JSONArray partnersArray = JSON.parseArray(extValue);
                        log.info("同行人总数: {}", partnersArray.size());
                        
                        for (int i = 0; i < partnersArray.size(); i++) {
                            JSONObject partner = partnersArray.getJSONObject(i);
                            String emplId = partner.getString("emplId");
                            String name = partner.getString("name");
                            
                            try {
                                String partnerDingId = DingDingUtil.dingUtil.getUserUnionId(emplId);
                                UserBasicInfoVo partnerUserInfo = dingIdUserBasicInfoVoMap.get(partnerDingId);
                                
                                if (partnerUserInfo != null) {
                                    fieldWorkUserIds.add(partnerUserInfo.getId());
                                    log.info("同行人[{}] - ID: {}, 姓名: {}, 系统用户ID: {}", 
                                            i + 1, emplId, name, partnerUserInfo.getId());
                                } else {
                                    log.warn("同行人[{}] - ID: {}, 姓名: {}, 未找到对应系统用户", i + 1, emplId, name);
                                }
                            } catch (Exception e) {
                                log.error("解析同行人[{}]失败 - ID: {}, 姓名: {}", i + 1, emplId, name, e);
                            }
                        }
                    }
                }
                
                log.debug("公出表单字段 - ID: {}, Name: {}, Value: {}", fieldId, fieldName, fieldValue);
            }
            
            // 如果没有指定公出人员或者同行人中没有发起人，使用发起人
            if (CollectionUtil.isEmpty(fieldWorkUserIds) || fieldWorkUserIds.stream().noneMatch(userId -> submitUserId.equals(userId))) {
                fieldWorkUserIds.add(submitUserId);
            }
            
            // 为每个公出人员生成异常记录
            for (Long userId : fieldWorkUserIds) {
                BDingAttendanceException exception = new BDingAttendanceException();
                exception.setExceptionType("FIELD_WORK");
                exception.setApproveId(instance.getBusinessId() + "_" + userId);
                exception.setApproveStatus("APPROVED");
                exception.setUserId(userId);
                
                // 设置时间和时长
                exception.setStartTime(startTime);
                exception.setEndTime(endTime);
                exception.setDurationHours(durationInHour);
                exception.setDurationDays(durationInDay);
                
                // 设置公出类型作为子类型
                if (StrUtil.isNotBlank(fieldWorkType)) {
                    exception.setSubType(fieldWorkType);
                }
                
                // 获取审批通过时间
                if (CollectionUtil.isNotEmpty(instance.getOperationRecords())) {
                    instance.getOperationRecords().stream()
                            .filter(r -> "AGREE".equals(r.getOperationType()))
                            .reduce((first, second) -> second)
                            .ifPresent(lastApprove -> {
                                exception.setApproveTime(DateUtil.toLocalDateTime(lastApprove.getDate()));
                            });
                }
                
                exception.setCreateTime(LocalDateTime.now());
                exception.setUpdateTime(LocalDateTime.now());
                fieldWorkExceptionList.add(exception);
                
                log.info("生成公出异常记录 - 用户ID: {}, 时间: {} ~ {}, 时长: {}小时, 类型: {}", 
                        userId, startTime, endTime, durationInHour, fieldWorkType);
            }
            
            log.info("公出审批解析完成，共生成 {} 条记录", fieldWorkExceptionList.size());
            return fieldWorkExceptionList;
            
        } catch (Exception e) {
            log.error("【新考勤】解析公出审批失败", e);
            return null;
        }
    }


}