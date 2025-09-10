package com.ht.cloud.model.vo.file;

import com.ht.cloud.enums.CourseContentTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileShowVO {

    /**
     * 源文件名
     */
    private String srcName;

    /**
     * 文件类型
     */
    private CourseContentTypeEnum contentType;


    /**
     * 先文件名
     */
    private String fileKey;

}
