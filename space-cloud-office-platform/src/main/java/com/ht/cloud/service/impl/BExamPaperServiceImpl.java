package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.RandomUtil;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.dto.exam.ExamPaperBankQuestionPickConfigDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperSwitchStatusDTO;
import com.ht.cloud.model.entity.BExamPaper;
import com.ht.cloud.dao.mapper.BExamPaperMapper;
import com.ht.cloud.model.entity.BExamPaperQuestion;
import com.ht.cloud.model.entity.BExamQuestion;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.ht.cloud.model.entity.BLevelDict;
import com.ht.cloud.model.vo.exam.ExamPaperShowBankDetailVo;
import com.ht.cloud.model.vo.exam.ExamPaperShowBankVo;
import com.ht.cloud.service.IBExamPaperQuestionService;
import com.ht.cloud.service.IBExamPaperService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBExamQuestionBankService;
import com.ht.cloud.service.IBExamQuestionService;
import com.ht.cloud.service.IBLevelDictService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * <p>
 * 试卷表 (独立实体) 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Service
public class BExamPaperServiceImpl extends ServiceImpl<BExamPaperMapper, BExamPaper> implements IBExamPaperService {

    @Autowired
    private IBExamQuestionBankService examQuestionBankService;

    @Autowired
    private IBExamQuestionService examQuestionService;

    @Autowired
    private IBExamPaperQuestionService examPaperQuestionService;

    @Autowired
    private IBLevelDictService levelDictService;

