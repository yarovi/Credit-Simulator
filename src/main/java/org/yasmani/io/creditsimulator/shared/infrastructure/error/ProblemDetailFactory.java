package org.yasmani.io.creditsimulator.shared.infrastructure.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.net.URI;

public final class ProblemDetailFactory {
  private ProblemDetailFactory() {
  }

  public static ProblemDetail unauthorized() {
    return create(
        HttpStatus.UNAUTHORIZED,
        "/problems/unauthorized",
        "No autorizado",
        "No se pudo autorizar la solicitud."
    );
  }

  public static ProblemDetail forbidden() {
    return create(HttpStatus.FORBIDDEN, "/problems/forbidden",
        "Acceso denegado", "No se pudo autorizar la solicitud.");
  }

  public static ProblemDetail badRequest() {
    return create(
        HttpStatus.BAD_REQUEST,
        "/problems/invalid-request",
        "Solicitud inválida",
        "La solicitud contiene datos inválidos."
    );
  }

  public static ProblemDetail notFound() {
    return create(
        HttpStatus.NOT_FOUND,
        "/problems/resource-not-available",
        "Recurso no disponible",
        "El recurso solicitado no está disponible."
    );
  }

  public static ProblemDetail conflict() {
    return create(
        HttpStatus.CONFLICT,
        "/problems/conflict",
        "Conflicto",
        "No es posible procesar la solicitud."
    );
  }

  public static ProblemDetail internalError() {
    return create(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "/problems/internal-error",
        "Error interno",
        "No se pudo procesar la solicitud."
    );
  }

  private static ProblemDetail create(
      HttpStatus status,
      String type,
      String title,
      String detail
  ) {
    var problem = ProblemDetail.forStatusAndDetail(
        status, detail
    );

    problem.setType(URI.create(type));
    problem.setTitle(title);

    return problem;
  }
}
