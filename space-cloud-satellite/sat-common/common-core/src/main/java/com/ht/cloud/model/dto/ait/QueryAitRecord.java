package com.ht.cloud.model.dto.ait;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryAitRecord {

   @NotNull
   private Long satelliteId;

   @NotEmpty
   private List<Long> paramIds;

   private  String startTime;

   private  String endTime;
}
