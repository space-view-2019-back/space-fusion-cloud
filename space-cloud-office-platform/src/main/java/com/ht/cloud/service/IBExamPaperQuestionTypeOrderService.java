package com.ht.cloud.service;

import com.ht.cloud.model.entity.BExamPaperQuestionTypeOrder;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 * 每张试卷的题型排序优先级表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-16
 */
public interface IBExamPaperQuestionTypeOrderService extends IService<BExamPaperQuestionTypeOrder> {

    /**
     * 获取默认类型排序数据
     */
    List<BExamPaperQuestionTypeOrder> getDefaultTypeOrderDataList(Long paperId);

    /**
     * 批量保存
     * @param entityList
     * @return
     */
    boolean saveBatchData(List<BExamPaperQuestionTypeOrder> entityList);


    /**
     * 删除批量再保存
     * @param paperId
     * @param entityList
     * @return
     */
    boolean updateData(Long paperId, List<BExamPaperQuestionTypeOrder> entityList);
}
