package com.ht.cloud.model.bo;

import com.dslplatform.json.CompiledJson;

import java.util.List;


@CompiledJson
public class DataTransmissionHandleBO {

   private List<DataTransmissionMessageBO> dataTransmissionMessages;

    public DataTransmissionHandleBO() {
    }

    public List<DataTransmissionMessageBO> getDataTransmissionMessages() {
        return dataTransmissionMessages;
    }

    public void setDataTransmissionMessages(List<DataTransmissionMessageBO> dataTransmissionMessages) {
        this.dataTransmissionMessages = dataTransmissionMessages;
    }
}
