package com.ht.cloud.controller;


import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.model.dto.exam.QueryExamAnswerRecordSortDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskAnalysisByDeptDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskAnalysisDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionOptionDTO;
import com.ht.cloud.model.entity.BExamAnswerRecord;
import com.ht.cloud.model.entity.BExamPaperQuestionTypeOrder;
import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.model.entity.BExamTask;
import com.ht.cloud.model.vo.exam.ExamAnalysisOptionVo;
import com.ht.cloud.model.vo.exam.ExamAnalysisQuestionVo;
import com.ht.cloud.model.vo.exam.ExamAnalysisVo;
import com.ht.cloud.model.vo.exam.ExamTaskAnalysisBaseByDeptVo;
import com.ht.cloud.model.vo.exam.ExamTaskAnalysisByDeptVo;
import com.ht.cloud.model.vo.exam.ExamTaskAnalysisPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskAnalysisBaseVo;
import com.ht.cloud.service.IBExamAnswerRecordService;
import com.ht.cloud.service.IBExamPaperQuestionTypeOrderService;
import com.ht.cloud.service.IBExamPaperService;
import com.ht.cloud.service.IBExamRecordService;
import com.ht.cloud.service.IBExamTaskService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ExamAnswerUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 考试统计管理控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "考试统计管理控制器", satellite = false)
@RequestMapping("/examReport")
public class ExamReportController {

    @Autowired
    private IBExamTaskService examTaskService;

    @Autowired
    private IBExamRecordService examRecordService;

    @Autowired
    private IBExamAnswerRecordService examAnswerRecordService;

    @Autowired
    private IBExamPaperService examPaperService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBExamPaperQuestionTypeOrderService examPaperQuestionTypeOrderService;

