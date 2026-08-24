package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BExamTaskMapper;
import com.ht.cloud.enums.*;
import com.ht.cloud.model.dto.exam.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.vo.exam.*;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.CheckUserUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.system.SystemApiVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 考试任务表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Service
public class BExamTaskServiceImpl extends ServiceImpl<BExamTaskMapper, BExamTask> implements IBExamTaskService {

    @Autowired
    private IBExamPaperService examPaperService;

    @Autowired
    private IRExamTaskJoinUserService examTaskJoinUserService;

    @Autowired
    private IBExamRecordService examRecordService;

    @Autowired
    private IBExamAnswerRecordService examAnswerRecordService;

    @Autowired
    private IBExamPaperQuestionService examPaperQuestionService;

    @Autowired
    private IBExamTaskNotifyService examTaskNotifyService;

    @Autowired
    private BExamTaskMapper examTaskMapper;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBExamPaperQuestionTypeOrderService examPaperQuestionTypeOrderService;

    @Autowired
    private IBLevelDictService levelDictService;

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<?> saveData(SaveExamTaskDTO dto) {

        // 校验必要数据
        dto.validData();

        boolean isCreate = Objects.isNull(dto.getId());

        // 校验试卷是否存在
        BExamPaper examPaper = examPaperService.lambdaQuery().eq(BExamPaper::getId, dto.getPaperId()).eq(BExamPaper::getDeleteFlag, false).one();
        if(Objects.isNull(examPaper)){
            throw new InvalidParamException("试卷不存在");
        }

        BLevelDict category = levelDictService.lambdaQuery().eq(BLevelDict::getId,dto.getCategoryId()).eq(BLevelDict::isDelete, false).eq(BLevelDict::getDictType, LevelDictTypeEnum.EXAM).one();
        if(category == null){
            throw new InvalidParamException("考试分类不存在");
        }

        // 校验参加考试人
        List<Long> joinUserIdList = dto.getJoinUserIdList();
        CommonResponse<?> joinUserValid = joinUserValid(joinUserIdList);
        if(!joinUserValid.isStatus()){
            return joinUserValid;
        }

        if(!isCreate){
            // 查询是否存在
            BExamTask examTaskOld = this.lambdaQuery().eq(BExamTask::getId, dto.getId()).eq(BExamTask::getDeleteFlag, false).one();
            if(Objects.isNull(examTaskOld)){
                throw new InvalidParamException("考试任务不存在");
            }
            // 校验是否在考试
            if(!(examTaskOld.getStatus() == ExamTaskStatusEnum.UNPUBLISHED)){
                // 校验时间是否为考试中或者是已结束
                LocalDateTime now = LocalDateTime.now();
                if(now.isAfter(examTaskOld.getStartTime())){
                    throw new InvalidParamException("考试已开始，无法修改！");
                }
            }
        }



        if(isCreate){
            BExamTask examTask = dto.transEty(examPaper.getDuration());
            boolean save = save(examTask);
            if(!save){
                throw new InvalidParamException("保存失败");
            }
            // 保存参加考试人
            saveJoinUser(examTask, joinUserIdList);

        } else {
            BExamTask examTask = dto.transUpdateEty(examPaper.getDuration());
            boolean update = this.lambdaUpdate().eq(BExamTask::getId,dto.getId()).update(examTask);
            if(!update){
                throw new InvalidParamException("更新失败");
            }
            // 先删除参加考试人
            examTaskJoinUserService.lambdaUpdate().eq(RExamTaskJoinUser::getExamTaskId, examTask.getId()).remove();
            // 保存参加考试人
            saveJoinUser(examTask, joinUserIdList);

        }
        return CommonResponse.success();
    }

    public void saveTaskNotify(Long taskId, Long beforeNotifyMinute, LocalDateTime startTime) {
        // 保存通知数据
        BExamTaskNotify examTaskNotify = null;
        if(Objects.nonNull(beforeNotifyMinute)){
            examTaskNotify = new BExamTaskNotify();
            examTaskNotify.setExamTaskId(taskId);
            examTaskNotify.setNotifyType(ExamTaskNotifyTypeEnum.BEFORE_START);
            examTaskNotify.setNotifyTime(startTime.minusMinutes(beforeNotifyMinute));
            examTaskNotify.setStatus(ExamTaskNotifyStatusEnum.NOT_NOTIFY);
            examTaskNotify.setNotifyChannel(ExamTaskNotifyChannelEnum.DING_DING);
            examTaskNotify.setRetryCount(0L);
            boolean saveNotify = examTaskNotifyService.save(examTaskNotify);
            if(!saveNotify){
                throw new InvalidParamException("保存提前通知信息失败");
            }
        }
    }

