package com.sf.suite.config;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONArray;
import com.sf.suite.util.AESUtil;
import com.sf.suite.util.JacksonUtil;
import lombok.Data;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 替换配置
 */
@Data
public  class ReplaceConfig {

    private boolean rollback;
    private int maxDepth = Integer.MAX_VALUE; // 最大扫描深度
    public String logFile = "replacement_log(勿删_恢复V3).txt"; // 日志文件路径

    private Set<String> excludedDirs =  Set.of(
            // C盘隐藏目录
            "Program Files",
            "SystemApps",
            "Program Files (x86)",
            "$Recycle.Bin",
            "$RECYCLE.BIN",
            "$WinREAgent",
            "System Volume Information",
            "ProgramData",
            "Documents and Settings",
            "Recovery",
            "$Windows.~BT",
            "$Windows.~WS",
            "MSOCache",
            "PerfLogs",
            "inetpub",
            "$GetCurrent",
            "$SysReset",
            "AppData",
            "System32"
    );
    private static String keyData_ING = "091704F191FE8EE6A59DA5AA8212892E78E013721968A98FCE0619D225D175041DC23EAD8EE8A11C68D0BDE2F8AD47F68832C406D5E5C95093694B23B3A4E5ADC1168FF0B6C5DB30643206AEDFF601D46FD16E49EDC503623684B3065B8C8DE925DDF7814F3B70669D75AB1330E8BC7001D3D908D1531F2334024B082B03715F0546E7CBF2F6D248CC027FE22E0BD66BF1D4864380AFF91AE0E3C596555E02998DBD10BA6D86E78B9CF47AACD73758C630088F9F91E40AD7F320F149F0D21BDE313F1F48497590E9826E60E7B1F01157770B709694C09A288F772DCD7302DE9AB07EF347993C9BA0730AAD56F7923DB7B8AB779ACD98AD67AA878E43D169E94DC702E166FACC918E01896509C7853036A990179AF10D822746E63D30A72FC2294B9F3170DA69663840DB034AF3E232AD01BC72503728057855C98642CDACBD7DAC5B53E64F5E3D5A9D656C702247D1561BBE55AB3BA202BA23070F7802D01314A9E553C47522B6FA98A8EB6F52F4AAC62653D0BA6FF7E4BE581D68D8C1461FB7E6021EF2F4EB31A13A76FF093754D6279F658B9297FA419D4BFCBAEDC0D94DE979015451F888C493CA9665D609629FEACA4F12B4AAC10B3A779BBDA2CC7DDF35767116B1ED1280DE6295C6E8D313ECC19175BC06D2BF87D0875057BC61C502DB4E706E8D921780A091D957D171B2C525" ;
    private static String keyData_V2= "091704F191FE8EE6A59DA5AA8212892E78E013721968A98FCE0619D225D175041DC23EAD8EE8A11C68D0BDE2F8AD47F68832C406D5E5C95093694B23B3A4E5ADC1168FF0B6C5DB30643206AEDFF601D46FD16E49EDC503623684B3065B8C8DE925DDF7814F3B70669D75AB1330E8BC7001D3D908D1531F2334024B082B03715F0546E7CBF2F6D248CC027FE22E0BD66BF1D4864380AFF91AE0E3C596555E02998DBD10BA6D86E78B9CF47AACD73758C671AD411FE2BBB07FA6723217ED778B5FEBAB33643908B7BC23A144D64990E98430E8EEF4FE5ABDE10EBBAAA4046E15BB24A662272D619403551E39B23025300192A9831CA02E0BBA208702954916604B1BA1192073C9C2B3B822E37552C123F4316FCD9687B3E8E45255889D3DC6AFE5CE60F17871B7CF4BD60DA9B09B77AC00C17294313828C8F0F56E704DC7AB8B5B581D483A7D592D8CDEF622E3F0048C9B5D2FB353DA55FD833E873AF2474DD1506ABCA33E5649E34E11626F75255B9BD432E970A7F3EEEE9D95732D33D36954800463F7F0A098658A3CC1A045DC5F2F493DC5D273DE8B7B5DA683A261B81EC17351BAEB6B8D42CB297D173325307E8289CFDC104FF35BF9BE37F2D2476458474B58DA81A3E4E9322FB14CDD78A8E35C2BBAA8B58B0CB9E6164DE5315E9D97253EE2ED79039C52A4A3E6E66415A5E6253F" ;
    private static String keyData_V1 = "091704F191FE8EE6A59DA5AA8212892E78E013721968A98FCE0619D225D175041DC23EAD8EE8A11C68D0BDE2F8AD47F68832C406D5E5C95093694B23B3A4E5AD0465F0AAF2F536D32EE9EE190A65F7E4CD7219EF26395AD01A335678648F67AFA69C9957F00D9FFB2230164EA5583CDB5B9693ED456860BFB60B1A89CD6D02C0A8F13F76E6559A0F5AC66E9654E08CF28A1EDF3481A7A7014F1A8F588757D4D834C44DEBD5C1F9CE1632F48CDB29344372C86DBA899ED211FD9381462B8C4B5D8DDEBA08D4CABE0ED6FCDB9E8F8D2D8940FFA1E4209B7E4FEA0BE932DB640DA5080F9ED084C275DB94684E081AF562FA263DE1D7E68B629484436FB2DC1283D7CC02820ED2031A987FC22A9E219E20FBB28CEAAD819651F380D13F270F99AACD5F5F2F4816AB44F031BEF12F9D9E77F45B415057B01D7C6F4AD941D8741805F27C45BC85F659CFB9EFE1281249C1784EDC34BD3CF76E3C8DC5EEFF07A40E7C79A09717FC9FF8AA55A975894C6E845A2F95130D6F0636D24E06C537D1163DA86F0C23640938C41D6C4AA0F0AD0421BFC4F6DD43BAB5B570A66EBBD93E6FE3D3577D5E1C5FA1DCC28BC0758C6C691783FF" ;
   //    private String keyData = "119AB3513CB69039C45708B81F0D46B3" ;
    private List<String> findKeywords ;
    private List<String> handleKey =  new ArrayList<>();
    private Map<String, String> replaceKeywords = new HashMap<>();

