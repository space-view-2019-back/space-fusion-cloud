package com.sf.biz.model.bo;

import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiffJsonData {

    /**
     * 操作类型
     */
    private OperationTypeEnum operationType;

    /**
     * json 数据
     */
    private Map<String,Object> jsonData;


    public DiffJsonData(OperationTypeEnum operationType) {
        this.operationType = operationType;
        this.jsonData = new HashMap<>();;
    }

    public  static DiffJsonData makeCreate(){
        return new DiffJsonData(OperationTypeEnum.CREATE);
    }

    public  static DiffJsonData makeEdit( Map<String, Object> editMap){
        return new DiffJsonData(OperationTypeEnum.UPDATE, editMap);
    }

    public  static DiffJsonData makeDelete(){
        return new DiffJsonData(OperationTypeEnum.DELETE);
    }

    public  static DiffJsonData makeNormal(){
        return new DiffJsonData(OperationTypeEnum.NORMAL);
    }

    public  static DiffJsonData NULL( ){
        return null;
    }

    public  String toJson( ){
        return JacksonUtil.toJsonString(this);
    }

}
