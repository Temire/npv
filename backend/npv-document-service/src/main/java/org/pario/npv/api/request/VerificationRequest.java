package org.pario.npv.api.request;

import lombok.Value;
import org.pario.npv.model.SideData;

import java.util.List;

@Value
public class VerificationRequest {
    List<SideData> sideData;
    double northing, easting;
    int zone;
}