    public void saveTaskNotifyBeforeExamEnd(Long taskId, LocalDateTime endTime) {
        // 保存通知数据
        // 结束时间算，结束前4小时，每小时通知一次
        List<BExamTaskNotify> examTaskNotifyList = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            BExamTaskNotify examTaskNotify = new BExamTaskNotify();
            examTaskNotify.setExamTaskId(taskId);
            examTaskNotify.setNotifyType(ExamTaskNotifyTypeEnum.BEFORE_EXAM_TASK_END);
            examTaskNotify.setNotifyTime(endTime.minusHours(i));
            examTaskNotify.setStatus(ExamTaskNotifyStatusEnum.NOT_NOTIFY);
            examTaskNotify.setNotifyChannel(ExamTaskNotifyChannelEnum.DING_DING);
            examTaskNotify.setRetryCount(0L);
            examTaskNotifyList.add(examTaskNotify);
        }
        boolean saveNotify = examTaskNotifyService.saveBatch(examTaskNotifyList);
        if(!saveNotify){
            throw new InvalidParamException("保存提前通知信息失败2");
        }
    }

    private CommonResponse<?> joinUserValid(List<Long> joinUserIdList) {
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        if(CollectionUtil.isNotEmpty(joinUserIdList)){
            CommonResponse<Object> exist = CheckUserUtil.checkUserExist(joinUserIdList, userBasicInfoVoMap, "参加考试人");
            if (!exist.isStatus()) return exist;
        }
        return CommonResponse.success();
    }

    private void paperValid(Long paperId) {
        BExamPaper examPaper = examPaperService.lambdaQuery().eq(BExamPaper::getId, paperId).eq(BExamPaper::getDeleteFlag, false).one();
        if(Objects.isNull(examPaper)){
            throw new InvalidParamException("试卷不存在");
        }
    }


    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<?> updateIngData(SaveExamTaskUpdateIngDTO dto) {

        // 校验参加考试人
        List<Long> joinUserIdList = dto.getJoinUserIdList();
        CommonResponse<?> joinUserValid = joinUserValid(joinUserIdList);
        if(!joinUserValid.isStatus()){
            return joinUserValid;
        }

        // 查询是否存在
        BExamTask examTaskOld = this.lambdaQuery().eq(BExamTask::getId, dto.getId()).eq(BExamTask::getDeleteFlag, false).one();
        if(Objects.isNull(examTaskOld)){
            throw new InvalidParamException("考试任务不存在");
        }

        // 校验是否在考试
        if(examTaskOld.getStatus() == ExamTaskStatusEnum.UNPUBLISHED){
            throw new InvalidParamException("考试任务未发布，无法修改！");
        }
        // 校验时间是否不是考试中或者不是已结束
        LocalDateTime now = LocalDateTime.now();
        if(!now.isAfter(examTaskOld.getStartTime())){
            throw new InvalidParamException("考试未开始，无法修改！");
        }

        // 更新数据
        BExamTask examTask = dto.transUpdateEty();
        boolean update = this.lambdaUpdate().eq(BExamTask::getId,dto.getId()).update(examTask);
        if(!update){
            throw new InvalidParamException("更新失败");
        }
        // 先删除参加考试人
        examTaskJoinUserService.lambdaUpdate().eq(RExamTaskJoinUser::getExamTaskId, examTask.getId()).remove();
        // 保存参加考试人
        saveJoinUser(examTask, joinUserIdList);
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<Page<ExamTaskPageVo>> listPage(QueryExamTaskDTO dto) {
        // 普通用户只能看自己创建的题库
        if(SpaceFusionStpUtil.isCommonUser()){
            dto.setWhetherMyCreate(true);
        }
        dto.setCurrentUserId(SpaceFusionStpUtil.getLoginId());
        Page<ExamTaskPageVo> examTaskPageVoPage = examTaskMapper.listPage(dto);
        List<ExamTaskPageVo> records = examTaskPageVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)){
            return CommonResponse.success(examTaskPageVoPage);
        }
        List<Long> examTaskIdList = records.stream().map(ExamTaskPageVo::getId).toList();
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().in(BExamRecord::getExamTaskId, examTaskIdList).list();
        // 获取所有paperId
        List<Long> paperIdList = records.stream().map(ExamTaskPageVo::getPaperId).distinct().toList();
        // 查询所有试卷
        List<BExamPaper> examPaperList = examPaperService.lambdaQuery().in(BExamPaper::getId, paperIdList).list();
        Map<Long, BExamPaper> examPaperMap = examPaperList.stream().collect(Collectors.toMap(BExamPaper::getId, v -> v));
        Map<Long, Long> examTaskUserCountMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(examRecordList)){
            // examRecordList统计每个考试任务下的考试记录数量，每个用户即使有多次记录也算作一个考试记录
            // 构建考试任务ID到去重用户ID集合的映射
            examTaskUserCountMap.putAll(examRecordList.stream()
                    .collect(Collectors.groupingBy(
                            BExamRecord::getExamTaskId,
                            Collectors.mapping(BExamRecord::getUserId, Collectors.counting())
                    )));
        }
        // 更新VO数据
        records.forEach(examTaskPageVo -> {
            Long count = examTaskUserCountMap.getOrDefault(examTaskPageVo.getId(), 0L);
            examTaskPageVo.setHadExamUserCount(count);
            BExamPaper examPaper = examPaperMap.get(examTaskPageVo.getPaperId());
            if(Objects.nonNull(examPaper)){
                examTaskPageVo.setTotalQuestion(examPaper.getTotalQuestion());
            } else {
                examTaskPageVo.setTotalQuestion(0L);
            }
        });
        return CommonResponse.success(examTaskPageVoPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<?> deleteData(Long id) {
        // 校验是否存在
        BExamTask examTask = this.lambdaQuery().eq(BExamTask::getId, id).eq(BExamTask::getDeleteFlag, false).one();
        if(Objects.isNull(examTask)){
            throw new InvalidParamException("考试任务不存在");
        }
        // 逻辑删除
        boolean update = this.lambdaUpdate().eq(BExamTask::getId, id).set(BExamTask::getDeleteFlag, true)
                .set(BExamTask::getUpdateTime, LocalDateTime.now())
                .set(BExamTask::getUpdateUserId, SpaceFusionStpUtil.getLoginId()).update();
        if(!update){
            throw new InvalidParamException("删除失败");
        }
        examTaskNotifyService.lambdaUpdate().eq(BExamTaskNotify::getExamTaskId, examTask.getId()).remove();
        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<?> switchStatus(SaveExamTaskSwitchStatusDTO dto) {
        // 校验是否存在
        BExamTask examTaskOld = this.lambdaQuery().eq(BExamTask::getId, dto.getId()).eq(BExamTask::getDeleteFlag, false).one();
        if(Objects.isNull(examTaskOld)){
            throw new InvalidParamException("考试任务不存在");
        }
        // 状态不能更改为已结束
        if(dto.getStatus() == ExamTaskStatusEnum.END){
            throw new InvalidParamException("考试任务状态不能更改为已结束");
        }
        // 状态和原来不能一致
        if(examTaskOld.getStatus() == dto.getStatus()){
            throw new InvalidParamException("考试任务状态已一致");
        }
        // 更新数据
        boolean update = this.lambdaUpdate().eq(BExamTask::getId,dto.getId()).set(BExamTask::getStatus,dto.getStatus())
                .set(BExamTask::getUpdateTime, LocalDateTime.now())
                .set(BExamTask::getUpdateUserId, SpaceFusionStpUtil.getLoginId())
                .update();
        if(!update){
            throw new InvalidParamException("更新状态失败");
        }
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<Page<ExamTaskShowPageVo>> listShowPage(QueryExamTaskShowDTO dto) {
        dto.setCurrentUserId(SpaceFusionStpUtil.getLoginId());
        Page<ExamTaskShowPageVo> examTaskShowPageVoPage = examTaskMapper.listShowPage(dto);
        List<ExamTaskShowPageVo> records = examTaskShowPageVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)){
            return CommonResponse.success(examTaskShowPageVoPage);
        }
        // 查出关联试卷
        List<Long> paperIdList = records.stream().map(ExamTaskShowPageVo::getPaperId).toList();
        Map<Long, BExamPaper> paperMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(paperIdList)){
            // 去重
            paperIdList = paperIdList.stream().distinct().collect(Collectors.toList());
            List<BExamPaper> bPaperList = examPaperService.lambdaQuery().in(BExamPaper::getId, paperIdList).list();
            // 构建试卷ID到试卷VO的映射
            paperMap.putAll(bPaperList.stream().collect(Collectors.toMap(BExamPaper::getId, v -> v)));
        }
        // 查询本人是否已经考试
        List<Long> examTaskIdList = records.stream().map(ExamTaskShowPageVo::getId).toList();
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().eq(BExamRecord::getUserId, SpaceFusionStpUtil.getLoginId())
                .in(BExamRecord::getExamTaskId, examTaskIdList).list();

        Map<Long, List<BExamRecord>> examTaskIdMap = new HashMap<>();
        Map<Long, Long> examTaskUserSubmitCountMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(examRecordList)){
            // examRecordList统计每个考试任务下的考试记录数量，当前用户即使有多次记录也算作一个考试记录
            examTaskUserSubmitCountMap.putAll(examRecordList.stream().filter(item -> ExamRecordStatusEnum.SUBMIT.equals(item.getStatus())).collect(Collectors.groupingBy(BExamRecord::getExamTaskId, Collectors.counting())));
            examTaskIdMap.putAll(examRecordList.stream().collect(Collectors.groupingBy(BExamRecord::getExamTaskId)));
        }
        records.forEach(examTaskShowPageVo -> {
            BExamPaper bExamPaper = paperMap.get(examTaskShowPageVo.getPaperId());
            examTaskShowPageVo.setTotalScore(bExamPaper.getTotalScore());
            examTaskShowPageVo.setTotalQuestion(bExamPaper.getTotalQuestion());
            // 查询本人是否已经考试
            Long count = examTaskUserSubmitCountMap.getOrDefault(examTaskShowPageVo.getId(), 0L);
            examTaskShowPageVo.setHadExam(count > 0);
            List<BExamRecord> examRecordsIn = examTaskIdMap.get(examTaskShowPageVo.getId());
            if(CollectionUtil.isNotEmpty(examRecordsIn)){
                // 获取最后一条考试记录
                BExamRecord examRecord = examRecordsIn.stream().filter(bExamRecord -> Objects.nonNull(bExamRecord.getSubmitTime())).max(Comparator.comparing(BExamRecord::getSubmitTime)).orElse(null);
                examTaskShowPageVo.setLastExamScore(examRecord != null ? examRecord.getUserScore() : null);
                // 获取最高分
                BExamRecord maxExamRecord = examRecordsIn.stream().filter(bExamRecord -> Objects.nonNull(bExamRecord.getUserScore())).max(Comparator.comparing(BExamRecord::getUserScore)).orElse(null);
                examTaskShowPageVo.setMaxScore(maxExamRecord != null ? maxExamRecord.getUserScore() : null);
                // 获取考试次数
                examTaskShowPageVo.setExamCount(Long.valueOf(examRecordsIn.size()));
                // 是否存在考试进行中的数据
                examTaskShowPageVo.setHasInProgressExam(examRecordsIn.stream().anyMatch(bExamRecord -> ExamRecordStatusEnum.ING.equals(bExamRecord.getStatus())));
                // 当前用户是否需要补考，需根据是都需要补考，补考范围判断
                if(Objects.nonNull(maxExamRecord)) {
                    examTaskShowPageVo.setUserNeedRepeatExam(whetherUserRepeatExam(examTaskShowPageVo.getNeedRepeatExam(), examTaskShowPageVo.getRepeatExamScopeType(), maxExamRecord.getWhetherPass(), examTaskShowPageVo.getHadExam(), maxExamRecord.getStatus(), examTaskShowPageVo.getRepeatExamEndTime()));
                } else {
                    examTaskShowPageVo.setUserNeedRepeatExam(whetherUserRepeatExamNoExam(examTaskShowPageVo.getNeedRepeatExam(), examTaskShowPageVo.getRepeatExamScopeType(), examTaskShowPageVo.getEndTime(), examTaskShowPageVo.getRepeatExamEndTime()));
                }
                // 当前用户补考次数
                examTaskShowPageVo.setUserRepeatExamCount(examRecordsIn.stream().filter(item -> item.getType() == ExamRecordTypeEnum.REPEAT_EXAM).count());

                // 查询用户是否已经通过
                examTaskShowPageVo.setWhetherPass(examRecordsIn.stream().anyMatch(item -> Objects.nonNull(item.getWhetherPass()) && item.getWhetherPass()));
            } else {
                examTaskShowPageVo.setUserNeedRepeatExam(whetherUserRepeatExamNoExam(examTaskShowPageVo.getNeedRepeatExam(), examTaskShowPageVo.getRepeatExamScopeType(), examTaskShowPageVo.getEndTime(), examTaskShowPageVo.getRepeatExamEndTime()));
            }
        });
        return CommonResponse.success(examTaskShowPageVoPage);
    }

    /**
     * 当前用户是否需要补考
     * @return
     */
    private boolean whetherUserRepeatExam(Boolean needRepeatExam, ExamRepeatScopeTypeEnum repeatExamScopeType, Boolean whetherPass, Boolean hadExam, ExamRecordStatusEnum status, LocalDateTime repeatExamEndTime){
        if(!needRepeatExam){
            return false;
        }
        // 当前时间已经超过最晚补考时间返回false
        if(LocalDateTime.now().isAfter(repeatExamEndTime)){
            return false;
        }
        if(repeatExamScopeType == ExamRepeatScopeTypeEnum.ONLY_UNQUALIFIED && ExamRecordStatusEnum.SUBMIT.equals(status) && Objects.nonNull(whetherPass) && !whetherPass){
            return true;
        }
        if((repeatExamScopeType == ExamRepeatScopeTypeEnum.UNQUALIFIED_AND_NOT_PARTICIPATE && Objects.nonNull(whetherPass) && !whetherPass)
            || repeatExamScopeType == ExamRepeatScopeTypeEnum.UNQUALIFIED_AND_NOT_PARTICIPATE && !hadExam){
            return true;
        }
        if(repeatExamScopeType == ExamRepeatScopeTypeEnum.ONLY_NOT_PARTICIPATE && !hadExam){
            return true;
        }
        return false;
    }

    /**
     * 完全没考试记录的当前用户是否需要补考
     * @return
     */
    private boolean whetherUserRepeatExamNoExam(Boolean needRepeatExam, ExamRepeatScopeTypeEnum repeatExamScopeType, LocalDateTime endTime, LocalDateTime repeatExamEndTime){
        if(!needRepeatExam){
            return false;
        }
        // 当前时间已经超过最晚补考时间返回false
        if(LocalDateTime.now().isAfter(repeatExamEndTime)){
            return false;
        }
        if(LocalDateTime.now().isAfter(endTime)) {
            if (repeatExamScopeType == ExamRepeatScopeTypeEnum.UNQUALIFIED_AND_NOT_PARTICIPATE) {
                return true;
            }
            if (repeatExamScopeType == ExamRepeatScopeTypeEnum.ONLY_NOT_PARTICIPATE) {
                return true;
            }
        }
        return false;
    }

    @Override
    public CommonResponse<ExamDetailShowVo> detailShow(Long id) {
        // 查询任务是否存在
        BExamTask examTask = this.lambdaQuery().eq(BExamTask::getId, id).eq(BExamTask::getDeleteFlag, false).one();
        if(Objects.isNull(examTask)){
            throw new InvalidParamException("考试任务不存在");
        }
        ExamDetailShowTaskVo taskVo = new ExamDetailShowTaskVo();
        BeanUtil.copyProperties(examTask, taskVo);

        ExamDetailShowVo examDetailShowVo = new ExamDetailShowVo();
        examDetailShowVo.setTaskVo(taskVo);

        // 查询考试记录
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().eq(BExamRecord::getExamTaskId, id).eq(BExamRecord::getUserId, SpaceFusionStpUtil.getLoginId()).ne(BExamRecord::getStatus, ExamRecordStatusEnum.ING).list();
        List<ExamDetailShowRecordVo> recordVoList = new ArrayList<>();
        if(CollectionUtil.isNotEmpty(examRecordList)){
            recordVoList = examRecordList.stream().map(examRecord -> {
                ExamDetailShowRecordVo recordVo = new ExamDetailShowRecordVo();
                BeanUtil.copyProperties(examRecord, recordVo);
                return recordVo;
            }).collect(Collectors.toList());
        } else {
            // 没有提交考卷记录的，这里都直接返回
            return CommonResponse.success(examDetailShowVo);
        }
        // 查询答题记录
        if(CollectionUtil.isNotEmpty(examRecordList)){
            List<BExamPaperQuestionTypeOrder> examPaperQuestionTypeOrderList = examPaperQuestionTypeOrderService.lambdaQuery().eq(BExamPaperQuestionTypeOrder::getPaperId, examTask.getPaperId()).list();
            // 添加排序逻辑
            Map<ExamQuestionTypeEnum, Integer> questionTypeOrderMap = examPaperQuestionTypeOrderList.stream()
                    .collect(Collectors.toMap(
                            BExamPaperQuestionTypeOrder::getType,
                            BExamPaperQuestionTypeOrder::getSort,
                            (existing, replacement) -> existing
                    ));

            List<Long> recordIdList = examRecordList.stream().map(BExamRecord::getId).toList();
            List<BExamAnswerRecord> examAnswerRecordList = examAnswerRecordService.lambdaQuery().in(BExamAnswerRecord::getRecordId, recordIdList).list();
            if(CollectionUtil.isNotEmpty(examAnswerRecordList)){
                // examAnswerRecordList转成recordId Map
                Map<Long, List<BExamAnswerRecord>> recordIdMap = examAnswerRecordList.stream().collect(Collectors.groupingBy(BExamAnswerRecord::getRecordId));
                recordVoList.forEach(examDetailShowRecordVo -> {
                    List<BExamAnswerRecord> examAnswerRecordListIn = recordIdMap.get(examDetailShowRecordVo.getId());
                    if(CollectionUtil.isNotEmpty(examAnswerRecordListIn)){
                        examDetailShowRecordVo.setAnswerRecordVoList(examAnswerRecordListIn.stream().map(examAnswerRecord -> {
                            ExamDetailShowAnswerRecordVo answerRecordVo = new ExamDetailShowAnswerRecordVo();
                            BeanUtil.copyProperties(examAnswerRecord, answerRecordVo);
                            return answerRecordVo;
                        }).collect(Collectors.toList()));
                        // 不为空则排序
                        if(CollectionUtil.isNotEmpty(examDetailShowRecordVo.getAnswerRecordVoList())){
                            examDetailShowRecordVo.getAnswerRecordVoList().sort((vo1, vo2) -> {
                                Integer sort1 = questionTypeOrderMap.getOrDefault(vo1.getType(), Integer.MAX_VALUE);
                                Integer sort2 = questionTypeOrderMap.getOrDefault(vo2.getType(), Integer.MAX_VALUE);

                                int typeOrderComparison = sort1.compareTo(sort2);
                                if (typeOrderComparison != 0) {
                                    return typeOrderComparison;
                                }

                                return Comparator.comparing(ExamDetailShowAnswerRecordVo::getSort, Comparator.nullsLast(Comparator.naturalOrder()))
                                        .compare(vo1, vo2);
                            });
                        }
                    } else {
                        examDetailShowRecordVo.setAnswerRecordVoList(new ArrayList<>());
                    }
                });
            }

            // 获取补考次数
            long repeatCount = examRecordList.stream().filter(examRecord -> ExamRecordTypeEnum.REPEAT_EXAM.equals(examRecord.getType())).count();
            examDetailShowVo.setUserRepeatExamCount(repeatCount);
        }
        if(CollectionUtil.isNotEmpty(recordVoList)){
            // 按照提交时间正序
            recordVoList.sort(Comparator.comparing(BExamRecord::getSubmitTime));
        }

        examDetailShowVo.setRecordVoList(recordVoList);

        return CommonResponse.success(examDetailShowVo);
    }

    public CommonResponse<ExamDetailShowAfterSubmitVo> detailShowAfterSubmit(Long recordId) {

        // 查询考试记录
        BExamRecord examRecord = examRecordService.lambdaQuery().eq(BExamRecord::getId, recordId).one();
        if(Objects.isNull(examRecord)){
            throw new InvalidParamException("考试记录不存在");
        }
        // 校验是否为当前用户的考试记录
        if(!SpaceFusionStpUtil.getLoginId().equals(examRecord.getUserId())){
            throw new InvalidParamException("考试记录不存在2");
        }
        ExamDetailShowRecordVo examDetailShowRecordVo = new ExamDetailShowRecordVo();
        BeanUtil.copyProperties(examRecord, examDetailShowRecordVo);

        // 查询任务是否存在
        BExamTask examTask = this.lambdaQuery().eq(BExamTask::getId, examRecord.getExamTaskId()).eq(BExamTask::getDeleteFlag, false).one();
        if(Objects.isNull(examTask)){
            throw new InvalidParamException("考试任务不存在");
        }
        ExamDetailShowTaskVo taskVo = new ExamDetailShowTaskVo();
        BeanUtil.copyProperties(examTask, taskVo);

        // 查询答题记录
        QueryExamAnswerRecordSortDTO queryExamAnswerRecordSortDTO = new QueryExamAnswerRecordSortDTO();
        queryExamAnswerRecordSortDTO.setRecordId(recordId);
        List<BExamAnswerRecord> examAnswerRecordList = examAnswerRecordService.listSort(queryExamAnswerRecordSortDTO);
        if(CollectionUtil.isNotEmpty(examAnswerRecordList)){
            examDetailShowRecordVo.setAnswerRecordVoList(examAnswerRecordList.stream().map(examAnswerRecord -> {
                ExamDetailShowAnswerRecordVo answerRecordVo = new ExamDetailShowAnswerRecordVo();
                BeanUtil.copyProperties(examAnswerRecord, answerRecordVo);
                return answerRecordVo;
            }).toList());
        } else {
            examDetailShowRecordVo.setAnswerRecordVoList(new ArrayList<>());
        }



        ExamDetailShowAfterSubmitVo examDetailShowAfterSubmitVo = new ExamDetailShowAfterSubmitVo();
        examDetailShowAfterSubmitVo.setTaskVo(taskVo);
        examDetailShowAfterSubmitVo.setRecordVo(examDetailShowRecordVo);

        return CommonResponse.success(examDetailShowAfterSubmitVo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<ExamTaskStartVo> startExam(ExamStartDTO dto) {
        Long id = dto.getId();
        ExamRecordTypeEnum examRecordType = dto.getType();
        BExamTask examTask = this.lambdaQuery().eq(BExamTask::getId, id).eq(BExamTask::getDeleteFlag, false).one();
        if(Objects.isNull(examTask)){
            throw new InvalidParamException("考试任务不存在");
        }
        if(examTask.getStatus() != ExamTaskStatusEnum.PUBLISHED){
            throw new InvalidParamException("考试任务未发布或已结束");
        }
        LocalDateTime now = LocalDateTime.now();
        if(examTask.getStartTime().isAfter(now)){
            throw new InvalidParamException("考试任务未开始");
        }
        // 查询用户在当前任务考试记录次数
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().eq(BExamRecord::getExamTaskId, examTask.getId()).eq(BExamRecord::getUserId, SpaceFusionStpUtil.getLoginId()).list();
        if(CollectionUtil.isNotEmpty(examRecordList)){
            // 是否存在考试进行中
            boolean hasExamIngOut= examRecordList.stream().anyMatch(examRecord -> examRecord.getStatus()  == ExamRecordStatusEnum.ING);
            if(hasExamIngOut){
                CommonResponse<ExamTaskStartVo> commonResponse = CommonResponse.success();
                commonResponse.setMsg("101");
                return commonResponse;
            }
            boolean hasPassOut = examRecordList.stream()
                    .filter(bExamRecord -> Objects.nonNull(bExamRecord.getWhetherPass())).anyMatch(BExamRecord::getWhetherPass);
            if (hasPassOut) {
                throw new InvalidParamException("您已通过考试，无需再考试！");
            }
        }

        if(ExamRecordTypeEnum.FIRST_EXAM.equals(examRecordType)) {
            if (examTask.getEndTime().isBefore(now)) {
                throw new InvalidParamException("考试任务已结束");
            }
        } else if(ExamRecordTypeEnum.REPEAT_EXAM.equals(examRecordType)) {
            if(Objects.nonNull(examTask.getRepeatExamEndTime())) {
                if (examTask.getRepeatExamEndTime().isBefore(now)) {
                    throw new InvalidParamException("考试任务补考已结束1");
                }
            } else {
                if (examTask.getEndTime().isBefore(now)) {
                    throw new InvalidParamException("考试任务补考已结束2");
                }
            }
        } else {
            throw new InvalidParamException("考试类型错误");
        }
        // 校验当前用户是否为考试任务参与者
        String joinUserIds = examTask.getJoinUserIds();
        List<Long> joinUserIdList = JacksonUtil.jsonToList(joinUserIds, Long.class);
        if(!joinUserIdList.contains(SpaceFusionStpUtil.getLoginId())){
            throw new InvalidParamException("您没有权限参与该考试任务！");
        }

        // 查出试卷
        BExamPaper examPaper = examPaperService.lambdaQuery().eq(BExamPaper::getId, examTask.getPaperId()).one();
        if(Objects.isNull(examPaper)){
            throw new InvalidParamException("考试任务关联的试卷不存在，请联系管理员！");
        }


        if(CollectionUtil.isNotEmpty(examRecordList)){
            if(examRecordType == ExamRecordTypeEnum.FIRST_EXAM){
                // 是否存在第一次考试进行中
                boolean hasFirstExamIng = examRecordList.stream().filter(examRecord -> examRecord.getType() == ExamRecordTypeEnum.FIRST_EXAM).anyMatch(examRecord -> examRecord.getStatus()  == ExamRecordStatusEnum.ING);
                if(hasFirstExamIng){
                    CommonResponse<ExamTaskStartVo> commonResponse = CommonResponse.success();
                    commonResponse.setMsg("101");
                    return commonResponse;
                }
                // 查询第一次考试的记录List
                List<BExamRecord> firstExamRecordList = examRecordList.stream().filter(examRecord -> examRecord.getType() == ExamRecordTypeEnum.FIRST_EXAM).toList();
                if(CollectionUtil.isNotEmpty(firstExamRecordList)){
                    throw new InvalidParamException("您已参与过第一次考试，请勿重复参与！");
                }
            }
            // 判断是否允许补考
            if (examRecordType == ExamRecordTypeEnum.REPEAT_EXAM) {
                // 查询第一次考试的记录List
                List<BExamRecord> firstExamRecordList = examRecordList.stream().filter(examRecord -> examRecord.getType() == ExamRecordTypeEnum.FIRST_EXAM).toList();

                // 1. 判断是否需要补考
                if (!examTask.getNeedRepeatExam()) {
                    throw new InvalidParamException("该考试任务不允许补考！");
                }
                // 2. 判断补考范围
                // 这里只举例：如果是全员补考或仅未通过可补考，具体根据repeatExamScopeType枚举实现
                ExamRepeatScopeTypeEnum scopeType = examTask.getRepeatExamScopeType();
                if (scopeType == ExamRepeatScopeTypeEnum.ONLY_UNQUALIFIED) {
                    // 仅不合格可补考
                    boolean hasPass = examRecordList.stream()
                            .filter(bExamRecord -> Objects.nonNull(bExamRecord.getWhetherPass())).anyMatch(BExamRecord::getWhetherPass);
                    if (hasPass) {
                        throw new InvalidParamException("您已通过考试，无需补考！");
                    }
                    if (firstExamRecordList.isEmpty()) {
                        throw new InvalidParamException("您未参加过第一次考试，不能补考！");
                    }
                } else if (scopeType == ExamRepeatScopeTypeEnum.UNQUALIFIED_AND_NOT_PARTICIPATE) {
                    // 不合格及未参加均可补考
                    boolean hasPass = examRecordList.stream()
                            .filter(bExamRecord -> Objects.nonNull(bExamRecord.getWhetherPass())).anyMatch(BExamRecord::getWhetherPass);
                    if (hasPass) {
                        throw new InvalidParamException("您已通过考试，无需补考！");
                    }
                    // 未参加和未通过都可以补考，无需额外判断
                } else if (scopeType == ExamRepeatScopeTypeEnum.ONLY_NOT_PARTICIPATE) {
                    // 仅未参加可补考
                    if (!firstExamRecordList.isEmpty()) {
                        throw new InvalidParamException("您已参加过第一次考试，不能补考！");
                    }
                    boolean hasPass = examRecordList.stream()
                            .filter(bExamRecord -> Objects.nonNull(bExamRecord.getWhetherPass())).anyMatch(BExamRecord::getWhetherPass);
                    if (hasPass) {
                        throw new InvalidParamException("您已通过考试，无需补考！");
                    }
                }
                // 查询补考的记录List
                List<BExamRecord> repeatExamRecordList = examRecordList.stream().filter(examRecord -> examRecord.getType() == ExamRecordTypeEnum.REPEAT_EXAM).toList();

                // 3. 判断是否有补考进行中
                boolean hasRepeatExamIng = repeatExamRecordList.stream()
                        .anyMatch(record -> record.getStatus() == ExamRecordStatusEnum.ING);
                if (hasRepeatExamIng) {
                    CommonResponse<ExamTaskStartVo> commonResponse = CommonResponse.success();
                    commonResponse.setMsg("101");
                    return commonResponse;
                }

                // 4. 判断补考次数
                if (repeatExamRecordList.size() >= examTask.getMaxRepeatExamCount()) {
                    throw new InvalidParamException("您的补考次数已用完！");
                }
            }
        }


        // 查出试卷题目
        List<BExamPaperQuestion> examPaperQuestionList = examPaperQuestionService.lambdaQuery().eq(BExamPaperQuestion::getPaperId, examPaper.getId()).list();

        /**
         * 索引已保证
         * 当type=1时：每个(user_id, exam_task_id)只能有一条记录（无论状态如何）
         * 当status=0时：每个(user_id, exam_task_id)只能有一条记录（无论type如何）
         */
        // 组装考试数据
        BExamRecord examRecord = new BExamRecord();
        examRecord.setId(IdUtil.getSnowflakeNextId());
        examRecord.setExamTaskId(examTask.getId());
        examRecord.setPaperId(examTask.getPaperId());
        examRecord.setUserId(SpaceFusionStpUtil.getLoginId());
        examRecord.setStartTime(now);
        examRecord.setStatus(ExamRecordStatusEnum.ING);
        examRecord.setTotalQuestion(examPaper.getTotalQuestion());
        // 根据现在时间加上考试时长，计算最迟提交时间，外加10分钟
        LocalDateTime examEndTime = now.plusSeconds(examTask.getDuration());
        LocalDateTime maxSubmitTime = examEndTime.plusMinutes(10);
        examRecord.setMaxSubmitTime(maxSubmitTime);
        examRecord.setTotalScore(examPaper.getTotalScore());
        examRecord.setPassScore(examPaper.getPassScore());
        examRecord.setType(examRecordType);

        // 组装用户答题记录数据
        List<BExamAnswerRecord> examAnswerRecordList = new ArrayList<>();
        examPaperQuestionList.forEach(examPaperQuestion -> {
            BExamAnswerRecord examAnswerRecord = new BExamAnswerRecord();
            examAnswerRecord.setRecordId(examRecord.getId());
            examAnswerRecord.setOriginQuestionId(examPaperQuestion.getOriginQuestionId());
            examAnswerRecord.setPaperQuestionId(examPaperQuestion.getId());
            examAnswerRecord.setTitle(examPaperQuestion.getTitle());
            examAnswerRecord.setType(examPaperQuestion.getType());
            examAnswerRecord.setOptions(examPaperQuestion.getOptions());
            examAnswerRecord.setScore(examPaperQuestion.getScore());
            examAnswerRecord.setCorrectAnswer(examPaperQuestion.getAnswer());
            examAnswerRecord.setAnalysis(examPaperQuestion.getAnalysis());
            examAnswerRecord.setUserScore(BigDecimal.ZERO);
            examAnswerRecord.setUserId(SpaceFusionStpUtil.getLoginId());
            examAnswerRecord.setSort(examPaperQuestion.getSort());
            examAnswerRecordList.add(examAnswerRecord);
        });

        // 保存用户考试记录
        try {
            boolean save = examRecordService.save(examRecord);
            if (!save) {
                throw new InvalidParamException("考试开始失败！");
            }
        } catch (DuplicateKeyException e){
            log.error("存在正在进行中的考试，请去查看并继续考试！");
            CommonResponse<ExamTaskStartVo> commonResponseDup = CommonResponse.success();
            commonResponseDup.setMsg("101");
            return commonResponseDup;
        } catch (Exception e) {
            throw new InvalidParamException("考试开始失败！");
        }

        // 保存用户预答题记录
        boolean saveBatch = examAnswerRecordService.saveBatch(examAnswerRecordList);
        if(!saveBatch){
            throw new InvalidParamException("考试开始失败2！");
        }

        // 组装定时任务数据
        // 结束前5分钟
        LocalDateTime beforeEndTime = examEndTime.minusMinutes(5);
        saveBeforeEndData(examTask.getId(), beforeEndTime, examRecord.getId());

        ExamTaskStartVo examTaskStartVo = new ExamTaskStartVo();
        examTaskStartVo.setId(examRecord.getId());
        return CommonResponse.success(examTaskStartVo);
    }

    private void saveBeforeEndData(Long taskId, LocalDateTime beforeEndTime, Long recordId) {
        // 保存通知数据
        BExamTaskNotify examTaskNotify = null;
        examTaskNotify = new BExamTaskNotify();
        examTaskNotify.setExamTaskId(taskId);
        examTaskNotify.setNotifyType(ExamTaskNotifyTypeEnum.BEFORE_END);
        examTaskNotify.setNotifyTime(beforeEndTime);
        examTaskNotify.setStatus(ExamTaskNotifyStatusEnum.NOT_NOTIFY);
        examTaskNotify.setNotifyChannel(ExamTaskNotifyChannelEnum.DING_DING);
        examTaskNotify.setRetryCount(0L);
        examTaskNotify.setRecordId(recordId);
        boolean saveNotify = examTaskNotifyService.save(examTaskNotify);
        if(!saveNotify){
            throw new InvalidParamException("保存通知信息失败1");
        }

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> publish(Long id) {
        BExamTask examTask = this.lambdaQuery().eq(BExamTask::getId, id).one();
        if(Objects.isNull(examTask)){
            return CommonResponse.error("考试任务不存在");
        }
        if(ExamTaskStatusEnum.PUBLISHED.equals(examTask.getStatus())){
            return CommonResponse.error("考试任务已发布，请勿重复发布！");
        }
        boolean update = this.lambdaUpdate().eq(BExamTask::getId, id)
                .eq(BExamTask::getStatus, ExamTaskStatusEnum.UNPUBLISHED)
                .set(BExamTask::getStatus, ExamTaskStatusEnum.PUBLISHED)
                .set(BExamTask::getPublishUserId, SpaceFusionStpUtil.getLoginId()).update();
        if(!update){
            throw new InvalidParamException("考试任务发布失败！");
        }
        saveTaskNotify(examTask.getId(), examTask.getBeforeNotifyMinute(), examTask.getStartTime());
        saveTaskNotifyBeforeExamEnd(examTask.getId(), examTask.getEndTime());
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<Page<ExamUserPageVo>> listAllExamUserPage(QueryExamUserDTO dto) {
        // 1. 获取考试任务
        BExamTask examTask = this.lambdaQuery().eq(BExamTask::getId, dto.getExamTaskId()).one();
        if(Objects.isNull(examTask)){
            return CommonResponse.error("考试任务不存在！");
        }
        if(ExamTaskStatusEnum.UNPUBLISHED.equals(examTask.getStatus())){
            return CommonResponse.error("考试任务未发布！");
        }
        // 查试卷
        BExamPaper examPaper = examPaperService.lambdaQuery().eq(BExamPaper::getId, examTask.getPaperId()).one();
        // 从基础服务获取用户信息映射
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        if(StrUtil.isNotBlank(dto.getKeywords())) {
            // 根据keywords从userBasicInfoVoMap模糊查询用户名称
            List<UserBasicInfoVo> userBasicInfoVoList = userBasicInfoVoMap.values().stream().filter(userBasicInfoVo -> userBasicInfoVo.getNickname().contains(dto.getKeywords())).collect(Collectors.toList());
            if (CollectionUtil.isEmpty(userBasicInfoVoList)) {
                return CommonResponse.success(new Page<>());
            }
            List<Long> userIdList = userBasicInfoVoList.stream().map(UserBasicInfoVo::getId).collect(Collectors.toList());
            dto.setUserIdList(userIdList);
        }
        // 用在按部门
        if(Objects.nonNull(dto.getDeptId())){
            CommonResponse<Map<Long, List<UserBasicInfoVo>>> deptIdEmployeesInfoResponse = spaceFusionBasicFeignService.getDeptIdEmployeesInfo(Arrays.asList(dto.getDeptId()));
            Map<Long, List<UserBasicInfoVo>> employeesInfoMap = deptIdEmployeesInfoResponse.getInfo();
            // 获取map中所有用户id
            List<Long> userIdList = employeesInfoMap.values().stream().flatMap(List::stream).map(UserBasicInfoVo::getId).toList();
            dto.setUserIdList(userIdList);
        }
        // 根据条件传用户id列表
        List<BExamRecord> examRecordListByTaskId = examRecordService.lambdaQuery().eq(BExamRecord::getExamTaskId, examTask.getId()).list();
        ExamQueryExamUserTypeEnum queryType = dto.getQueryType();
        // 创建一个List，将examRecordList存在的用户放进去，已考试用户列表
        List<Long> examUserIdList = examRecordListByTaskId.stream().map(BExamRecord::getUserId).distinct().toList();
        // 创建一个List，将examRecordList存在的，并且是已及格，已及格用户列表
        List<Long> passedUserIdList = examRecordListByTaskId.stream().filter(examRecord -> Objects.nonNull(examRecord.getWhetherPass()) && examRecord.getWhetherPass()).map(BExamRecord::getUserId).distinct().toList();
        // 创建一个List，将examRecordList存在的，并且是未及格，未及格用户列表
        List<Long> failedUserIdList = examRecordListByTaskId.stream().filter(examRecord -> Objects.nonNull(examRecord.getWhetherPass()) && !examRecord.getWhetherPass()).map(BExamRecord::getUserId).distinct().toList();
        // 创建一个List，将userIdList存在，examRecordList不存在的，未参加考试用户列表
        String joinUserIds = examTask.getJoinUserIds();
        List<Long> userIdListFromJson = JacksonUtil.jsonToList(joinUserIds, Long.class);
        List<Long> notJoinUserIdList = userIdListFromJson.stream().filter(userId -> !examUserIdList.contains(userId)).toList();
        // 用在按部门
        // 主要是前端传参，去处理
        if(ExamQueryExamUserTypeEnum.PARTICIPATE.equals(queryType)){
            if(CollectionUtil.isNotEmpty(dto.getUserIdList())){
                // 获取examUserIdList中存在在dto.getUserIdList中的用户
                dto.setUserIdList(examUserIdList.stream().filter(userId -> dto.getUserIdList().contains(userId)).toList());
            } else {
                dto.setUserIdList(examUserIdList);
            }
        } else if (ExamQueryExamUserTypeEnum.PASS.equals(queryType)) {
            if(CollectionUtil.isNotEmpty(dto.getUserIdList())){
                dto.setUserIdList(passedUserIdList.stream().filter(userId -> dto.getUserIdList().contains(userId)).toList());
            } else {
                dto.setUserIdList(passedUserIdList);
            }
        } else if (ExamQueryExamUserTypeEnum.FAIL.equals(queryType)) {
            if(CollectionUtil.isNotEmpty(dto.getUserIdList())){
                dto.setUserIdList(failedUserIdList.stream().filter(userId -> dto.getUserIdList().contains(userId)).toList());
            } else {
                dto.setUserIdList(failedUserIdList);
            }
        } else if (ExamQueryExamUserTypeEnum.UNFINISHED.equals(queryType)) {
            if(CollectionUtil.isNotEmpty(dto.getUserIdList())){
                dto.setUserIdList(notJoinUserIdList.stream().filter(userId -> dto.getUserIdList().contains(userId)).toList());
            } else {
                dto.setUserIdList(notJoinUserIdList);
            }
        }
        // 用在按部门
        if((ExamQueryExamUserTypeEnum.VISIBLE_SCOPE.equals(queryType) || ExamQueryExamUserTypeEnum.PARTICIPATE.equals(queryType) || ExamQueryExamUserTypeEnum.PASS.equals(queryType)
                || ExamQueryExamUserTypeEnum.FAIL.equals(queryType)
                || ExamQueryExamUserTypeEnum.UNFINISHED.equals(queryType)) && CollectionUtil.isEmpty(dto.getUserIdList())){
            // 反返回size是0的page
            return CommonResponse.success(new Page<>(dto.getCurrent(), dto.getSize(), 0L));
        }
        // 通用
        Page<ExamUserPageVo> examUserPage= examTaskJoinUserService.listAllExamUserPage(dto);
        List<ExamUserPageVo> records = examUserPage.getRecords();
        if(CollectionUtil.isEmpty(records)){
            return CommonResponse.success(examUserPage);
        }
        List<Long> userIdList = records.stream().map(ExamUserPageVo::getUserId).toList();
        // 根据userIdList和taskId查询用户考试记录
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().eq(BExamRecord::getExamTaskId, examTask.getId()).in(BExamRecord::getUserId, userIdList).list();
        // 根据用户id分组并且是用户已经提交考试，并且得分最高的一条，如果没有则为null
        Map<Long, BExamRecord> examRecordMap = new HashMap<>();
        // 先按用户ID分组，取每组中得分最高的记录（可能为Optional.empty()）
        Map<Long, Optional<BExamRecord>> grouped = examRecordList.stream()
                .collect(Collectors.groupingBy(
                        BExamRecord::getUserId,
                        Collectors.maxBy(Comparator.comparing(BExamRecord::getUserScore))
                ));
        // 创建一个新的Map，将examRecordList每个人的补考次数放进去，根据ExamRecordTypeEnum统计,没补考的不用放进去
        Map<Long, Long> repeatCountMap = new HashMap<>();
        Map<Long, Long> examCountMap = new HashMap<>();
        examRecordList.forEach(examRecord -> {
            if(examRecord.getType().equals(ExamRecordTypeEnum.REPEAT_EXAM)){
                repeatCountMap.put(examRecord.getUserId(), repeatCountMap.getOrDefault(examRecord.getUserId(), 0L) + 1);
            }
            examCountMap.put(examRecord.getUserId(), examCountMap.getOrDefault(examRecord.getUserId(), 0L) + 1);
        });
        // 将Optional<BExamRecord>转换为实际的BExamRecord或null
        grouped.forEach((userId, optionalRecord) ->
                examRecordMap.put(userId, optionalRecord.orElse(null)));
        records.forEach(examUserPageVo -> {
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(examUserPageVo.getUserId());
            examUserPageVo.setNickname(Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null);
            examUserPageVo.setDeptId(Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getDeptId() : null);
            examUserPageVo.setTaskTitle(examTask.getTitle());
            BExamRecord bExamRecord = examRecordMap.get(examUserPageVo.getUserId());
            if(Objects.nonNull(bExamRecord)){
                examUserPageVo.setScore(bExamRecord.getUserScore());
                examUserPageVo.setPassScore(bExamRecord.getPassScore());
                examUserPageVo.setDuration(bExamRecord.getDuration());
                examUserPageVo.setWhetherPass(bExamRecord.getWhetherPass());
                examUserPageVo.setStartTime(bExamRecord.getStartTime());
                examUserPageVo.setSubmitTime(bExamRecord.getSubmitTime());
                examUserPageVo.setTotalScore(bExamRecord.getTotalScore());
            } else {
                examUserPageVo.setTotalScore(examPaper.getTotalScore());
            }
            Long repeatCount = repeatCountMap.get(examUserPageVo.getUserId());
            examUserPageVo.setRepeatExamCount(repeatCount == null ? 0L : repeatCount);
            examUserPageVo.setExamCount(examCountMap.getOrDefault(examUserPageVo.getUserId(), 0L));
        });
        return CommonResponse.success(examUserPage);
    }

    @Override
    public CommonResponse<?> reSendMsgToExamUser(ExamSendMsgToUserDTO dto) {
        // 获取任务
        BExamTask examTask = this.lambdaQuery().eq(BExamTask::getId, dto.getExamTaskId()).one();
        if(Objects.isNull(examTask)){
            return CommonResponse.error("考试任务不存在！");
        }
        if(ExamTaskStatusEnum.UNPUBLISHED.equals(examTask.getStatus())){
            return CommonResponse.error("考试任务未发布！");
        }
        String joinUserIds = examTask.getJoinUserIds();
        List<Long> userIdList = JacksonUtil.jsonToList(joinUserIds, Long.class);
        if (CollectionUtil.isEmpty(userIdList)) {
            return CommonResponse.error("考试任务人员范围中无参与用户！");
        }
        List<Long> dtoUserIdList = dto.getUserIdList();
        // 查找dtoUserIdList在userIdList中不存在的用户（即不在任务人员名单范围内的用户）
        List<Long> notJoinUserIdList = dtoUserIdList.stream().filter(userId -> !userIdList.contains(userId)).toList();
        if(CollectionUtil.isNotEmpty(notJoinUserIdList)){
            CommonResponse<Map<Long, UserBasicInfoVo>> userBasicAllMapResponse = spaceFusionBasicFeignService.getBasicInfoAll();
            Map<Long, UserBasicInfoVo> userBasicInfoVoAllMap = userBasicAllMapResponse.getInfo();
            List<UserBasicInfoVo> notJoinUserList = notJoinUserIdList.stream()
                    .map(userId -> userBasicInfoVoAllMap.get(userId))
                    .filter(Objects::nonNull)
                    .toList();
            return CommonResponse.errorMsg(notJoinUserList.stream().map(UserBasicInfoVo::getNickname).collect(Collectors.joining(",")) + "用户不存在当前考试的人员名单范围中！");
        }
        boolean success = examTaskNotifyService.sendExamNotifyCard(examTask, null, dtoUserIdList, ExamTaskNotifyTypeEnum.MANUAL_REMIND);
        if(!success){
            return CommonResponse.error("发送钉钉卡片消息失败！");
        }
        return CommonResponse.success();
    }

    @Override
    public Page<ExamTaskAnalysisPageVo> listAnalysisReportPage(QueryExamTaskAnalysisDTO dto) {
        return examTaskMapper.listAnalysisReportPage(dto);
    }

    @Override
    public CommonResponse<ExamDetailVo> detail(Long id) {
        // 查询任务
        BExamTask examTask = this.lambdaQuery().eq(BExamTask::getId, id).one();
        if(Objects.isNull(examTask)){
            return CommonResponse.error("考试任务不存在！");
        }
        // 查询试卷
        BExamPaper examPaper = examPaperService.lambdaQuery().eq(BExamPaper::getId, examTask.getPaperId()).one();
        if(Objects.isNull(examPaper)){
            return CommonResponse.error("考试任务关联的试卷不存在，请联系管理员！");
        }
        ExamDetailVo examDetailVo = new ExamDetailVo();
        BeanUtil.copyProperties(examTask, examDetailVo);
        examDetailVo.setTotalQuestion(examPaper.getTotalQuestion());
        examDetailVo.setPassScore(examPaper.getPassScore());
        examDetailVo.setTotalScore(examPaper.getTotalScore());
        // 查询所有考试
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().eq(BExamRecord::getExamTaskId, examTask.getId()).eq(BExamRecord::getUserId, SpaceFusionStpUtil.getLoginId()).list();
        if(CollectionUtil.isNotEmpty(examRecordList)){
            // 获取是否有正在进行的考试
            Optional<BExamRecord> first = examRecordList.stream().filter(examRecord -> ExamRecordStatusEnum.ING.equals(examRecord.getStatus())).findFirst();
            if(first.isPresent()){
                examDetailVo.setHasInProgressExam(true);
                examDetailVo.setExamIngRecordId(first.get().getId());
            }
            // 是否有已经提交的考试
            Optional<BExamRecord> submit = examRecordList.stream().filter(examRecord -> ExamRecordStatusEnum.SUBMIT.equals(examRecord.getStatus())).findFirst();
            if(submit.isPresent()){
                examDetailVo.setHadExam(true);
            }
            // 获取最高分
            BExamRecord maxExamRecord = examRecordList.stream().filter(bExamRecord -> Objects.nonNull(bExamRecord.getUserScore())).max(Comparator.comparing(BExamRecord::getUserScore)).orElse(null);

            // 是否已通过
            examDetailVo.setWhetherPass(examRecordList.stream().anyMatch(bExamRecord -> Objects.nonNull(bExamRecord.getWhetherPass()) && bExamRecord.getWhetherPass()));

            // 当前用户是否需要补考，需根据是都需要补考，补考范围判断
            if(Objects.nonNull(maxExamRecord)) {
                examDetailVo.setUserNeedRepeatExam(whetherUserRepeatExam(examDetailVo.getNeedRepeatExam(), examDetailVo.getRepeatExamScopeType(), maxExamRecord.getWhetherPass(), examDetailVo.getHadExam(), maxExamRecord.getStatus(), examDetailVo.getRepeatExamEndTime()));
            } else {
                examDetailVo.setUserNeedRepeatExam(whetherUserRepeatExamNoExam(examDetailVo.getNeedRepeatExam(), examDetailVo.getRepeatExamScopeType(), examDetailVo.getEndTime(), examDetailVo.getRepeatExamEndTime()));
            }
        } else {
            examDetailVo.setUserNeedRepeatExam(whetherUserRepeatExamNoExam(examDetailVo.getNeedRepeatExam(), examDetailVo.getRepeatExamScopeType(), examDetailVo.getEndTime(), examDetailVo.getRepeatExamEndTime()));
        }

        // 获取补考次数
        long repeatCount = examRecordList.stream().filter(examRecord -> ExamRecordTypeEnum.REPEAT_EXAM.equals(examRecord.getType())).count();
        examDetailVo.setUserRepeatExamCount(repeatCount);
        return CommonResponse.success(examDetailVo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> withdraw(Long id) {
        // 校验是否存在
        BExamTask examTask = this.lambdaQuery().eq(BExamTask::getId, id).eq(BExamTask::getDeleteFlag, false).one();
        if(Objects.isNull(examTask)){
            throw new InvalidParamException("考试任务不存在");
        }
        if(!ExamTaskStatusEnum.PUBLISHED.equals(examTask.getStatus())){
            throw new InvalidParamException("考试任务未发布，不能撤回");
        }
        // 考试任务已结束不能撤回 也就是PUBLISHED和时间已结束的考试
        if(examTask.getEndTime().isBefore(LocalDateTime.now())){
            throw new InvalidParamException("考试任务已结束，不能撤回");
        }
        // 获取所有的examRecord
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().eq(BExamRecord::getExamTaskId, examTask.getId()).list();
        // 转成id List
        List<Long> examRecordIdList = examRecordList.stream().map(BExamRecord::getId).toList();
        // 撤回
        boolean withdrawResult = this.lambdaUpdate().eq(BExamTask::getId, id)
                .eq(BExamTask::getStatus, ExamTaskStatusEnum.PUBLISHED)
                .set(BExamTask::getStatus, ExamTaskStatusEnum.UNPUBLISHED)
                .set(BExamTask::getUpdateTime, LocalDateTime.now())
                .set(BExamTask::getUpdateUserId, SpaceFusionStpUtil.getLoginId()).update();
        if(!withdrawResult){
            throw new InvalidParamException("撤回失败");
        }
        // 删除用户考试记录
        examRecordService.lambdaUpdate().eq(BExamRecord::getExamTaskId, examTask.getId()).remove();
        if(CollectionUtil.isNotEmpty(examRecordIdList)) {
            examAnswerRecordService.lambdaUpdate().in(BExamAnswerRecord::getRecordId, examRecordIdList).remove();
        }
        // 删除考试通知
        examTaskNotifyService.lambdaUpdate().eq(BExamTaskNotify::getExamTaskId, examTask.getId()).remove();
        return CommonResponse.success();
    }

    private void saveJoinUser(BExamTask examTask, List<Long> joinUserIdList) {
        if(Objects.isNull(joinUserIdList) || joinUserIdList.isEmpty()){
            return;
        }
        List<RExamTaskJoinUser> rExamTaskJoinUsers = joinUserIdList.stream().map(id -> {
            RExamTaskJoinUser rExamTaskJoinUser = new RExamTaskJoinUser();
            rExamTaskJoinUser.setUserId(id);
            rExamTaskJoinUser.setExamTaskId(examTask.getId());
            return rExamTaskJoinUser;
        }).collect(Collectors.toList());
        boolean saveBatch = examTaskJoinUserService.saveBatch(rExamTaskJoinUsers);
        if(!saveBatch){
            throw new InvalidParamException("保存参加考试人信息失败！");
        }
    }
}
