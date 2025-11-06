package com.sf.biz.model.bo;

import com.sf.biz.model.enums.DataProcessTypeEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class CallbackData {

   private DataProcessTypeEnum processTypeEnum;

   private OperationTypeEnum operationType;

   private Map<Long, DiffJsonData> diffJsonDataMap;

   public  static String makeData(DataProcessTypeEnum processTypeEnum, OperationTypeEnum operationType, Map<Long, DiffJsonData> diffJsonDataMap){
      return JacksonUtil.toJsonString( new CallbackData(processTypeEnum,operationType,diffJsonDataMap));
   }

}
