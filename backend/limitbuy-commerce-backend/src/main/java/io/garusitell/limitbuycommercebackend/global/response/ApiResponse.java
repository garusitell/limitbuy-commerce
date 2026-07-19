package io.garusitell.limitbuycommercebackend.global.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
    boolean success,
    String message,
    T data
) {
  public static <T> ApiResponse<T> ok(T data) {
    return new ApiResponse<T>(true, "요청이 성공했습니다.", data);
  }
  public static <T> ApiResponse<T> ok(String message,T data){
    return new ApiResponse<T>(true, message, data);
  }
  public static ApiResponse<Void> ok(){
    return new ApiResponse<Void>(true, "요청이 성공했습니다.", null);
  }

  public static ApiResponse<Void> fail(String message) {
    return new ApiResponse<Void>(false, message, null);
  }

}
