package com.ht.cloud.model.vo.total;

import com.ht.cloud.model.entity.BAisTotal;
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
public class ShipReceiveDetailVo {

    private String keyName;

    private Long keyId;

    private List<ShipReceiveInfoVo> receiveInfoVoList;

    public ShipReceiveDetailVo(String keyName, Long keyId) {
        this.keyName = keyName;
        this.keyId = keyId;
        this.receiveInfoVoList = new ArrayList<>();
    }


    public void addReceiveInfo(String desc, BAisTotal aisTotal) {
        this.receiveInfoVoList.add(new ShipReceiveInfoVo(keyName + "-" + desc, aisTotal.getAisTotal()));
    }

    public void addReceiveInfo(String desc, Integer aisTotal) {
        this.receiveInfoVoList.add(new ShipReceiveInfoVo(keyName + "-" + desc, aisTotal));
    }
}
