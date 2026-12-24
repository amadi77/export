package io.github.amadi77.export.exception;

import org.springframework.http.HttpStatus;

public class ExportException extends RuntimeException {

    private final HttpStatus status;

    public ExportException(String message) {
        super(message);
        this.status = HttpStatus.INTERNAL_SERVER_ERROR;
    }

    public ExportException(String message, Throwable cause) {
        super(message, cause);
        this.status = HttpStatus.INTERNAL_SERVER_ERROR;
    }

    public ExportException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public ExportException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static ExportException notFound(String message) {
        return new ExportException(HttpStatus.NOT_FOUND, message);
    }

    public static ExportException badRequest(String message) {
        return new ExportException(HttpStatus.BAD_REQUEST, message);
    }
}
