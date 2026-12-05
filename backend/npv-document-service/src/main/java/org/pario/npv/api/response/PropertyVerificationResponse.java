package org.pario.npv.api.response;


import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.Coordinates;

import java.util.List;

@Value
@Builder
public class PropertyVerificationResponse {
    String message;
    List<Coordinates> searchCoordinates;

    List<List<Coordinates>> overlapCoordinates;
}
