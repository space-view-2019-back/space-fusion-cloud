package com.ht.cloud.model.vo.ef;

import com.ht.cloud.model.entity.BDataBlockType;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class EfDataBlockTypeVo {

    /**
     * 类型名称
     */
    private String name;

    /**
     * 某一数据块类型中的数据块条内容详情
     */
    private List<EfDataBlockTypeDetailVo> dataBlockTypeDetailList;

    public EfDataBlockTypeVo(String name) {
        this.name = name;
        this.dataBlockTypeDetailList = new ArrayList<>();
    }

    public static EfDataBlockTypeVo makeVo(BDataBlockType dataBlockType) {
        return new EfDataBlockTypeVo(dataBlockType.getName());
    }
}