    @Override
    public CommonResponse<List<ExamPaperShowBankVo>> listBankData() {

        List<BExamQuestion> examQuestionList = examQuestionService.lambdaQuery().eq(BExamQuestion::getDeleteFlag, false).list();
        if(CollectionUtil.isEmpty(examQuestionList)){
            return CommonResponse.success(new ArrayList<>());
        }
        List<Long> bankIdList = examQuestionList.stream().map(BExamQuestion::getBankId).distinct().toList();
        // 查询题库名称
        List<BExamQuestionBank> examQuestionBankList = examQuestionBankService.lambdaQuery().in(BExamQuestionBank::getId, bankIdList).list();
        // 题库Map groupBy examQuestionBankList id对应对象
        Map<Long, BExamQuestionBank> bankIdMap = examQuestionBankList.stream().collect(Collectors.toMap(BExamQuestionBank::getId, BExamQuestionBank -> BExamQuestionBank));
        // 题目Map groupBy不同bankId成为map
        Map<Long, List<BExamQuestion>> questionIdMap = examQuestionList.stream().collect(Collectors.groupingBy(BExamQuestion::getBankId));

        List<ExamPaperShowBankVo> examPaperShowBankVoList = new ArrayList<>();
        // 遍历bankIdMap
        questionIdMap.forEach((bankId, examQuestionListIn) -> {
            if(CollectionUtil.isNotEmpty(examQuestionListIn)){
                // groupBy不同的type，统计数量
                Map<ExamQuestionTypeEnum, Long> typeCountMap = examQuestionListIn.stream().collect(Collectors.groupingBy(BExamQuestion::getType, Collectors.counting()));
                ExamPaperShowBankVo examPaperShowBankVo = new ExamPaperShowBankVo();
                examPaperShowBankVo.setId(bankId);
                examPaperShowBankVo.setExamBankName(bankIdMap.get(bankId).getName());
                Long singleNum = Optional.ofNullable(typeCountMap.get(ExamQuestionTypeEnum.SINGLE_CHOICE)).orElse(0L);
                Long multipleNum = Optional.ofNullable(typeCountMap.get(ExamQuestionTypeEnum.MULTIPLE_CHOICE)).orElse(0L);
                Long judgmentNum = Optional.ofNullable(typeCountMap.get(ExamQuestionTypeEnum.JUDGMENT)).orElse(0L);
                Long fillBlankNum = Optional.ofNullable(typeCountMap.get(ExamQuestionTypeEnum.FILL_BLANK)).orElse(0L);
                Long essayNum = Optional.ofNullable(typeCountMap.get(ExamQuestionTypeEnum.ESSAY)).orElse(0L);
                List<ExamPaperShowBankDetailVo> examPaperShowBankDetailVoList = new ArrayList<>();
                examPaperShowBankDetailVoList.add(new ExamPaperShowBankDetailVo().setQuestionType(ExamQuestionTypeEnum.SINGLE_CHOICE).setNum(singleNum));
                examPaperShowBankDetailVoList.add(new ExamPaperShowBankDetailVo().setQuestionType(ExamQuestionTypeEnum.MULTIPLE_CHOICE).setNum(multipleNum));
                examPaperShowBankDetailVoList.add(new ExamPaperShowBankDetailVo().setQuestionType(ExamQuestionTypeEnum.JUDGMENT).setNum(judgmentNum));
                examPaperShowBankDetailVoList.add(new ExamPaperShowBankDetailVo().setQuestionType(ExamQuestionTypeEnum.FILL_BLANK).setNum(fillBlankNum));
                examPaperShowBankDetailVoList.add(new ExamPaperShowBankDetailVo().setQuestionType(ExamQuestionTypeEnum.ESSAY).setNum(essayNum));
                examPaperShowBankVo.setDetailVoList(examPaperShowBankDetailVoList);
                examPaperShowBankVoList.add(examPaperShowBankVo);
            }
        });
        return CommonResponse.success(examPaperShowBankVoList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> saveData(SaveExamPaperDTO dto) {
        boolean isCreate = Objects.isNull(dto.getId());

        BLevelDict category = levelDictService.lambdaQuery().eq(BLevelDict::getId,dto.getCategoryId()).eq(BLevelDict::isDelete, false).eq(BLevelDict::getDictType, LevelDictTypeEnum.EXAM).one();
        if(category == null){
            throw new InvalidParamException("试卷分类不存在");
        }

        List<ExamPaperBankQuestionPickConfigDTO> bankQuestionPickConfigDTOList = dto.getBankQuestionPickConfigDTOList();
        List<ExamQuestionTypeEnum> examQuestionTypeEnumList = bankQuestionPickConfigDTOList.stream().map(ExamPaperBankQuestionPickConfigDTO::getQuestionType).distinct().toList();
        if(examQuestionTypeEnumList.size() != bankQuestionPickConfigDTOList.size()){
            throw new InvalidParamException("题库题目类型不能重复！");
        }
        List<BExamQuestion> examQuestionList = examQuestionService.lambdaQuery().in(BExamQuestion::getType, examQuestionTypeEnumList).eq(BExamQuestion::getDeleteFlag, false).list();
        if(CollectionUtil.isEmpty(examQuestionList)){
            throw new InvalidParamException("所有题库的题目都不存在！请检查！");
        }
        List<ExamQuestionTypeEnum> examQuestionListDistinct = examQuestionList.stream().map(BExamQuestion::getType).distinct().toList();
        if(examQuestionListDistinct.size() != examQuestionTypeEnumList.size()){
            // 找出不存在的题库类型
            List<ExamQuestionTypeEnum> notExistType = examQuestionTypeEnumList.stream().filter(type -> !examQuestionListDistinct.contains(type)).toList();
            throw new InvalidParamException("题库的题目类型不存在！请检查！" + notExistType);
        }
        // 题目Map groupBy不同type成为map
        Map<ExamQuestionTypeEnum, List<BExamQuestion>> questionIdMap = examQuestionList.stream().collect(Collectors.groupingBy(BExamQuestion::getType));
        // 类型Map bankQuestionPickConfigDTOList  groupBy不同type成为map
        Map<ExamQuestionTypeEnum, ExamPaperBankQuestionPickConfigDTO> questionPickConfigMap = bankQuestionPickConfigDTOList.stream().collect(Collectors.toMap(ExamPaperBankQuestionPickConfigDTO::getQuestionType, item -> item));
        // forEach questionPickConfigMap，按照数量随机，从questionIdMap中取出num数量的随机题目
        List<BExamPaperQuestion> examPaperQuestionList = new ArrayList<>();
        questionPickConfigMap.forEach((questionType, questionPickConfig) -> {
            List<BExamQuestion> questionList = questionIdMap.get(questionType);
            if(CollectionUtil.isNotEmpty(questionList)){
                Long num = questionPickConfig.getNum();
                List<BExamQuestion> randomQuestionList = RandomUtil.randomEleList(questionList, num.intValue());
                randomQuestionList.forEach(question -> {
                    BExamPaperQuestion examPaperQuestion = new BExamPaperQuestion();
                    examPaperQuestion.setOriginQuestionId(question.getId());
//                    examPaperQuestion.setPaperId(dto.getId());
                    examPaperQuestion.setScore(questionPickConfig.getOnceQuestionScore());
                    examPaperQuestion.setType(question.getType());
                    examPaperQuestion.setTitle(question.getTitle());
                    examPaperQuestion.setOptions(question.getOptions());
                    examPaperQuestion.setAnswer(question.getAnswer());
                    examPaperQuestion.setAnalysis(question.getAnalysis());
                    examPaperQuestion.setBankId(question.getBankId());
                    examPaperQuestionList.add(examPaperQuestion);
                });
            }
        });
        // 根据bankQuestionPickConfigDTOList计算总分
        BigDecimal totalScore = bankQuestionPickConfigDTOList.stream()
                .map(item -> new BigDecimal(item.getNum()).multiply(item.getOnceQuestionScore())).reduce(BigDecimal.ZERO, BigDecimal::add);
        // 根据bankQuestionPickConfigDTOList计算总题数
        Long totalQuestion = bankQuestionPickConfigDTOList.stream().mapToLong(ExamPaperBankQuestionPickConfigDTO::getNum).sum();
        // 计算及格分数不保留小数
        BigDecimal passLine = totalScore.multiply(dto.getPassLine()).setScale(0, RoundingMode.DOWN);

        if(isCreate){
            BExamPaper examPaper = dto.transEty();
            examPaper.setTotalScore(totalScore);
            examPaper.setTotalQuestion(totalQuestion);
            examPaper.setPassScore(passLine);
            boolean save = save(examPaper);
            if(!save){
                throw new InvalidParamException("保存失败1！");
            }
            examPaperQuestionList.forEach(examPaperQuestion -> {
                examPaperQuestion.setPaperId(examPaper.getId());
            });
            boolean saveBatch = examPaperQuestionService.saveBatch(examPaperQuestionList);
            if(!saveBatch){
                throw new InvalidParamException("保存失败2！");
            }
        } else {
            BExamPaper examPaper = dto.transUpdateEty();
            examPaper.setTotalScore(totalScore);
            examPaper.setTotalQuestion(totalQuestion);
            examPaper.setPassScore(passLine);
            boolean update = lambdaUpdate().update(examPaper);
            if(!update){
                throw new InvalidParamException("更新失败1！");
            }
            boolean remove = examPaperQuestionService.lambdaUpdate().eq(BExamPaperQuestion::getPaperId, dto.getId()).remove();
            if(!remove){
                throw new InvalidParamException("更新失败，旧数据删除失败！");
            }
            examPaperQuestionList.forEach(examPaperQuestion -> {
                examPaperQuestion.setPaperId(examPaper.getId());
            });
            boolean saveBatch = examPaperQuestionService.saveBatch(examPaperQuestionList);
            if(!saveBatch){
                throw new InvalidParamException("更新失败2！");
            }
        }
        return null;
    }

    @Override
    public CommonResponse<?> switchStatus(SaveExamPaperSwitchStatusDTO dto) {
        // 查询是否存在
        BExamPaper examPaperOld = this.lambdaQuery().eq(BExamPaper::getId, dto.getId()).eq(BExamPaper::getDeleteFlag, false).one();
        if(examPaperOld == null){
            throw new InvalidParamException("试卷不存在");
        }
        // 更新状态
        boolean update = lambdaUpdate().eq(BExamPaper::getId, dto.getId()).set(BExamPaper::getStatus, dto.getStatus()).update();
        if(!update){
            throw new InvalidParamException("更新失败！");
        }
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<?> deleteData(Long id) {
        // 查询是否存在
        BExamPaper examPaperOld = this.lambdaQuery().eq(BExamPaper::getId, id).eq(BExamPaper::getDeleteFlag, false).one();
        if(examPaperOld == null){
            throw new InvalidParamException("试卷不存在");
        }
        // 逻辑删除
        boolean update = lambdaUpdate().eq(BExamPaper::getId, id).set(BExamPaper::getDeleteFlag, true).update();
        if(!update){
            throw new InvalidParamException("删除失败");
        }
        return CommonResponse.success();
    }
}
