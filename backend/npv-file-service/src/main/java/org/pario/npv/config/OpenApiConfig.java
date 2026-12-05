package org.pario.npv.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/**
 * Created by Temire.Emmanuel 09/03/2023 - 9:49 am
 **/
@OpenAPIDefinition(info = @Info(title = "NPV File Service API",
        description = "This API is responsible for file upload operations", version = "v1")
)
public class OpenApiConfig {
}