    /**
     * 任务问题分析
     * @return
     */
    @SatPermission(apiDesc = "任务问题分析", satellite = false)
    @PostMapping("/questionAnalysisReport")
    public CommonResponse<ExamAnalysisVo> questionAnalysis(@RequestParam(name = "taskId") Long taskId) {
        // 查询考试任务
        BExamTask examTask = examTaskService.lambdaQuery().eq(BExamTask::getId, taskId).one();
        if(Objects.isNull(examTask)){
            throw new InvalidParamException("考试任务不存在");
        }
        ExamAnalysisVo examAnalysisVo = new ExamAnalysisVo();
        examAnalysisVo.setTaskTitle(examTask.getTitle());
        // 查询所有考试记录
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().eq(BExamRecord::getExamTaskId, taskId).list();
        if(CollectionUtil.isEmpty(examRecordList)){
            examAnalysisVo.setAnalysisQuestionVoList(new ArrayList<>());
            return CommonResponse.success(examAnalysisVo);
        }
        List<Long> recordIdList = examRecordList.stream().map(BExamRecord::getId).toList();
        List<ExamAnalysisQuestionVo> analysisQuestionVoList = new ArrayList<>();
        // 查询所有的回答内容
        QueryExamAnswerRecordSortDTO queryExamAnswerRecordSortDTO = new QueryExamAnswerRecordSortDTO();
        queryExamAnswerRecordSortDTO.setRecordIdList(recordIdList);
        List<BExamAnswerRecord> examAnswerRecordList = examAnswerRecordService.listSort(queryExamAnswerRecordSortDTO);
        // 按照试卷题目id分组处理
        Map<Long, List<BExamAnswerRecord>> paperQuestionIdListMap = examAnswerRecordList.stream().collect(Collectors.groupingBy(BExamAnswerRecord::getPaperQuestionId));

        // forEach
        paperQuestionIdListMap.forEach((paperQuestionId, examAnswerRecordListIn) -> {
            ExamAnalysisQuestionVo analysisQuestionVo = new ExamAnalysisQuestionVo();
            // 获取考试题目
            BExamAnswerRecord examAnswerRecord = examAnswerRecordListIn.stream().findFirst().get();
            analysisQuestionVo.setQuestionType(examAnswerRecord.getType());
            analysisQuestionVo.setTitle(examAnswerRecord.getTitle());
            analysisQuestionVo.setCorrectAnswer(examAnswerRecord.getCorrectAnswer());
            analysisQuestionVo.setAnalysis(examAnswerRecord.getAnalysis());
            analysisQuestionVo.setSort(examAnswerRecord.getSort());

            // 获取选项，转换选项
            String options = examAnswerRecord.getOptions();
            // 判断单选和判断类型
            if(examAnswerRecord.getType() == ExamQuestionTypeEnum.SINGLE_CHOICE || examAnswerRecord.getType() == ExamQuestionTypeEnum.JUDGMENT){
                List<SaveExamQuestionOptionDTO>  saveExamQuestionOptionDTOList = ExamAnswerUtil.parseOptions(examAnswerRecord.getType(), options);
                // 开始统计单选判断的数据
                if(CollectionUtil.isNotEmpty(saveExamQuestionOptionDTOList)){
                    // 单选和判断
                    List<ExamAnalysisOptionVo> analysisOptionVoList = new ArrayList<>();
                    for (SaveExamQuestionOptionDTO saveExamQuestionOptionDTO : saveExamQuestionOptionDTOList) {
                        ExamAnalysisOptionVo analysisOptionVo = new ExamAnalysisOptionVo();
                        analysisOptionVo.setOptionKey(saveExamQuestionOptionDTO.getKey());
                        analysisOptionVo.setOptionValue(saveExamQuestionOptionDTO.getValue());
                        long count = examAnswerRecordListIn.stream().filter(examAnswerRecordIn -> saveExamQuestionOptionDTO.getKey().equals(examAnswerRecordIn.getUserAnswer())).count();
                        // 统计选择这一选项的数量
                        analysisOptionVo.setCount(count);
                        // 计算百分比
                        BigDecimal percentage = BigDecimal.ZERO;
                        if(examAnswerRecordListIn.size() != 0) {
                            percentage = new BigDecimal(analysisOptionVo.getCount()).divide(new BigDecimal(examAnswerRecordListIn.size()), 2, RoundingMode.HALF_UP);
                        }
                        analysisOptionVo.setPercentage(percentage);
                        analysisOptionVoList.add(analysisOptionVo);
                    }
                    analysisQuestionVo.setAnalysisOptionVoList(analysisOptionVoList);
                }
            }else if(examAnswerRecord.getType() == ExamQuestionTypeEnum.MULTIPLE_CHOICE){ // 判断多选类型
                List<SaveExamQuestionOptionDTO>  saveExamQuestionOptionDTOList = ExamAnswerUtil.parseOptions(examAnswerRecord.getType(), options);
                // 开始统计单选判断的数据
                if(CollectionUtil.isNotEmpty(saveExamQuestionOptionDTOList)){
                    // 多选
                    List<ExamAnalysisOptionVo> analysisOptionVoList = new ArrayList<>();
                    for (SaveExamQuestionOptionDTO saveExamQuestionOptionDTO : saveExamQuestionOptionDTOList) {
                        ExamAnalysisOptionVo analysisOptionVo = new ExamAnalysisOptionVo();
                        analysisOptionVo.setOptionKey(saveExamQuestionOptionDTO.getKey());
                        analysisOptionVo.setOptionValue(saveExamQuestionOptionDTO.getValue());
                        long count = examAnswerRecordListIn.stream().filter(examAnswerRecordIn ->
                                examAnswerRecordIn.getUserAnswer() != null &&
                                examAnswerRecordIn.getUserAnswer().contains(saveExamQuestionOptionDTO.getKey())).count();
                        // 统计选择这一选项的数量
                        analysisOptionVo.setCount(count);
                        // 计算百分比
                        BigDecimal percentage = BigDecimal.ZERO;
                        if(examAnswerRecordListIn.size() != 0) {
                            percentage = new BigDecimal(analysisOptionVo.getCount()).divide(new BigDecimal(examAnswerRecordListIn.size()), 2, RoundingMode.HALF_UP);
                        }
                        analysisOptionVo.setPercentage(percentage);
                        analysisOptionVoList.add(analysisOptionVo);
                    }
                    analysisQuestionVo.setAnalysisOptionVoList(analysisOptionVoList);
                }
            }
            // 总数
            long totalCount = examAnswerRecordListIn.size();
            // 正确总数
            long correctCount = examAnswerRecordListIn.stream().filter(BExamAnswerRecord::getIsCorrect).count();
            // 错误总数
            long errorCount = examAnswerRecordListIn.stream().filter(bExamAnswerRecord -> !bExamAnswerRecord.getIsCorrect()).count();
            // 正确率
            BigDecimal correctRate = BigDecimal.ZERO;
            if(totalCount != 0) {
                correctRate = new BigDecimal(correctCount).divide(new BigDecimal(totalCount), 2, RoundingMode.HALF_UP);
            }
            analysisQuestionVo.setCorrectRate(correctRate);
            // 错误率
            BigDecimal errorRate = BigDecimal.ZERO;
            if(totalCount != 0) {
                errorRate = new BigDecimal(errorCount).divide(new BigDecimal(totalCount), 2, RoundingMode.HALF_UP);
            }
            analysisQuestionVo.setErrorRate(errorRate);
            // 正确人数
            long correctUserCount = examAnswerRecordListIn.stream().filter(BExamAnswerRecord::getIsCorrect).map(BExamAnswerRecord::getUserId).distinct().count();
            analysisQuestionVo.setCorrectUserCount(correctUserCount);
            // 错误人数
            long errorUserCount = examAnswerRecordListIn.stream().filter(bExamAnswerRecord -> !bExamAnswerRecord.getIsCorrect()).map(BExamAnswerRecord::getUserId).distinct().count();
            analysisQuestionVo.setErrorUserCount(errorUserCount);

            analysisQuestionVoList.add(analysisQuestionVo);
        });

        if(CollectionUtil.isNotEmpty(analysisQuestionVoList)) {
            List<BExamPaperQuestionTypeOrder> examPaperQuestionTypeOrderList = examPaperQuestionTypeOrderService.lambdaQuery().eq(BExamPaperQuestionTypeOrder::getPaperId, examTask.getPaperId()).list();

            // 添加排序逻辑
            Map<ExamQuestionTypeEnum, Integer> questionTypeOrderMap = examPaperQuestionTypeOrderList.stream()
                    .collect(Collectors.toMap(
                            BExamPaperQuestionTypeOrder::getType,
                            BExamPaperQuestionTypeOrder::getSort,
                            (existing, replacement) -> existing
                    ));

            /* 创建一个 questionTypeOrderMap 映射，将题型类型（ExamQuestionTypeEnum）映射到它在 examPaperQuestionTypeOrderList 中的排序值
            使用 List.sort() 方法对 analysisQuestionVoList 进行排序：
            首先按照 examPaperQuestionTypeOrderList 中定义的题型顺序排序
            如果题型顺序相同，则按照每个题目的 sort 字段排序
            使用 Comparator.nullsLast() 确保 null 值被放在最后
            这样就实现了双重排序逻辑。*/
            analysisQuestionVoList.sort((vo1, vo2) -> {
                Integer sort1 = questionTypeOrderMap.getOrDefault(vo1.getQuestionType(), Integer.MAX_VALUE);
                Integer sort2 = questionTypeOrderMap.getOrDefault(vo2.getQuestionType(), Integer.MAX_VALUE);

                int typeOrderComparison = sort1.compareTo(sort2);
                if (typeOrderComparison != 0) {
                    return typeOrderComparison;
                }

                return Comparator.comparing(ExamAnalysisQuestionVo::getSort, Comparator.nullsLast(Comparator.naturalOrder()))
                        .compare(vo1, vo2);
            });
        }

        examAnalysisVo.setAnalysisQuestionVoList(analysisQuestionVoList);
        return CommonResponse.success(examAnalysisVo);
    }

