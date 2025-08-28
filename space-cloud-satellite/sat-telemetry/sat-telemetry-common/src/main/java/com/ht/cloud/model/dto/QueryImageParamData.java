package com.ht.cloud.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description: 遥测参数查询条件类
 * @author: JiachengLai
 * @create: 2023-07-01
 **/

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryImageParamData {

    private LocalDateTime startTime;

    private LocalDateTime endTime;

}
