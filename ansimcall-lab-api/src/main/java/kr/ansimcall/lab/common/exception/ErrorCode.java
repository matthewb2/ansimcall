package kr.ansimcall.lab.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    INVALID_PHONE_NUMBER(HttpStatus.BAD_REQUEST, "INVALID_PHONE_NUMBER", "유효하지 않은 전화번호 형식입니다."),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "요청 값이 올바르지 않습니다."),
    PHONE_NOT_FOUND(HttpStatus.NOT_FOUND, "PHONE_NOT_FOUND", "전화번호 정보를 찾을 수 없습니다."),
    REPORT_RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "REPORT_RATE_LIMITED", "동일 신고자의 반복 제보가 제한되었습니다."),
    LLM_GENERATION_FAILED(HttpStatus.BAD_GATEWAY, "LLM_GENERATION_FAILED", "브리핑 생성에 실패했습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public String message() {
        return message;
    }
}
