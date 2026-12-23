package ua.nure.geopass.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Expected error with an HTTP status and the key of a localized message. */
@Getter
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String messageKey;

    public ApiException(HttpStatus status, String messageKey) {
        super(messageKey);
        this.status = status;
        this.messageKey = messageKey;
    }

    public static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "error.notFound");
    }

    public static ApiException badRequest(String messageKey) {
        return new ApiException(HttpStatus.BAD_REQUEST, messageKey);
    }

    public static ApiException unauthorized(String messageKey) {
        return new ApiException(HttpStatus.UNAUTHORIZED, messageKey);
    }

    public static ApiException conflict(String messageKey) {
        return new ApiException(HttpStatus.CONFLICT, messageKey);
    }
}
