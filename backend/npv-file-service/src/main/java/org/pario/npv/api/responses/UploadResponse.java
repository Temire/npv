package org.pario.npv.api.responses;


import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class UploadResponse {
  String fileName;
  String fileUrl;
  String uploadDate;
}
