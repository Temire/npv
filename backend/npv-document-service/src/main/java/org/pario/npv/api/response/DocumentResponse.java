package org.pario.npv.api.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.Coordinates;
import org.pario.npv.model.Document;

import java.util.List;

/*
 * Created by Temire - 24/06/2024 (21:59)
 */
@Value
@Builder(toBuilder = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DocumentResponse {
    Document document;
    List<Coordinates> coordinates;
}
