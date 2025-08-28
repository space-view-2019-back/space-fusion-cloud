package com.ht.cloud.model.bo;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.ais.AisExtractConfig;
import com.ht.cloud.model.bo.ais.AisExtractResult;
import com.ht.cloud.model.entity.BAisHistory;
import com.ht.cloud.model.entity.RAisPushHistory;
import com.ht.cloud.model.enums.AisPushChannelEnum;
import com.ht.cloud.model.enums.AisPushStatusEnum;
import com.ht.cloud.utils.AisExtractUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@NoArgsConstructor
public class AisCxwDataHandle {
    private AisExtractConfig aisExtractConfig;
    private BAisHistory cxyHistory;
    private String fileName;
    private int AIS_BIN_LENGTH = 6;
    private File outFile;

    //!AIVDM,1,1,,A,;3fIsl1uIsGmfJR6?4F8cl100000,0*79<CR><LF>
    /**
     * 数据说明{时间搓,!AIVDM,[报文条数（1-9）][本条报文的序列数][连续报文的识别码][AIS的信道指示为“A”或“B”,当不提供频道识别时，本数据为空][AIS报文][填充比特数][检验字段][语句结束标志]}
     * 目前只需要填充{时间搓}{AIS报文}{填充比特数}{检验字段}
     */
    private String AIS_DATA_FMT = "AIVDM,1,1,,,%s,%s";

    // 2,1153612428,!AIVDM,1,1,,A,;3fIsl1uIsGmfJR6?4F8cl100000,0*79<CR><LF>
    /**
     * 2, 这个是消息类型
     */
    private String AIS_TRANS_FMT = "%s,%s,!%s*%s";

    private AisExtractResult extractResultTotal;

    private AtomicInteger errorAisTotal = new AtomicInteger();

    public AisCxwDataHandle(AisExtractConfig aisExtractConfig, BAisHistory cxyHistory) {
        this.aisExtractConfig = aisExtractConfig;
        this.cxyHistory = cxyHistory;
        setFileName(cxyHistory.getFileName());
    }

    private void setFileName(String name) {
        this.fileName = "CXW_" + name.replace("_AIS.dat", "_AIS.txt");
        outFile = new File(ServiceUtil.instance.getTempPath() + this.fileName);
    }

    /**
     * @param extractResult 提取结果
     */
    public void appendRawData(AisExtractResult extractResult) {
        if (ObjectUtil.isNull(extractResultTotal)) {
            extractResultTotal = extractResult;
            extractResultTotal.setErrorAisTotal(errorAisTotal);
        } else {
            extractResultTotal.setEndTime(extractResult.getEndTime());
            extractResultTotal.getMsgTotalMap().forEach((msgTypeKey, totalAtom) -> {
                totalAtom.addAndGet(extractResult.getMsgTotalMap().get(msgTypeKey).get());
            });
            extractResultTotal.getAisTotal().addAndGet(extractResult.getAisTotal().get());
        }
        List<String> binDataList = new ArrayList<>();
        if (StrUtil.isNotBlank(extractResult.getAisBinData())) {
            StrUtil.split(extractResult.getAisBinData(), StrUtil.LF).forEach(aisData -> {
                String[] aisDataInfo = aisData.split(StrUtil.AT);
                if (aisDataInfo.length == 3) {
                    String aisBinData = aisDataInfo[0];
                    int aisBinRem = aisBinData.length() % AIS_BIN_LENGTH;
                    aisBinData += StrUtil.padPre(StrUtil.EMPTY, aisBinRem, "0");
                    String asciiData = String.format(AIS_DATA_FMT, toAisASCII(aisBinData), aisBinRem);
                    String saveData = String.format(AIS_TRANS_FMT, aisDataInfo[2], aisDataInfo[1], asciiData, calculateXorHex(asciiData));
                    if (!saveData.contains("null")) {
                        binDataList.add(saveData);
                    } else {
                        extractResultTotal.getMsgTotalMap().get(Integer.valueOf(aisDataInfo[2])).decrementAndGet();
                        extractResultTotal.getAisTotal().decrementAndGet();
                        errorAisTotal.incrementAndGet();
                    }
                }
            });
        }
        FileUtil.appendUtf8Lines(binDataList, outFile);
    }

    public RAisPushHistory endAppend() {
        String bucketFilePath = AisPushChannelEnum.PUSH_CXY.getObsPath(aisExtractConfig.getSatEnName(), fileName);
        HWOBSUtil.multipartUpload(SatSystemGlobalConstant.AIS_BUCKET_NAME, bucketFilePath, outFile).getObjectUrl();
        outFile.delete();
        RAisPushHistory aisPushHistory = RAisPushHistory.makeCxw(cxyHistory.getId(), JacksonUtil.toJsonString(extractResultTotal), 0, AisPushStatusEnum.WAIT, bucketFilePath);
        aisPushHistory.appendDesc("船讯网报文生成完成，等待推送");
        log.info("【{}】CXW 有效 AIS报文数： {}", fileName, extractResultTotal.getAisTotal().get());
        ServiceUtil.instance.getAisPushHistoryService().save(aisPushHistory);
        return aisPushHistory;
    }

    private String toAisASCII(String aisBinData) {
        StringBuilder asciiString = new StringBuilder();
        for (String binData : StrUtil.split(aisBinData, AIS_BIN_LENGTH)) {
            String transChar = AisExtractUtil.AIS_SIX_BIT_TO_CHAR.get(binData);
            if (ObjectUtil.isNull(transChar)) {
                return null;
            }
            asciiString.append(transChar);
        }
        return asciiString.toString();
    }

    public String calculateXorHex(String asciiData) {
        int xorResult = 0;
        for (int i = 0; i < asciiData.length(); i++) {
            xorResult ^= asciiData.charAt(i);
        }
        return StrUtil.padPre(Integer.toHexString(xorResult).toUpperCase(), 2, "0");
    }

}
