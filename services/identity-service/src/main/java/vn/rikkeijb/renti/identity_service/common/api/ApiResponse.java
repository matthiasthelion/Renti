package vn.rikkeijb.renti.identity_service.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

/** Mọi API trả về cùng một dạng: { success, data, message } hoặc { success: false, code, message, errors } */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, T data, String message, String code, Map<String, String> errors) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, null, null);
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message, null, null);
    }

    public static <T> ApiResponse<T> error(String code, String message) {
        return new ApiResponse<>(false, null, message, code, null);
    }

    public static <T> ApiResponse<T> error(String code, String message, Map<String, String> errors) {
        return new ApiResponse<>(false, null, message, code, errors);
    }
}