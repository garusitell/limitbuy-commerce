package io.garusitell.limitbuycommercebackend.global.health;

import io.garusitell.limitbuycommercebackend.global.exception.BusinessException;
import io.garusitell.limitbuycommercebackend.global.exception.CommonErrorCode;
import io.garusitell.limitbuycommercebackend.global.response.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthCheckController {
  @GetMapping("/api/health")
  public ApiResponse<String> health(){
    return ApiResponse.ok("ok");
  }

  @GetMapping("/api/health/error")
  public ApiResponse<Void> error(){
    throw new BusinessException(CommonErrorCode.NOT_FOUND);
  }

}
