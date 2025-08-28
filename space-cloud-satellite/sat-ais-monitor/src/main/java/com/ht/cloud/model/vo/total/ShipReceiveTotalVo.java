package com.ht.cloud.model.vo.total;

import cn.hutool.core.collection.CollectionUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@Data
@NoArgsConstructor
public class ShipReceiveTotalVo {

    private List<String> labelList;

    private List<ShipReceiveDetailVo> detailList;

    public ShipReceiveTotalVo(List<String> labelList) {
        this.labelList = labelList;
        this.detailList = new ArrayList<>();
    }

    public void addDetailVo(String label, ShipReceiveDetailVo receiveDetailVo) {
        if (CollectionUtil.isEmpty(this.labelList)) {
            this.detailList = new ArrayList<>();
            this.labelList = new ArrayList<>();
        }
        labelList.add(label);
        detailList.add(receiveDetailVo);
    }
}
