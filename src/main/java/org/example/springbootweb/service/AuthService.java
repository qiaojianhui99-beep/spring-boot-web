package org.example.springbootweb.service;

import jakarta.servlet.http.HttpServletRequest;
import org.example.springbootweb.model.dto.auth.UserLoginRequest;
import org.example.springbootweb.model.dto.auth.UserRegisterRequest;
import org.example.springbootweb.model.vo.LoginUserVO;

public interface AuthService {
    /**
     * 注册，返回新用户 id
     */
    long userRegister(UserRegisterRequest registerRequest);

    /**
     * 登录，返回脱敏用户信息
     */
    LoginUserVO userLogin(UserLoginRequest loginRequest, HttpServletRequest request);

    /**
     * 当前登录用户
     */
    LoginUserVO getLoginUser(HttpServletRequest request);

    /**
     * 登出
     */
    boolean userLogout(HttpServletRequest request);
}
