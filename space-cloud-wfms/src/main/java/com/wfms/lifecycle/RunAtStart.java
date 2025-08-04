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
import com.dingtalk.api.response.OapiV2DepartmentListsubResponse;
import com.dingtalk.api.response.OapiV2UserListResponse;
import com.ht.mq.service.IRocketMQService;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardTypeEnum;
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
    private QxProperties qxProperties;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    public IRocketMQService rocketMQService;

    @Override
    public void run(ApplicationArguments args) throws ApiException {
//        DingDingUtil.dingUtil.getUserId("18998919813");
        cacheWorkDate();

//        initDingClockRecord("2024-07-21");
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
        String pushUrl = "dingtalk://dingtalkclient/page/link?pc_slide=true&url=";
        LocalDateTime now = LocalDateTime.now();

        BDate bDate = CacheUtil.instance.getDateCacheMap().get(now.toLocalDate());
        HolidayType holidayType = bDate.getDayCode();
        if(HolidayType.HOLIDAY.equals(holidayType)
                || HolidayType.WEEK_END.equals(holidayType)  ){
            log.info("节假日和双休日，不进行公式填表推送，早上8点半");
            return;
        }

        CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userBasicMap.getInfo();


        //获取前一天（非节假日或周末）
        LocalDate yesterdayLocal = now.toLocalDate().minusDays(1);
        while(isNonWorkingDay(yesterdayLocal)){
            yesterdayLocal = yesterdayLocal.minusDays(1);
        }
        final LocalDate yesterdayLocalFinal = yesterdayLocal;
        List<UserUnWriteWorkRecordVO> userList = processNodeService.unWriteWorkRecordUser(yesterdayLocal);
        userList.forEach(user -> {
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(user.getId());
            if(Objects.isNull(userBasicInfoVo)){
                log.error("用户{}不存在基础信息", user.getId());
                return;
            }
            String dingId = userBasicInfoVo.getDingId();
            if(StrUtil.isBlank(dingId)){
                log.error("用户{}不存在钉钉ID", user.getId());
                return;
            }
            Map<String, String> cardParamMap = new HashMap<>();
            cardParamMap.put("url", pushUrl + URLEncodeUtil.encodeQuery(qxProperties.getWorkInputUrl() + new WorkInputNotifyVO(user.getId(), now).toAesMessage()));
            // 格式化yesterdayLocalFinal为年月日
            cardParamMap.put("notify_content", String.format("您于%s还未填报工时，请按时填写！节点是%s 。", yesterdayLocalFinal.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日")), user.getNodeNames()));
            List<String> receiverUserIdList = new ArrayList<>();
            receiverUserIdList.add(dingId);
            try {
                DingDingUtil.dingUtil.sendCardMessage(cardParamMap, receiverUserIdList, yesterdayWorkTimeCardTemplateId);

//                rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, DingCardNotifyBO.makeOA(DingCardTypeEnum.DIGITAL_BOARD,cardParamMap,receiverUserIdList,training.getId()));

            } catch (ApiException e) {
                log.error("【{}】 的工作时报填写推送失败", userBasicInfoVo.getNickname());
            }
        });
    }

    /**
     * 每日下午5：30定时推送给未填写工作时报的同学
     */
    @Scheduled(cron = "0 30 17 * * ?")
    public void workInputNotifyToday() {
        String pushUrl = "dingtalk://dingtalkclient/page/link?pc_slide=true&url=";
        LocalDateTime now = LocalDateTime.now();
        //判断当前时间是属于工作日还是节假日
        BDate bDate = CacheUtil.instance.getDateCacheMap().get(now.toLocalDate());
        HolidayType holidayType = bDate.getDayCode();
        if(HolidayType.HOLIDAY.equals(holidayType)
                || HolidayType.WEEK_END.equals(holidayType)  ){
            log.info("节假日和双休日，不进行公式填表推送");
            return;
        }

        CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userBasicMap.getInfo();

        List<UserUnWriteWorkRecordVO> userList = processNodeService.unWriteWorkRecordUser(now.toLocalDate());
        userList.forEach(user -> {

            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(user.getId());
            if(Objects.isNull(userBasicInfoVo)){
                log.error("用户{}不存在基础信息", user.getId());
                return;
            }
            String dingId = userBasicInfoVo.getDingId();
            if(StrUtil.isBlank(dingId)){
                log.error("用户{}不存在钉钉ID", user.getId());
                return;
            }

            Map<String, String> cardParamMap = new HashMap<>();
            cardParamMap.put("url", pushUrl + URLEncodeUtil.encodeQuery(qxProperties.getWorkInputUrl() + new WorkInputNotifyVO(user.getId(), now).toAesMessage()));
            // 格式化yesterdayLocalFinal为年月日
            cardParamMap.put("notify_content", String.format("您今日还未填报工时，请按时填写！节点是%s 。", user.getNodeNames()));
            List<String> receiverUserIdList = new ArrayList<>();
            receiverUserIdList.add(dingId);
            try {
                DingDingUtil.dingUtil.sendCardMessage(cardParamMap, receiverUserIdList, yesterdayWorkTimeCardTemplateId);
            } catch (ApiException e) {
                log.error("【{}】 的工作时报填写推送失败", userBasicInfoVo.getNickname());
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

}
