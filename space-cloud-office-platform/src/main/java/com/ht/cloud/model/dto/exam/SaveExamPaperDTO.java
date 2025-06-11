package com.ht.cloud.model.dto.exam;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.ExamPaperMultipleQuestionTypeEnum;
import com.ht.cloud.enums.ExamPaperStatusEnum;
import com.ht.cloud.enums.ExamPaperTypeEnum;
import com.ht.cloud.model.entity.BExamPaper;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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
public class SaveExamPaperDTO {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 试卷名称
     */
    @NotBlank(message = "试卷名称不能为空")
    @Size(max = 50, message = "名称长度不能超过50")
    private String name;


    /**
     * 试卷类型
     */
    private ExamPaperTypeEnum type;

    /**
     * 多选题得分设置 0全部正确得分 1部分正确得分
     */
    private ExamPaperMultipleQuestionTypeEnum multipleQuestionType;


    /**
     * 考试时长（秒）
     */
    @NotNull(message = "考试时长不能为空")
    @Min(value = 0, message = "考试时长不能小于0")
    private Long duration;


    /**
     * 及格线
     */
    @NotNull(message = "及格线不能为空")
    @Min(value = 0, message = "及格线不能小于0")
    @Max(value = 1, message = "及格线不能大于1")
    private BigDecimal passLine;


    /**
     * 试卷选题类型详情
     */
    @NotEmpty(message = "试卷选题类型详情不能为空")
    @Size(min = 1, message = "试卷选题类型详情最少为一项")
    List<ExamPaperBankQuestionPickConfigDTO> bankQuestionPickConfigDTOList;


    /**
     * 题库idList
     */
    @NotEmpty(message = "题库idList不能为空")
    @Size(min = 1, message = "题库idList最少有一项")
    List<Long> bankIdList;


    public BExamPaper transEty() {

        String bankIds = null;
        if(CollectionUtil.isNotEmpty(bankIdList)){
            // 转换成String List
            bankIds = JacksonUtil.toJsonString(bankIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            bankIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        String pickBankConfig = null;
        if(CollectionUtil.isNotEmpty(bankIdList)){
            // 转换成String List
            pickBankConfig = JacksonUtil.toJsonString(bankQuestionPickConfigDTOList);
        } else {
            pickBankConfig = JacksonUtil.toJsonString(new ArrayList<>());
        }

        BExamPaper bExamPaper = new BExamPaper();
        bExamPaper.setName(name);
        bExamPaper.setDeleteFlag(false);
        bExamPaper.setCreateTime(LocalDateTime.now());
        bExamPaper.setUpdateTime(LocalDateTime.now());
        bExamPaper.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        bExamPaper.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        bExamPaper.setType(ExamPaperTypeEnum.RANDOM);
        bExamPaper.setMultipleQuestionType(ExamPaperMultipleQuestionTypeEnum.ALL_CORRECT);
        bExamPaper.setDuration(duration);
        bExamPaper.setPassLine(passLine);
        bExamPaper.setStatus(ExamPaperStatusEnum.ON);
        bExamPaper.setPickBankIds(bankIds);
        bExamPaper.setPickBankConfig(pickBankConfig);
        return bExamPaper;
    }

    public BExamPaper transUpdateEty() {

        String bankIds = null;
        if(CollectionUtil.isNotEmpty(bankIdList)){
            // 转换成String List
            bankIds = JacksonUtil.toJsonString(bankIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            bankIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        String pickBankConfig = null;
        if(CollectionUtil.isNotEmpty(bankIdList)){
            // 转换成String List
            pickBankConfig = JacksonUtil.toJsonString(bankQuestionPickConfigDTOList);
        } else {
            pickBankConfig = JacksonUtil.toJsonString(new ArrayList<>());
        }

        BExamPaper bExamPaper = new BExamPaper();
        bExamPaper.setId(id);
        bExamPaper.setName(name);
        bExamPaper.setUpdateTime(LocalDateTime.now());
        bExamPaper.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        bExamPaper.setDuration(duration);
        bExamPaper.setPassLine(passLine);
        bExamPaper.setPickBankIds(bankIds);
        bExamPaper.setPickBankConfig(pickBankConfig);
        return bExamPaper;
    }
}
