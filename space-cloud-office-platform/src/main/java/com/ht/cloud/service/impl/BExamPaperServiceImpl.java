package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.model.entity.BExamPaper;
import com.ht.cloud.dao.mapper.BExamPaperMapper;
import com.ht.cloud.model.entity.BExamQuestion;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.ht.cloud.model.vo.exam.ExamPaperShowBankDetailVo;
import com.ht.cloud.model.vo.exam.ExamPaperShowBankVo;
import com.ht.cloud.service.IBExamPaperService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBExamQuestionBankService;
import com.ht.cloud.service.IBExamQuestionService;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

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
                Map<ExamQuestionTypeEnum, ExamPaperShowBankDetailVo> examPaperShowBankDetailVoMap = new HashMap<>();
                examPaperShowBankDetailVoMap.put(ExamQuestionTypeEnum.SINGLE_CHOICE, new ExamPaperShowBankDetailVo().setNum(singleNum));
                examPaperShowBankDetailVoMap.put(ExamQuestionTypeEnum.MULTIPLE_CHOICE, new ExamPaperShowBankDetailVo().setNum(multipleNum));
                examPaperShowBankDetailVoMap.put(ExamQuestionTypeEnum.JUDGMENT, new ExamPaperShowBankDetailVo().setNum(judgmentNum));
                examPaperShowBankDetailVoMap.put(ExamQuestionTypeEnum.FILL_BLANK, new ExamPaperShowBankDetailVo().setNum(fillBlankNum));
                examPaperShowBankDetailVoMap.put(ExamQuestionTypeEnum.ESSAY, new ExamPaperShowBankDetailVo().setNum(essayNum));
                examPaperShowBankVo.setExamPaperShowBankDetailVoMap(examPaperShowBankDetailVoMap);
                examPaperShowBankVoList.add(examPaperShowBankVo);
            }
        });
        return CommonResponse.success(examPaperShowBankVoList);
    }
}
