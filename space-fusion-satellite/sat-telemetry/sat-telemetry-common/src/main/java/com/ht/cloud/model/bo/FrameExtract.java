package com.ht.cloud.model.bo;


import com.ht.cloud.model.entity.BSatellite;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FrameExtract {

    private String hexData;

    private BSatellite satellite;
}
