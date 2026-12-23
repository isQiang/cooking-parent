package com.cooking.base.web;

import com.cooking.common.api.ApiResponse;
import com.cooking.common.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * 全局异常处理：把各类异常统一转成 ApiResponse，保证前端永远拿到 { code, message, data } 结构。
 * 业务异常（BusinessException）HTTP 状态保持 200，由 body.code 表达失败；
 * 参数 / 系统类异常返回对应的 4xx / 5xx HTTP 状态。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 请求体字段校验失败（@Valid）：取第一条字段错误提示返回 400。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> validation(MethodArgumentNotValidException e) {
        return ApiResponse.error(400, e.getBindingResult().getFieldErrors().stream().findFirst().map(x -> x.getDefaultMessage()).orElse("请求参数不合法"));
    }

    /**
     * 缺少必填参数 / 参数类型不匹配 / 请求体不可读：统一返回 400。
     */
    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> badRequest(Exception e) {
        return ApiResponse.error(400, "请求参数不合法");
    }

    /**
     * 上传文件超过 multipart 上限：返回 400。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> uploadTooLarge(MaxUploadSizeExceededException e) {
        return ApiResponse.error(400, "上传文件过大");
    }

    /**
     * 业务异常：错误码与提示原样透出（HTTP 200 + body.code 非 0）。
     */
    @ExceptionHandler(BusinessException.class)
    public ApiResponse<Void> business(BusinessException e) {
        return ApiResponse.error(e.code(), e.getMessage());
    }

    /**
     * 兜底异常：隐藏内部细节，统一返回 500。
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> unexpected(Exception e) {
        return ApiResponse.error(500, "服务器内部错误");
    }
}