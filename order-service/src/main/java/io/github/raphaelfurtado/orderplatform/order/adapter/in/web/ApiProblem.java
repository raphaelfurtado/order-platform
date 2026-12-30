package io.github.raphaelfurtado.orderplatform.order.adapter.in.web;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.util.List;

/**
 * Documents the error format in OpenAPI. The responses are Spring {@code ProblemDetail} objects, whose generated
 * schema doesn't show {@code errors}.
 */
record ApiProblem(
        @Schema(requiredMode = RequiredMode.REQUIRED, example = "Bad Request") String title,
        @Schema(requiredMode = RequiredMode.REQUIRED, example = "400") int status,
        @Schema(requiredMode = RequiredMode.REQUIRED, example = "The request has invalid fields") String detail,
        @Schema(description = "Present only when specific fields are invalid") List<InvalidField> errors) {

    record InvalidField(
            @Schema(requiredMode = RequiredMode.REQUIRED, example = "items[0].quantity") String field,
            @Schema(requiredMode = RequiredMode.REQUIRED, example = "must be greater than or equal to 1")
            String message) {
    }
}
