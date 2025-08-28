package com.ht.cloud.forest.ait.model.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BParamData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;


@Data
public class ParamQueryResponse {

    private int code;
    private Map<String, DataNode> data; // key 是时间戳字符串
    private String msg;
    private int totalRecords;

    @Data
    public static class DataNode {
        private List<ParamItem> paramList;
    }

    @Data
    public static class ParamItem {
        private String stm_bin;
        private String stm_code;

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSS", timezone = "GMT+8")
        private Timestamp stm_itime;
        private String stm_name;
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSS", timezone = "GMT+8")
        private Timestamp stm_stime;
        private double stm_value;
        private Long stm_guid;
        private String stm_valuedesc;

        public BParamData transData(){
            BParamData paramData = new BParamData();
            paramData.setParamId(this.stm_guid);
            paramData.setParamValue(stm_value);
            paramData.setParamValueDetail(stm_valuedesc);
            paramData.setRawValue(stm_bin);
            paramData.setInsertTime(stm_itime);
            paramData.setSatelliteTime(stm_itime);

            return paramData;
        };
    }
} 