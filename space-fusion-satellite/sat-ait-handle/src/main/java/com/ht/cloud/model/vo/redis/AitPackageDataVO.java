package com.ht.cloud.model.vo.redis;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.util.ServiceUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AitPackageDataVO {


    /**
     * 卫星标识
     */
    private Long starCode;

    /**
     * 包代号
     */
    private String tmPkgCode;

    /**
     * 采集时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN)
    private LocalDateTime gatherTime;


    private String  tmPkgHeadData;

    /**
     *  头数据
     */
    private TmPkgHeadData  tmPkgHead;

    /**
     *  遥测包数据
     */
    private String tmPkgData;

    private String[] tmPkg;
    public  void transData() {
        setTmPkg( StrUtil.split(tmPkgData,2));
        setTmPkgHead(JacksonUtil.parseObject(tmPkgHeadData, TmPkgHeadData.class));
        this.tmPkgHeadData = "";
    }

    @Data
    public static class TmPkgHeadData {
        /**
         * 版本号
         */
        private Integer version;

        /**
         * 数据类型
         */
        private Integer type;

        /**
         * 副标志
         */
        private Integer auxiliaryGuidFlag;
        /**
         * 包标识
         */
        private String applicationProcessDiscern;

        /**
         * 分段标志
         */
        private Integer splitFlag;

        /**
         *  序号统计
         */
        private Integer sequenceCount;

        /**
         * 包长度
         */
        private Integer packageLength;

        /**
         *  报警次数
         */
        private Integer alertCount;


    }
}