    /**
     * 考试任务分析
     */
    @SatPermission(apiDesc = "考试任务分析", satellite = false)
    @PostMapping("/taskAnalysisReport")
    public CommonResponse<Page<ExamTaskAnalysisPageVo>> taskAnalysisReport(@RequestBody QueryExamTaskAnalysisDTO dto) {
        Page<ExamTaskAnalysisPageVo> examTaskAnalysisPageVoPage = examTaskService.listAnalysisReportPage(dto);
        List<ExamTaskAnalysisPageVo> records = examTaskAnalysisPageVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)){
            return CommonResponse.success(examTaskAnalysisPageVoPage);
        }
        List<Long> taskIdList = records.stream().map(ExamTaskAnalysisPageVo::getId).toList();
        // 查询所有考试记录
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().in(BExamRecord::getExamTaskId, taskIdList).list();
        if(CollectionUtil.isNotEmpty(examRecordList)){
            // 考试记录根据任务id进行分组
            Map<Long, List<BExamRecord>> examRecordMap = examRecordList.stream().collect(Collectors.groupingBy(BExamRecord::getExamTaskId));
            // 循环考试任务
            records.forEach(examTaskPageVo -> {
                List<BExamRecord> examRecordListIn = examRecordMap.get(examTaskPageVo.getId());
                if(CollectionUtil.isNotEmpty(examRecordListIn)){
                    // 反序列化
                    String joinUserIds = examTaskPageVo.getJoinUserIds();
                    List<Long> joinUserIdList = JacksonUtil.jsonToList(joinUserIds, Long.class);

                    ExamTaskAnalysisBaseVo examTaskAnalysisBaseVo = makeBaseAnalysisData(examRecordListIn, joinUserIdList);

                    examTaskPageVo.setPassedCount(examTaskAnalysisBaseVo.getPassedCount());
                    examTaskPageVo.setIncompleteCount(examTaskAnalysisBaseVo.getIncompleteCount());
                    examTaskPageVo.setPassRate(examTaskAnalysisBaseVo.getPassRate());
                    examTaskPageVo.setJoinRate(examTaskAnalysisBaseVo.getJoinRate());
                }
            });
        }
        return CommonResponse.success(examTaskAnalysisPageVoPage);
    }

    private ExamTaskAnalysisBaseVo makeBaseAnalysisData(List<BExamRecord> examRecordListIn, List<Long> joinUserIdList) {
        ExamTaskAnalysisBaseVo examTaskAnalysisBaseVo = new ExamTaskAnalysisBaseVo();
        // 过滤已及格记录
        List<BExamRecord> examRecordListPass = examRecordListIn.stream()
                .filter(bExamRecord -> joinUserIdList.contains(bExamRecord.getUserId()))
                .filter(bExamRecord -> Objects.nonNull(bExamRecord.getWhetherPass()) && bExamRecord.getWhetherPass()).toList();
        // 统计及格人数
        long passedCount = 0L;
        if(CollectionUtil.isNotEmpty(examRecordListPass)){
            passedCount = examRecordListPass.stream().map(BExamRecord::getUserId).distinct().count();
        }
        examTaskAnalysisBaseVo.setPassedCount(passedCount);
        // 拿出已参加人的userId List
        List<Long> userIdList = examRecordListIn.stream().filter(bExamRecord -> joinUserIdList.contains(bExamRecord.getUserId())).map(BExamRecord::getUserId).distinct().toList();

        // 计算未参加人数
        long incompleteCount = joinUserIdList.stream().filter(userId -> !userIdList.contains(userId)).count();
        examTaskAnalysisBaseVo.setIncompleteCount(incompleteCount);
        // 获取总参加人数
        long joinCount = joinUserIdList.size();
        // 计算合格率
        BigDecimal passRate = BigDecimal.ZERO;
        if(joinCount != 0) {
            passRate = new BigDecimal(passedCount).divide(new BigDecimal(joinCount), 2, RoundingMode.HALF_UP);
        }
        examTaskAnalysisBaseVo.setPassRate(passRate);
        // 参加率
        BigDecimal joinRate = BigDecimal.ZERO;
        if(joinCount != 0) {
            joinRate = new BigDecimal(userIdList.size()).divide(new BigDecimal(joinCount), 2, RoundingMode.HALF_UP);
        }
        examTaskAnalysisBaseVo.setJoinRate(joinRate);
        return examTaskAnalysisBaseVo;
    }

    /**
     * 对某个考试按部门统计
     */
    @SatPermission(apiDesc = "对某个考试按部门统计", satellite = false)
    @PostMapping("/taskAnalysisReportByDept")
    public CommonResponse<List<ExamTaskAnalysisByDeptVo>> taskAnalysisReportByDept(@RequestBody QueryExamTaskAnalysisByDeptDTO dto) {
        List<Long> deptIdList = dto.getDeptIdList();
        CommonResponse<Map<Long, List<UserBasicInfoVo>>> deptIdEmployeesInfoResponse = spaceFusionBasicFeignService.getDeptIdEmployeesInfo(deptIdList);
        Map<Long, List<UserBasicInfoVo>> employeesInfoMap = deptIdEmployeesInfoResponse.getInfo();
        // 获取map中所有用户id
        List<Long> userIdList = employeesInfoMap.values().stream().flatMap(List::stream).map(UserBasicInfoVo::getId).toList();
        // 查询所有考试记录
        Long examTaskId = dto.getExamTaskId();
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery()
                .eq(BExamRecord::getExamTaskId, examTaskId)
                .in(BExamRecord::getUserId, userIdList)
                .list();

        // 查询考试计划
        BExamTask examTask = examTaskService.lambdaQuery().eq(BExamTask::getId, examTaskId).one();

        List<ExamTaskAnalysisByDeptVo> examTaskAnalysisByDeptVoList = new ArrayList<>();
        if(CollectionUtil.isNotEmpty(examRecordList)){
            // 循环employeesInfoMap
            for (Map.Entry<Long, List<UserBasicInfoVo>> entry : employeesInfoMap.entrySet()) {
                Long deptId = entry.getKey();
                List<UserBasicInfoVo> userBasicInfoVoList = entry.getValue();
                // 从userBasicInfoVoList获取userIdList
                List<Long> userIdListIn = userBasicInfoVoList.stream().map(UserBasicInfoVo::getId).toList();
                // 从examRecordList中筛选出userIdListIn的数据
                List<BExamRecord> examRecordListIn = examRecordList.stream().filter(bExamRecord -> userIdListIn.contains(bExamRecord.getUserId())).toList();
                if(CollectionUtil.isNotEmpty(examRecordListIn)){
                    ExamTaskAnalysisByDeptVo examTaskAnalysisByDeptVo = new ExamTaskAnalysisByDeptVo();
                    // 反序列化
                    String joinUserIds = examTask.getJoinUserIds();
                    List<Long> joinUserIdList = JacksonUtil.jsonToList(joinUserIds, Long.class);
                    // joinUserIdList中筛选出userIdListIn有的用户
                    joinUserIdList = joinUserIdList.stream().filter(userId -> userIdListIn.contains(userId)).toList();

                    ExamTaskAnalysisBaseVo examTaskAnalysisBaseVo = makeBaseAnalysisData(examRecordListIn, joinUserIdList);

                    examTaskAnalysisByDeptVo.setPassedCount(examTaskAnalysisBaseVo.getPassedCount());
                    examTaskAnalysisByDeptVo.setIncompleteCount(examTaskAnalysisBaseVo.getIncompleteCount());
                    examTaskAnalysisByDeptVo.setPassRate(examTaskAnalysisBaseVo.getPassRate());
                    examTaskAnalysisByDeptVo.setJoinRate(examTaskAnalysisBaseVo.getJoinRate());

                    ExamTaskAnalysisBaseByDeptVo examTaskAnalysisBaseByDeptVo = makeExtAnalysisData(userIdListIn, examRecordListIn, joinUserIdList);

                    examTaskAnalysisByDeptVo.setVisibleScopeCount(Long.valueOf(joinUserIdList.size()));
                    examTaskAnalysisByDeptVo.setHadJoinExamCount(examTaskAnalysisBaseByDeptVo.getHadJoinExamCount());
                    examTaskAnalysisByDeptVo.setUnPassedCount(examTaskAnalysisBaseByDeptVo.getUnPassedCount());
                    examTaskAnalysisByDeptVo.setLowestScore(examTaskAnalysisBaseByDeptVo.getLowestScore());
                    examTaskAnalysisByDeptVo.setHighestScore(examTaskAnalysisBaseByDeptVo.getHighestScore());
                    examTaskAnalysisByDeptVo.setAverageScore(examTaskAnalysisBaseByDeptVo.getAverageScore());

                    examTaskAnalysisByDeptVo.setDeptId(deptId);
                    examTaskAnalysisByDeptVoList.add(examTaskAnalysisByDeptVo);
                }
            }
        }
        return CommonResponse.success(examTaskAnalysisByDeptVoList);
    }

    private ExamTaskAnalysisBaseByDeptVo makeExtAnalysisData(List<Long> userIdListIn, List<BExamRecord> examRecordListIn, List<Long> joinUserIdList) {
        // 先处理examRecordListIn，只有这个部门下面的以及需要参加考试的人才需要
        examRecordListIn = examRecordListIn.stream().filter(bExamRecord -> joinUserIdList.contains(bExamRecord.getUserId())).toList();

        ExamTaskAnalysisBaseByDeptVo examTaskAnalysisBaseByDeptVo = new ExamTaskAnalysisBaseByDeptVo();
        // 可见范围
        examTaskAnalysisBaseByDeptVo.setVisibleScopeCount(Long.valueOf(userIdListIn.size()));
        // 拿出已参加人的userId List
        List<Long> userIdJoinList = examRecordListIn.stream().map(BExamRecord::getUserId).distinct().toList();
        examTaskAnalysisBaseByDeptVo.setHadJoinExamCount(Long.valueOf(userIdJoinList.size()));
        // 不及格userIdList
        List<Long> unPassedUserIdList = examRecordListIn.stream().filter(bExamRecord -> Objects.nonNull(bExamRecord.getWhetherPass()) && !bExamRecord.getWhetherPass()).map(BExamRecord::getUserId).distinct().toList();
        // 及格userIdList
        List<Long> passedUserIdList = examRecordListIn.stream().filter(bExamRecord -> Objects.nonNull(bExamRecord.getWhetherPass()) && bExamRecord.getWhetherPass()).map(BExamRecord::getUserId).distinct().toList();
        // unPassedUserIdList去掉passedUserIdList存在的，才是真正不及格人List
        unPassedUserIdList = unPassedUserIdList.stream().filter(userId -> !passedUserIdList.contains(userId)).toList();
        examTaskAnalysisBaseByDeptVo.setUnPassedCount(Long.valueOf(unPassedUserIdList.size()));
        // 获取最高分
        BExamRecord maxExamRecord = examRecordListIn.stream().filter(bExamRecord -> Objects.nonNull(bExamRecord.getUserScore())).max(Comparator.comparing(BExamRecord::getUserScore)).orElse(null);
        if(Objects.nonNull(maxExamRecord)){
            examTaskAnalysisBaseByDeptVo.setHighestScore(maxExamRecord.getUserScore());
        } else  {
            examTaskAnalysisBaseByDeptVo.setHighestScore(BigDecimal.ZERO);
        }
        // 获取最低分
        BExamRecord minExamRecord = examRecordListIn.stream().filter(bExamRecord -> Objects.nonNull(bExamRecord.getUserScore())).min(Comparator.comparing(BExamRecord::getUserScore)).orElse(null);
        if(Objects.nonNull(minExamRecord)){
            examTaskAnalysisBaseByDeptVo.setLowestScore(minExamRecord.getUserScore());
        } else  {
            examTaskAnalysisBaseByDeptVo.setLowestScore(BigDecimal.ZERO);
        }
        // 分别获取不同用户的最高分
        Map<Long, BigDecimal> maxScoreMap = examRecordListIn.stream()
                .filter(bExamRecord -> Objects.nonNull(bExamRecord.getUserScore()))
                .collect(Collectors.toMap(
                        BExamRecord::getUserId,
                        BExamRecord::getUserScore,
                        (existing, replacement) -> existing.max(replacement) // 保留较高的分数
                ));
        // 计算平均分（避免空指针和精度问题）
        BigDecimal averageScore = BigDecimal.ZERO;
        if (!maxScoreMap.isEmpty()) {
            BigDecimal sum = maxScoreMap.values().stream()
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            averageScore = sum.divide(
                    BigDecimal.valueOf(maxScoreMap.size()),
                    2,
                    RoundingMode.HALF_UP
            );
        }
        examTaskAnalysisBaseByDeptVo.setAverageScore(averageScore);
        return examTaskAnalysisBaseByDeptVo;
    }

}
