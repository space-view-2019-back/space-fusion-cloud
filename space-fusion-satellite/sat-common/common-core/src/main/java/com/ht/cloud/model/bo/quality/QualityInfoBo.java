package com.ht.cloud.model.bo.quality;


import com.ht.cloud.model.enums.QualityTypeEnum;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class QualityInfoBo {

    /**
     * 类型
     */
    private List<QualityTypeEnum> typeList = new ArrayList<>();

    public static String getTime(Timestamp insertTime) {
        return DateUtil.formatByDefault(insertTime);
    }

    public static String getTime(LocalDateTime insertTime) {
        return DateUtil.formatByDefault(insertTime);
    }

    public String toJson() {
        return JacksonUtil.toJsonString(this);
    }
}
