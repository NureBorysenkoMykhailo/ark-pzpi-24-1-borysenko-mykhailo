package ua.nure.geopass.web;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;

/** Documentation of the API: Swagger UI at /swagger-ui.html, specification at /v3/api-docs. */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "GeoPass API",
        version = "0.2.0",
        description = "REST API of the GeoPass system for accounting and sensor passportization "
                + "of geological educational samples. Errors use the application/problem+json "
                + "format (RFC 9457); messages follow the Accept-Language header (uk or en).",
        contact = @Contact(name = "GeoPass team")))
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
    private static final String PROBLEM = "application/problem+json";

    /** Registers the schema of error responses. */
    @Bean
    OpenApiCustomizer problemDetailSchema() {
        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            Schema<?> problem = new ObjectSchema()
                    .addProperty("type", new StringSchema())
                    .addProperty("title", new StringSchema())
                    .addProperty("status", new IntegerSchema())
                    .addProperty("detail", new StringSchema().description("Localized message"))
                    .addProperty("instance", new StringSchema());
            openApi.getComponents().addSchemas("ProblemDetail", problem);
        };
    }

    /** Adds the error responses that every operation can produce, so they are not repeated. */
    @Bean
    OperationCustomizer standardErrorResponses() {
        return (operation, handlerMethod) -> {
            if (operation.getResponses() == null) {
                operation.setResponses(new ApiResponses());
            }
            ApiResponses responses = operation.getResponses();
            responses.addApiResponse("500", problem("Unexpected server error"));
            boolean secured = AnnotatedElementUtils.hasAnnotation(handlerMethod.getBeanType(), SecurityRequirement.class)
                    || handlerMethod.hasMethodAnnotation(SecurityRequirement.class);
            if (secured) {
                responses.addApiResponse("401", problem("Missing, invalid or expired token"));
                responses.addApiResponse("403", problem("The role does not allow this operation"));
            }
            return operation;
        };
    }

    private static ApiResponse problem(String description) {
        Schema<?> ref = new Schema<>().$ref("#/components/schemas/ProblemDetail");
        return new ApiResponse().description(description)
                .content(new Content().addMediaType(PROBLEM, new MediaType().schema(ref)));
    }
}
