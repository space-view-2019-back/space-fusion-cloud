package com.ht.cloud.model.bo.plan;

import com.ht.cloud.config.valid.ValidPlan;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class EqualPlanBO {
    private String filed;

    private String val;

    public EqualPlanBO(String filed, String val) {
        this.filed = filed;
        this.val = val;
    }

    public static EqualPlanBO make(String filed, String val) {
        return new EqualPlanBO(filed, val);
    }
}
