package com.ht.cloud.model.bo;

import lombok.Data;

@Data
public class RegexBO implements Comparable<RegexBO> {
    private Integer offset;                // 偏移量
    private Integer length;                // 长度
    private String fixedValue;             // 固定值

    // 构造器
    public RegexBO() {
        super();
    }

    // 重新排序
    @Override
    public int compareTo(RegexBO p) {
        if (this.offset != p.offset) {
            return this.offset - p.offset;
        } else {
            return this.offset.compareTo(p.offset);
        }
    }
}
