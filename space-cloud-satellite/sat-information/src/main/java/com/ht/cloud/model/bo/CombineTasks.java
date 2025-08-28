package com.ht.cloud.model.bo;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CombineTasks implements Serializable {
    /**
     *
     */
    private static final long serialVersionUID = 1L;


    /**
     * 运营商 HY-寰宇
     */
    private String provider;


    /**
     * 合并任务ID
     */
    @NotNull(message = "合并任务ID必填")
    private Long combineId;


    /**
     * 待合并任务ID
     */
    @NotEmpty(message = "合并任务ID必填")
    private List<Long> taskIds;

}
