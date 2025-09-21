package com.ht.cloud.model.dto.kpi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.exception.InvalidParamException;
import lombok.Data;

@Data
public class QueryKpiUserKpiDetailDTO extends Page<Object> {
    /**
     * 是否评论自己
     */
    private Boolean whetherCommentSelf = false;

    /**
     * 是否评论别人
     */
    private Boolean whetherCommentOthers = false;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 校验方法
     */
    public void valid() {
        // 两个是否只能有一个是true
        if (whetherCommentSelf && whetherCommentOthers) {
            throw new InvalidParamException("是否评论自己和是否评论别人不能同时为true，请联系管理员！");
        }
        // 必须有一个是true
        if (!whetherCommentSelf && !whetherCommentOthers) {
            throw new InvalidParamException("是否评论自己和是否评论别人不能同时为false，请联系管理员！");
        }
    }
} 