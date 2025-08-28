package com.ht.cloud.model.dto;

import cn.hutool.core.collection.CollectionUtil;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class PageDTO<T> {

    private static final long serialVersionUID = 1L;

    /**
     * 每页大小
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    protected long pageSize = 1000;

    /**
     * 当前页码
     */
    protected long currentPage = 1;

    /**
     * 是否还有下一页
     */
    protected boolean hasNext = false;


    /**
     * 是否还有下一页
     */
    protected List<T> records = new ArrayList<>();

    /**
     * 分页SQL
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    protected String limitSql;

    public void calcHasNext() {
        this.hasNext = CollectionUtil.isNotEmpty(records);
    }

    public void setRecords(List<T> records) {
        this.records = records;
        calcHasNext();
    }
}
