package com.ht.cloud.model.vo.zte;


import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Data
@AllArgsConstructor
public class ZteBatchTleDataVo {

    private EmptyData code;

    private List<TleData> bo;

    public ZteBatchTleDataVo() {
        this.code = new EmptyData();
        this.bo = new ArrayList<>();
    }

    @Data
    public static class EmptyData {
        private String message = "Success";
        private String code = "0000";

        public static EmptyData error(String message) {
            EmptyData emptyData = new EmptyData();
            emptyData.setCode("9999");
            emptyData.setMessage(message);
            return emptyData;
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TleData {

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.UTC_PATTERN, timezone = "GMT+8")
        private LocalDateTime epoch;

        private List<String> tle;

        public static TleData makeEty(LocalDateTime epoch,String satId, String line1, String line2) {
            return  new TleData(epoch.minusHours(8),List.of(satId,line1,line2));
        }
    }

    public static ZteBatchTleDataVo error(String message) {
        ZteBatchTleDataVo zteBatchTleDataVo = new ZteBatchTleDataVo();
        zteBatchTleDataVo.setCode(EmptyData.error(message));
        return zteBatchTleDataVo;

    }

    public void addData(LocalDateTime epoch,String satId, String line1, String line2) {
        this.bo.add(TleData.makeEty(epoch,satId,line1,line2));
    }


}
