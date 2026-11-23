package org.pario.npv.model;

import lombok.Builder;
import lombok.Value;

/*
 * Created by Temire - 24/06/2024 (21:47)
 */
@Value
@Builder
public class SideData {
    double distance;
    int angle;
    int bearing;
}
