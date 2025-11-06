package com.sf.biz.model.vo.ding;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 合同节点关联钉钉实例
 */
@Data
@NoArgsConstructor
public class DingProcessVO {

    /**
     * 标题
     */
    private List<String> titleList;

    /**
     * 内容
     */
    private  List<List<String>>  dataList;

    public DingProcessVO(List<String> titleList) {
        this.titleList = titleList;
        this.dataList = new ArrayList<>();
    }
}
