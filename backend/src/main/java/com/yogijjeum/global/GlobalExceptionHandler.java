package com.yogijjeum.global;

import io.sentry.Sentry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleBadRequest(BadRequestException e) {
        return new ErrorResponse(e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleInvalid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("요청 값이 올바르지 않습니다.");
        return new ErrorResponse(message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleUnreadable(HttpMessageNotReadableException e) {
        return new ErrorResponse("요청 본문을 읽을 수 없습니다. JSON 형식을 확인해 주세요.");
    }

    /**
     * 위에서 못 잡은 예외 = 서버 잘못(500). 사용자에게는 짧은 문구만 주고,
     * 스택 트레이스는 서버 로그에 남기고 Sentry 로도 보낸다 (DSN 이 없으면 Sentry 는 아무것도 안 한다).
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleUnexpected(Exception e) throws Exception {
        if (isHandledBySpring(e)) {
            // 없는 주소(404), 지원하지 않는 방식(405) 등은 스프링 기본 응답 그대로 둔다
            throw e;
        }
        log.error("처리하지 못한 예외", e);
        Sentry.captureException(e);
        return new ErrorResponse("잠시 뒤 다시 시도해 주세요.");
    }

    private static boolean isHandledBySpring(Exception e) {
        return e instanceof org.springframework.web.ErrorResponse  // 404, 405, 415 등 상태 코드가 정해진 예외
                || e instanceof TypeMismatchException               // 잘못된 형식의 요청 값 → 400
                || e instanceof AsyncRequestNotUsableException;     // 손님이 연결을 먼저 끊음
    }
}
