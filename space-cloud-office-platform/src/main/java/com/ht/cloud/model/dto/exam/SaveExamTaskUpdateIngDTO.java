package com.ht.cloud.model.dto.exam;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.ExamRepeatScopeTypeEnum;
import com.ht.cloud.enums.ExamTaskStatusEnum;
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
public class SaveExamTaskUpdateIngDTO {

    /**
     * 主键id
     */
    @NotNull(message = "主键id不能为空")
    private Long id;

    /**
     * 考试标题
     */
    @NotBlank(message = "考试标题不能为空")
    @Size(max = 50, message = "考试标题长度不能超过50")
    private String title;


    /**
     * 参加考试用户 idList
     */
    @NotEmpty(message = "参加考试用户不能为空")
    private List<Long> joinUserIdList;


    public BExamTask transUpdateEty() {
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
        bExamTask.setCreateTime(LocalDateTime.now());
        bExamTask.setUpdateTime(LocalDateTime.now());
        bExamTask.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        bExamTask.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        bExamTask.setJoinUserIds(joinUserIds);
        return bExamTask;
    }
}
