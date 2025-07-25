package com.ht.cloud.model.bo;

import com.ht.cloud.model.enums.SecretKeyStatusEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class SecretKey implements Serializable {
    /**
     *
     */
    private static final long serialVersionUID = 1L;

    private Integer status;

    private String key;

    private List<Long> satIdList;

    public SecretKey(String key) {
        super();
        this.status = SecretKeyStatusEnum.NORMAL.getStatus();
        this.key = key;
        this.satIdList = new ArrayList<>();
    }
}
