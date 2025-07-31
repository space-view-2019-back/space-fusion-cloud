package com.ht.cloud.model.dto.exam;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.enums.ExamPaperMultipleQuestionTypeEnum;
import com.ht.cloud.enums.ExamPaperStatusEnum;
import com.ht.cloud.enums.ExamPaperTypeEnum;
import com.ht.cloud.enums.ExamRepeatScopeTypeEnum;
import com.ht.cloud.enums.ExamTaskStatusEnum;
import com.ht.cloud.enums.ExamTaskTypeEnum;
import com.ht.cloud.model.entity.BExamPaper;
import com.ht.cloud.model.entity.BExamTask;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 添加考试题库
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Data
@NoArgsConstructor
public class SaveExamTaskDTO {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 考试标题
     */
    @NotBlank(message = "考试标题不能为空")
    @Size(max = 50, message = "考试标题长度不能超过50")
    private String title;

    /**
     * 关联试卷
     */
    @NotNull(message = "关联试卷不能为空")
    private Long paperId;


    /**
     * 考试周期开始时间
     */
    @NotNull(message = "考试周期开始时间不能为空")
    private LocalDateTime startTime;

    /**
     * 考试周期结束时间
     */
    @NotNull(message = "考试周期结束不能为空")
    private LocalDateTime endTime;

    /**
     * 参加考试用户 idList
     */
    @NotEmpty(message = "参加考试用户不能为空")
    private List<Long> joinUserIdList;

    /**
     * 提前提醒分钟
     */
    @Min(value = 0, message = "提前提醒分钟不能小于0")
    private Long beforeNotifyMinute;

    /**
     * 是否需要补考
     */
    @NotNull(message = "是否需要补考不能为空")
    private Boolean needRepeatExam;

    /**
     * 补考范围
     */
    private ExamRepeatScopeTypeEnum repeatExamScopeType;

    /**
     * 最多补考次数
     */
    @Min(value = 0, message = "最多补考次数不能小于0")
    private Long maxRepeatExamCount;

    /**
     * 考试类型
     */
    @NotNull(message = "考试类型不能为空")
    private ExamTaskTypeEnum type;

    /**
     * 考试分类id
     */
    @NotNull(message = "考试分类不能为空")
    private Long categoryId;

    /**
     * 补考结束时间
     */
    private LocalDateTime repeatExamEndTime;

    public void validData(){
        if(needRepeatExam){
            if(Objects.isNull(repeatExamScopeType)){
                throw new InvalidParamException("补考范围不能为空");
            }
            if(Objects.isNull(maxRepeatExamCount)){
                throw new InvalidParamException("最多补考次数不能为空");
            }
            if(Objects.isNull(repeatExamEndTime)){
                throw new InvalidParamException("补考结束时间不能为空");
            }
        }
        // 考试类型只支持线上考试
        if(!ExamTaskTypeEnum.ONLINE_EXAM.equals(type)){
            throw new InvalidParamException("目前考试类型只支持线上考试");
        }
    }


    public BExamTask transEty(Long paperDuration) {
        String joinUserIds = null;
        if(CollectionUtil.isNotEmpty(joinUserIdList)){
            // 转换成String List
            joinUserIds = JacksonUtil.toJsonString(joinUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            joinUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }
        BExamTask bExamTask = new BExamTask();
        bExamTask.setTitle(title);
        bExamTask.setPaperId(paperId);
        bExamTask.setStartTime(startTime);
        bExamTask.setEndTime(endTime);
        bExamTask.setStatus(ExamTaskStatusEnum.UNPUBLISHED);
        bExamTask.setCreateTime(LocalDateTime.now());
        bExamTask.setUpdateTime(LocalDateTime.now());
        bExamTask.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        bExamTask.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        bExamTask.setBeforeNotifyMinute(beforeNotifyMinute);
        bExamTask.setJoinUserIds(joinUserIds);
        bExamTask.setDeleteFlag(false);
        bExamTask.setNeedRepeatExam(needRepeatExam);
        bExamTask.setRepeatExamScopeType(repeatExamScopeType);
        bExamTask.setMaxRepeatExamCount(maxRepeatExamCount);
        bExamTask.setType(type);
        bExamTask.setCategoryId(categoryId);
        bExamTask.setRepeatExamEndTime(repeatExamEndTime);
        // 使用开始和结束时间计算考试时长（分钟）
        bExamTask.setDuration(paperDuration);
        return bExamTask;
    }

    public BExamTask transUpdateEty(Long paperDuration) {
        String joinUserIds = null;
        if(CollectionUtil.isNotEmpty(joinUserIdList)){
            // 转换成String List
            joinUserIds = JacksonUtil.toJsonString(joinUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            joinUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }
        BExamTask bExamTask = new BExamTask();
        bExamTask.setId(id);
        bExamTask.setTitle(title);
        bExamTask.setPaperId(paperId);
        bExamTask.setStartTime(startTime);
        bExamTask.setEndTime(endTime);
        bExamTask.setUpdateTime(LocalDateTime.now());
        bExamTask.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        bExamTask.setBeforeNotifyMinute(beforeNotifyMinute);
        bExamTask.setJoinUserIds(joinUserIds);
        bExamTask.setNeedRepeatExam(needRepeatExam);
        bExamTask.setRepeatExamScopeType(repeatExamScopeType);
        bExamTask.setMaxRepeatExamCount(maxRepeatExamCount);
        bExamTask.setType(type);
        bExamTask.setCategoryId(categoryId);
        bExamTask.setRepeatExamEndTime(repeatExamEndTime);
        bExamTask.setDuration(paperDuration);
        return bExamTask;
    }
}
