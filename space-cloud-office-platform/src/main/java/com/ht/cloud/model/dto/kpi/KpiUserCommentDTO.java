package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.enums.KpiCommentSubmitTypeEnum;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * KPI指标数据传输对象
 */
@Data
public class KpiUserCommentDTO {

    /**
     * 明细记录ID
     */
    @NotNull(message = "明细记录ID不能为空")
    private Long id;

    /**
     * 评语
     */
    @Size(max = 1000, message = "评语长度不能超过1000个字符")
    private String comment;

    /**
     * 附件列表List
     */
    private List<String> attachmentList;

    /**
     * 权重评分列表
     */
    @Valid
    @NotEmpty(message = "权重评分列表不能为空")
    List<KpiUserCommentWeightDTO> commentWeightList;

    /**
     * 评分状态 只能传 1: 草稿 或 2: 已评估
     */
    @NotNull(message = "评分状态不能为空")
    private KpiUserKpiDetailStatusEnum status;

    /**
     * 提交评分类型 0: 提交 1: 测试计算
     */
    private KpiCommentSubmitTypeEnum submitType = KpiCommentSubmitTypeEnum.COMMIT;

    public void valid() {
        if(KpiCommentSubmitTypeEnum.COMMIT.equals(submitType)){
            if(StrUtil.isBlank(comment)){
                throw new InvalidParamException("评语不能为空");
            }
        }
    }
} 