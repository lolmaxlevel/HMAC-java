package ru.yandex.practicum.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ru.yandex.practicum.service.InvalidMessageException;
import ru.yandex.practicum.service.InvalidSignatureException;
import ru.yandex.practicum.service.MessageTooLargeException;
import tools.jackson.databind.exc.MismatchedInputException;

@RestControllerAdvice
@NullMarked
@Slf4j
@RequiredArgsConstructor
class GlobalExceptionHandler {
    private final HttpServletRequest request;

    @ExceptionHandler({PayloadTooLargeException.class, MessageTooLargeException.class})
    @ResponseStatus(HttpStatus.CONTENT_TOO_LARGE)
    ErrorResponse tooLarge() {
        return error("payload_too_large");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResponse invalidRequest(MethodArgumentNotValidException e) {
        return e.getBindingResult().hasFieldErrors("msg") ? invalidMessage() : invalidSignature();
    }

    @ExceptionHandler(InvalidSignatureException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResponse invalidSignature() {
        return error("invalid_signature_format");
    }

    @ExceptionHandler(InvalidMessageException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResponse invalidMessage() {
        return error("invalid_msg");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResponse invalidJson(HttpMessageNotReadableException e) {
        if (e.getCause() instanceof MismatchedInputException mismatch && !mismatch.getPath().isEmpty()) {
            return switch (mismatch.getPath().getFirst().getPropertyName()) {
                case "msg" -> invalidMessage();
                case "signature" -> invalidSignature();
                case null, default -> error("invalid_json");
            };
        }
        return error("invalid_json");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    ErrorResponse unsupportedType() {
        return error("unsupported_media_type");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ErrorResponse notFound() {
        return error("not_found");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    ErrorResponse methodNotAllowed() {
        return error("method_not_allowed");
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    ErrorResponse internal(Exception e) {
        Throwable cause = org.springframework.core.NestedExceptionUtils.getMostSpecificCause(e);
        log.error("Internal failure type={} location={}", cause.getClass().getName(),
                java.util.Arrays.stream(cause.getStackTrace()).findFirst().orElse(null));
        return error("internal");
    }

    private ErrorResponse error(String code) {
        request.setAttribute(RequestLoggingFilter.ERROR_CODE, code);
        return new ErrorResponse(code);
    }

    record ErrorResponse(String error) {}
}
