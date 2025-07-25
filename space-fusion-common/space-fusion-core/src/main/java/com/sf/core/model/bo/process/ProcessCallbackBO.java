package com.sf.core.model.bo.process;

import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessCallbackBO {

    /**
     * 模板类型
     */
    @NotNull
    private Long processId;

    /**
     * 回调数据(不做处理)
     */
    @NotBlank
    private String callbackData;

}
