package org.example.springbootweb.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.mybatisflex.core.query.QueryWrapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.example.springbootweb.exception.BusinessException;
import org.example.springbootweb.exception.ErrorCode;
import org.example.springbootweb.mapper.UserMapper;
import org.example.springbootweb.model.dto.auth.UserLoginRequest;
import org.example.springbootweb.model.dto.auth.UserRegisterRequest;
import org.example.springbootweb.model.entity.User;
import org.example.springbootweb.model.entity.table.UserTableDef;
import org.example.springbootweb.model.vo.LoginUserVO;
import org.example.springbootweb.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import static org.example.springbootweb.constant.UserConstant.USER_LOGIN_STATE;

@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    /**
     * 用户账号最小长度
     */
    private static final int MIN_ACCOUNT_LENGTH = 4;

    /**
     * 用户账号最大长度（不超过数据库 userAccount varchar(256)）
     */
    private static final int MAX_ACCOUNT_LENGTH = 32;

    /**
     * 用户密码最小长度
     */
    private static final int MIN_PASSWORD_LENGTH = 8;

    /**
     * 用户密码最大字节数，BCrypt 算法仅使用前 72 字节，超出部分会被忽略
     * 注意：按 UTF-8 字节数校验（中文 3 字节 / emoji 4 字节），而非字符数
     */
    private static final int MAX_PASSWORD_BYTES = 72;

    /**
     * 账号格式：字母、数字、下划线
     */
    private static final Pattern ACCOUNT_PATTERN = Pattern.compile("^[a-zA-Z0-9_]+$");

    @Resource
    private UserMapper userMapper;
    @Autowired
    private UserServiceImpl userServiceImpl;

    @Override
    public long userRegister(UserRegisterRequest registerRequest) {
        String userAccount = registerRequest.getUserAccount();
        String userPassword = registerRequest.getUserPassword();
        String checkPassword = registerRequest.getCheckPassword();

        if (StrUtil.hasBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < MIN_ACCOUNT_LENGTH || userAccount.length() > MAX_ACCOUNT_LENGTH) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号长度需在 %d ~ %d 之间".formatted(MIN_ACCOUNT_LENGTH, MAX_ACCOUNT_LENGTH));
        }
        if (!ACCOUNT_PATTERN.matcher(userAccount).matches()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号只能包含字母、数字、下划线");
        }
        if (userPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
        }
        if (userPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过长");
        }
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }

        QueryWrapper queryWrapper = QueryWrapper.create().where(UserTableDef.USER.USER_ACCOUNT.eq(userAccount));
        long count = userMapper.selectCountByQuery(queryWrapper);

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
            log.warn("注册触发账号唯一索引冲突, userAccount={}", userAccount);
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复");
        }

        log.info("用户注册成功, userId={}, userAccount={}", user.getId(), userAccount);
        return user.getId();
    }

    @Override
    public LoginUserVO userLogin(UserLoginRequest loginRequest, HttpServletRequest request) {

        String userAccount = loginRequest.getUserAccount();
        String userPassword = loginRequest.getUserPassword();

        if (StrUtil.hasBlank(userAccount, userPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }

        QueryWrapper queryWrapper = QueryWrapper.create().where(UserTableDef.USER.USER_ACCOUNT.eq(userAccount));
        User user = userMapper.selectOneByQuery(queryWrapper);

        if (user == null || StrUtil.isBlank(user.getUserPassword())
                || !BCrypt.checkpw(userPassword, user.getUserPassword())) {
            throw new BusinessException(ErrorCode.AUTH_FAILED, "用户不存在或密码错误");
        }

        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtil.copyProperties(user, loginUserVO);

        log.info("用户登录成功, userId={}, userAccount={}", user.getId(), userAccount);

        request.getSession().setAttribute(USER_LOGIN_STATE, user.getId());

        return loginUserVO;
    }

    @Override
    public LoginUserVO getLoginUser(HttpServletRequest request) {
        Object attribute = request.getSession().getAttribute(USER_LOGIN_STATE);
        if (attribute == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "未登录");
        }
        Long userId = (Long) attribute;
        User user = userMapper.selectOneById(userId);
        if (user == null) {
            request.getSession().removeAttribute(USER_LOGIN_STATE);
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "未登录");
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtil.copyProperties(user, loginUserVO);
        return loginUserVO;
    }

    @Override
    public boolean userLogout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute(USER_LOGIN_STATE) == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "未登录");
        }

        session.removeAttribute(USER_LOGIN_STATE);
        return true;
    }
}
