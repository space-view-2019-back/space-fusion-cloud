package com.ht.cloud.service.impl;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.model.entity.BExamPaperQuestionTypeOrder;
import com.ht.cloud.dao.mapper.BExamPaperQuestionTypeOrderMapper;
import com.ht.cloud.service.IBExamPaperQuestionTypeOrderService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

/**
 * <p>
 * 每张试卷的题型排序优先级表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-16
 */
@Service
public class BExamPaperQuestionTypeOrderServiceImpl extends ServiceImpl<BExamPaperQuestionTypeOrderMapper, BExamPaperQuestionTypeOrder> implements IBExamPaperQuestionTypeOrderService {
    /**
     * 获取默认类型排序数据
     */
    public List<BExamPaperQuestionTypeOrder> getDefaultTypeOrderDataList(Long paperId) {

        // 从ExamQuestionTypeEnum获取所有类型，除了简答题
        ExamQuestionTypeEnum[] questionTypes = ExamQuestionTypeEnum.values();
        List<ExamQuestionTypeEnum> questionTypeList = Arrays.stream(questionTypes)
                .filter(t -> t != ExamQuestionTypeEnum.ESSAY)
                .toList();

        //组装数据
        List<BExamPaperQuestionTypeOrder> questionTypeOrderList = IntStream.range(0, questionTypeList.size())
                .mapToObj(i -> {
                    BExamPaperQuestionTypeOrder questionTypeOrder = new BExamPaperQuestionTypeOrder();
                    questionTypeOrder.setPaperId(paperId);
                    questionTypeOrder.setType(questionTypeList.get(i)); // 通过索引获取类型
                    questionTypeOrder.setSort(i + 1); // 直接使用索引计算排序值
                    return questionTypeOrder;
                }).toList();

        return questionTypeOrderList;
    }

    /**
     * 批量保存
     * @param entityList
     * @return
     */
    public boolean saveBatchData(List<BExamPaperQuestionTypeOrder> entityList) {
        return super.saveBatch(entityList, entityList.size());
    }

    /**
     * 删除批量再保存
     * @param paperId
     * @param entityList
     * @return
     */
    public boolean updateData(Long paperId, List<BExamPaperQuestionTypeOrder> entityList) {
        this.lambdaUpdate().eq(BExamPaperQuestionTypeOrder::getPaperId, paperId).remove();
        return super.saveBatch(entityList, entityList.size());
    }
}
