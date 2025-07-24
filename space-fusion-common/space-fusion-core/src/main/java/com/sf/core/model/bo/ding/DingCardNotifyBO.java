package com.sf.core.model.bo.ding;

import cn.hutool.core.lang.hash.Hash;
import com.sf.core.constant.SystemCodeGlobalConstant;
import com.sf.core.model.enums.DingCardTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DingCardNotifyBO {

    /**
     * 卡片类型
     */
    @NotNull
    private DingCardTypeEnum cardType;

    /**
     * 卡片信息Map
     */
    @NotBlank
    private Map<String,String> cardInfoMap;

    /**
     * 接收人的钉钉ID
     */
    @NotEmpty
    private List<String> receiverDingIds;

    @NotBlank
    private String systemCode;

    @NotNull
    private Long dataId;

    public DingCardNotifyBO(DingCardTypeEnum cardType, Map<String, String> cardInfoMap, List<String> receiverDingIds) {
        this.cardType = cardType;
        this.cardInfoMap = cardInfoMap;
        this.receiverDingIds = receiverDingIds;
    }

    public static DingCardNotifyBO make(DingCardTypeEnum dingCardTypeEnum, Map<String,String> cardInfoMap, List<String> receiverDingIds) {
        return  new DingCardNotifyBO(dingCardTypeEnum,cardInfoMap,receiverDingIds);
    }

    public static DingCardNotifyBO makeOA(DingCardTypeEnum dingCardTypeEnum, Map<String,String> cardInfoMap, List<String> receiverDingIds,Long dataId) {
        return  new DingCardNotifyBO(dingCardTypeEnum,cardInfoMap,receiverDingIds, SystemCodeGlobalConstant.SYSTEM_OA,dataId);
    }
}
