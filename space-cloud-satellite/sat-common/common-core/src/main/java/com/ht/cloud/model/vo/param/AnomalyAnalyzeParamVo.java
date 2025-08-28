package com.ht.cloud.model.vo.param;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;


@Data
@NoArgsConstructor
public class AnomalyAnalyzeParamVo {

    /**
     * 工程值
     */
    private Double param_value;

    /**
     * 星上时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSS", timezone = "GMT+8")
    private Timestamp satellite_time;

    /**
     * b_param表id
     */
    private Long param_id;


    /**
     * 参数名
     */
    private String para_name;

    /**
     * 参数代号
     */
    private String para_code;

    public AnomalyAnalyzeParamVo(Double param_value, Timestamp satellite_time, Long param_id, String para_name, String para_code) {
        this.param_value = param_value;
        this.satellite_time = satellite_time;
        this.param_id = param_id;
        this.para_name = para_name;
        this.para_code = para_code;
    }

}
