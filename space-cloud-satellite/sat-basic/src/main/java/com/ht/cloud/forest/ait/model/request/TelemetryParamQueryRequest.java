package com.ht.cloud.forest.ait.model.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
public class TelemetryParamQueryRequest {

    private String start;
    private String end;
    private int limit = 1000;
    private int offset = 1;
    private int stmFlag = 48;  //实时48，延时49
    private int instructRelevancy = 1;
    private List<ParamInfo> paramList;
    private int valueFlag = 0;
    private String setVersion="";

    public TelemetryParamQueryRequest(String start, String end) {
        this.start = start;
        this.end = end;
    }

    @Data
    // 静态内部类表示 paramList 中的元素
    public static class ParamInfo {
        private String paramCode;
        private long satelliteID;
    }

    public void addOffset() {
        offset++;
    }

} 