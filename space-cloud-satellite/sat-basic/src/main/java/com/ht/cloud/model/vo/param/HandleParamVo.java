package com.ht.cloud.model.vo.param;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.enums.ParamTypeEnum;
import com.ht.cloud.model.enums.ProcIdTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class HandleParamVo {

    /**
     * 参数ID
     */
    private Long id;

    /**
     * 参数名
     */
    @JsonProperty(value = "para_name")
    private String paraName;

    /**
     * 处理描述
     */
    @JsonProperty(value = "proc_desc")
    private String procDesc;

    /**
     * 处理方法（放在procDesc之后等待其先初始化）
     */
    @JsonProperty(value = "proc_id")
    private Long procId;


    private ParamTypeEnum paramType;

    public HandleParamVo(Long id, ParamTypeEnum paramType) {
        this.id = id;
        this.paramType = paramType;
    }

    public static HandleParamVo makeHandle(Long id, ParamTypeEnum paramType) {
       return new HandleParamVo(id, paramType);
    }
}
