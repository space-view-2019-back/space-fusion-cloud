package com.ht.cloud.service;

import com.ht.cloud.enums.ExamTaskNotifyTypeEnum;
import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.model.entity.BExamTask;
import com.ht.cloud.model.entity.BExamTaskNotify;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-12
 */
public interface IBExamTaskNotifyService extends IService<BExamTaskNotify> {
    boolean sendExamNotifyCard(BExamTask examTask, BExamRecord examRecord, List<Long> dingIdList, ExamTaskNotifyTypeEnum notifyType);

    boolean sendNotExamSuccessNotifyCard(BExamTask examTask, List<Long> dingIdList, String content);
}
