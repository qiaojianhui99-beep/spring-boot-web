package org.example.springbootweb.controller;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.example.springbootweb.common.BaseResponse;
import org.example.springbootweb.common.ResultUtils;
import org.example.springbootweb.model.dto.auth.UserLoginRequest;
import org.example.springbootweb.model.dto.auth.UserRegisterRequest;
import org.example.springbootweb.model.vo.LoginUserVO;
import org.example.springbootweb.service.AuthService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Resource
    private AuthService authService;

    /**
     * 用户注册
     *
     * @param registerRequest 注册请求（userAccount / userPassword / checkPassword）
     * @return 新用户 id
     */
    @PostMapping("/register")
    public BaseResponse<Long> userRegister(@Validated @RequestBody UserRegisterRequest registerRequest) {
        long userId = authService.userRegister(registerRequest);
        return ResultUtils.success(userId);
    }

    /**
     * 用户登录
     *
     * @param loginRequest 册请求（userAccount / userPassword）
     * @return 新用户 id
     */
    @PostMapping("/login")
    public BaseResponse<LoginUserVO> userLogin(@Validated @RequestBody UserLoginRequest loginRequest, HttpServletRequest request) {
        LoginUserVO userVO = authService.userLogin(loginRequest, request);
        return ResultUtils.success(userVO);
    }


}