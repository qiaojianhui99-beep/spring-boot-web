package org.example.springbootweb.controller;

import org.example.springbootweb.exception.BusinessException;
import org.example.springbootweb.exception.ErrorCode;
import org.example.springbootweb.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * AuthController 接口测试
 * 仅加载 Web 层，AuthService 用 Mockito 替身，不连数据库
 */
@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    private static final String REGISTER_URL = "/auth/register";

    // ==================== 注册成功 ====================

    @Test
    @DisplayName("注册成功 - 返回 code=0 和新用户 id")
    void userRegister_success() throws Exception {
        Mockito.when(authService.userRegister(any())).thenReturn(42L);

        mockMvc.perform(post(REGISTER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userAccount":"testuser","userPassword":"12345678","checkPassword":"12345678"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value(42))
                .andExpect(jsonPath("$.message").value("ok"));
    }

    // ==================== Bean Validation 校验（@Validated 生效路径） ====================

    @Test
    @DisplayName("账号缺失 - 返回 40000 和提示信息")
    void userRegister_blankAccount_returnsParamsError() throws Exception {
        // 传 null（字段缺失）让 @NotBlank 确定性地触发，避免与 @Size 竞争消息
        mockMvc.perform(post(REGISTER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userPassword":"12345678","checkPassword":"12345678"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(40000))
                .andExpect(jsonPath("$.message").value("账号不能为空"));
    }

    @Test
    @DisplayName("密码缺失 - 返回 40000 和提示信息")
    void userRegister_blankPassword_returnsParamsError() throws Exception {
        mockMvc.perform(post(REGISTER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userAccount":"testuser","checkPassword":"12345678"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(40000))
                .andExpect(jsonPath("$.message").value("密码不能为空"));
    }

    @Test
    @DisplayName("确认密码缺失 - 返回 40000")
    void userRegister_missingCheckPassword_returnsParamsError() throws Exception {
        mockMvc.perform(post(REGISTER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userAccount":"testuser","userPassword":"12345678"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(40000));
    }

    // ==================== 全局异常处理路径 ====================

    @Test
    @DisplayName("业务异常（账号重复）- 走 BusinessException 处理器返回 40000")
    void userRegister_duplicateAccount_returnsBusinessError() throws Exception {
        Mockito.when(authService.userRegister(any()))
                .thenThrow(new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复"));

        mockMvc.perform(post(REGISTER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userAccount":"testuser","userPassword":"12345678","checkPassword":"12345678"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(40000))
                .andExpect(jsonPath("$.message").value("账号重复"));
    }
}
