package com.ht.cloud.model.bo;

import com.ht.cloud.model.vo.TelemetryParseConfig;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @program: sat-manager-cloud
 * @description: 遥测帧回放配置
 * @author: JiachengLai
 * @create: 2022-04-13
 **/
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FramePlaybackConfig {

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * OBS桶名称（用于OBS回放）
     */
    private String bucketName;

    /**
     * OBS文件路径（用于OBS回放）
     */
    private String obsFilePath;

    /**
     * 文件路径（用于文件回放）
     */
    private String filePath;

    /**
     * 解析内容（用于数据回放）
     */
    private String hexData;

    /**
     * 帧回放间隔
     */
    @Builder.Default
    private Integer interval = 0;

    /**
     * 遥测帧解析配置
     */
    private TelemetryParseConfig parseConfig;

    /**
     * 是否删除源文件
     */
    @Builder.Default
    private Boolean removeSourceFile = false;

    /**
     * 构建根据String回放的配置
     */
    public static FramePlaybackConfig makeStringConfig(Long satelliteId,
                                                       String hexData, Integer interval,
                                                       TelemetryParseConfig parseConfig) {
        return FramePlaybackConfig.builder()
                .satelliteId(satelliteId)
                .hexData(hexData)
                .interval(interval)
                .parseConfig(parseConfig)
                .build();
    }

    /**
     * 部件数据回放
     *
     * @param satelliteId
     * @param parseConfig
     * @return
     */
    public static FramePlaybackConfig makeStringConfig(Long satelliteId,
                                                       TelemetryParseConfig parseConfig) {
        return FramePlaybackConfig.builder()
                .satelliteId(satelliteId)
                .parseConfig(parseConfig)
                .build();
    }

    /**
     * 构建根据Dat回放的配置
     */
    public static FramePlaybackConfig makeDatConfig(Long satelliteId,
                                                    String filePath, Boolean removeSourceFile,
                                                    Integer interval,
                                                    TelemetryParseConfig parseConfig) {
        return FramePlaybackConfig.builder()
                .satelliteId(satelliteId)
                .filePath(filePath)
                .removeSourceFile(removeSourceFile)
                .interval(interval)
                .parseConfig(parseConfig)
                .build();
    }

    /**
     * 构建根据OBS中Dat回放的配置
     */
    public static FramePlaybackConfig makeOBSDatConfig(Long satelliteId,
                                                       String bucketName, String obsFilePath,
                                                       Integer interval,
                                                       TelemetryParseConfig parseConfig) {
        return FramePlaybackConfig.builder()
                .satelliteId(satelliteId)
                .bucketName(bucketName)
                .obsFilePath(obsFilePath)
                .interval(interval)
                .parseConfig(parseConfig)
                .build();
    }
}
