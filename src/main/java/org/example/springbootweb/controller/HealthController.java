package org.example.springbootweb.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.springbootweb.common.BaseResponse;
import org.example.springbootweb.common.ResultUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 健康测试 Controller
 * <p>
 * 提供服务健康状态探针接口，可用于负载均衡健康检查、容器存活探针（liveness probe）等场景。
 */
@RestController
@RequestMapping("/health")
@Tag(name = "健康测试", description = "服务健康状态检查相关接口")
public class HealthController {

    /**
     * 健康检查
     *
     * @return 固定返回 "ok"，表示服务正常存活
     */
    @Operation(summary = "健康检查", description = "探活接口，服务正常时返回 data 为 \"ok\"，可用于负载均衡健康检查或容器存活探针")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "服务正常，统一响应体 code = 0，data = \"ok\"")
    })
    @GetMapping("/")
    public BaseResponse<String> healthCheck() {
        return ResultUtils.success("ok");
    }
}
