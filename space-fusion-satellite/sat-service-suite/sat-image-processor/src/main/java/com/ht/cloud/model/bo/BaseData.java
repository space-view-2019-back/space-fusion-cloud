package com.ht.cloud.model.bo;

import com.ht.cloud.util.BigDecimalUtil;

import java.math.BigDecimal;

public abstract class BaseData {

    public String getFolder(BigDecimal lastTime) {
        BigDecimal times = getUtcTime(lastTime);
        if (getImageTime().longValue() - lastTime.longValue() > 30 * 60) {
            times = getUtcTime();
        }
        return DateUtil.formatByDefault(times.longValue() * 1000, "yyyyMMdd_HHmmss");
    }

    public BigDecimal getUtcTime() {
        return getUtcTime(getImageTime());
    }

    public BigDecimal getUtcTime(BigDecimal lastTime) {
        return BigDecimalUtil.add(BigDecimal.valueOf(1341100800), lastTime);
    }

    public abstract BigDecimal getImageTime();

}