    public ReplaceConfig(boolean rollback) {
        this(rollback,1);
    }

    public ReplaceConfig(boolean rollback,int version) {
        this.rollback = rollback;
        String handleKey = null;
        switch (version) {
            case 1->{
                handleKey = keyData_ING;
            }
            case 2->{
                handleKey = keyData_V1;
            }
            case 3->{
                handleKey = keyData_V2;
            }
        }
        AtomicInteger counter = new AtomicInteger(0);
        findKeywords = JacksonUtil.jsonToList( AESUtil.decrypt(handleKey),String.class);
        findKeywords.forEach(item -> {
            String vKey = String.format("@@RE%03d@@", counter.incrementAndGet());
            if (!rollback) {
                replaceKeywords.put(item, vKey);
                this.handleKey.add(item);
            } else {
                replaceKeywords.put(vKey, item);
                this.handleKey.add(vKey);
            }
            if (rollback) {
                logFile = "rollback_log.txt";
            }
        });
    }

    public ReplaceResult replace(String validData, ReplaceData replaceData) {
        if(StrUtil.isBlank(validData)){
          return new ReplaceResult();
        }
        ReplaceResult result = new ReplaceResult();
        //可能包含多个，按批次替换
        for (String key : getHandleKey()) {
            if (validData.contains(key)) {
                String value = getReplaceKeywords().get(key);
                validData = validData.replaceAll(key, value);
                replaceData.putData(value, key); //写入换成，备用
                result.setSuccess(Boolean.TRUE);
            }
        }
        result.setData(validData);
        return result;
    }

    public static void main(String[] args) {
        String data = "[\"导航与星间测量\",\"机密\",\"某二号02组\",\"绝密\",\"测控标校\",\"XX立方星\",\"xx立方星\",\"内部\",\"侦察载荷\",\"云海\",\"电子侦查\",\"天平一号\",\"尖兵\",\"电子侦察\",\"WWX021\",\"wwx021\",\"秘密\",\"电子XX\",\"电子xx\",\"雷达标校\",\"某二号\",\"作战\",\"掩星大气探测星座\",\"四星\",\"侦查载荷\",\"TP-\",\"tp-\",\"TP—\",\"tp—\",\"KT-\",\"kt-\",\"KT—\",\"kt—\",\"JB-\",\"jb-\",\"JB—\",\"jb—\",\"YH-\",\"yh-\",\"YH—\",\"yh—\",\"XX-\",\"xx-\",\"XX—\",\"xx—\",\"DZ-\",\"dz-\",\"DZ—\",\"dz—\"]";
        System.out.println( AESUtil.encrypt(JacksonUtil.toJsonString(JacksonUtil.jsonToList(data,String.class) )));
//        System.out.println(JacksonUtil.jsonToList( AESUtil.decrypt(keyData_V1 ),String.class));
    }

}
