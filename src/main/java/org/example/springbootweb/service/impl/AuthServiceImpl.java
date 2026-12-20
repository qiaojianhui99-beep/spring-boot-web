package org.example.springbootweb.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.mybatisflex.core.query.QueryWrapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.example.springbootweb.exception.BusinessException;
import org.example.springbootweb.exception.ErrorCode;
import org.example.springbootweb.mapper.UserMapper;
import org.example.springbootweb.model.dto.auth.UserLoginRequest;
import org.example.springbootweb.model.dto.auth.UserRegisterRequest;
import org.example.springbootweb.model.entity.User;
import org.example.springbootweb.model.vo.LoginUserVO;
import org.example.springbootweb.service.AuthService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    /**
     * 用户账号最小长度
     */
    private static final int MIN_ACCOUNT_LENGTH = 4;

    /**
     * 用户密码最小长度
     */
    private static final int MIN_PASSWORD_LENGTH = 8;

    /**
     * 用户密码最大长度，BCrypt 算法仅使用前 72 字节，超出部分会被忽略
     */
    private static final int MAX_PASSWORD_LENGTH = 72;

    @Resource
    private UserMapper userMapper;

    @Override
    public long userRegister(UserRegisterRequest registerRequest) {
        String userAccount = registerRequest.getUserAccount();
        String userPassword = registerRequest.getUserPassword();
        String checkPassword = registerRequest.getCheckPassword();

        if (StrUtil.hasBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < MIN_ACCOUNT_LENGTH) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号过短");
        }
        if (userPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
        }
        if (userPassword.length() > MAX_PASSWORD_LENGTH) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过长");
        }
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }

        QueryWrapper queryWrapper = new QueryWrapper();
        queryWrapper.eq("userAccount", userAccount);
        long count = this.userMapper.selectCountByQuery(queryWrapper);

        if (count > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复");
        }

        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(BCrypt.hashpw(userPassword));

        try {
            boolean saved = userMapper.insert(user) > 0;
            if (!saved) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "注册失败，数据库错误");
            }
        } catch (DuplicateKeyException e) {
            // 并发下唯一索引兜底
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复");
        }

        return user.getId();
    }

    @Override
    public LoginUserVO userLogin(UserLoginRequest loginRequest, HttpServletRequest request) {
        return null;
    }

    @Override
    public LoginUserVO getLoginUser(HttpServletRequest request) {
        return null;
    }

    @Override
    public boolean userLogout(HttpServletRequest request) {
        return false;
    }
}
