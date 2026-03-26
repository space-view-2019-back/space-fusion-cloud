package com.ht.cloud.model.bo.algCalc;

/**
 * 参数映射填充结果，描述本次 fillParamObject 中各字段的填充情况。
 */
public class FillResult {

    private final int filledCount;
    private final int totalCount;

    public FillResult(int filledCount, int totalCount) {
        this.filledCount = filledCount;
        this.totalCount = totalCount;
    }

    /**
     * 所有映射字段均填充成功
     */
    public boolean isComplete() {
        return filledCount == totalCount;
    }

    /**
     * 至少有一个字段被填充
     */
    public boolean hasAny() {
        return filledCount > 0;
    }

    /**
     * 无任何字段被填充（当前行完全无效）
     */
    public boolean isEmpty() {
        return filledCount == 0;
    }

    public int getFilledCount() {
        return filledCount;
    }

    public int getTotalCount() {
        return totalCount;
    }
}
