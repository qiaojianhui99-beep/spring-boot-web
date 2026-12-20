package org.example.springbootweb.service.impl;

import cn.hutool.crypto.digest.BCrypt;
import org.example.springbootweb.exception.BusinessException;
import org.example.springbootweb.mapper.UserMapper;
import org.example.springbootweb.model.dto.auth.UserRegisterRequest;
import org.example.springbootweb.model.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AuthServiceImpl#userRegister 单元测试
 * 仅 mock UserMapper，不启动 Spring 容器、不连数据库
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AuthServiceImpl authService;

    // ==================== 工具方法 ====================

    private UserRegisterRequest buildRequest(String account, String password, String checkPassword) {
        UserRegisterRequest request = new UserRegisterRequest();
        request.setUserAccount(account);
        request.setUserPassword(password);
        request.setCheckPassword(checkPassword);
        return request;
    }

    // ==================== 参数为空 ====================

    @Test
    @DisplayName("参数为空 - 账号为空抛出异常")
    void userRegister_blankAccount_throwsException() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("", "12345678", "12345678")));
        assertEquals(40000, exception.getCode());
        assertEquals("参数为空", exception.getMessage());
    }

    @Test
    @DisplayName("参数为空 - 密码为空抛出异常")
    void userRegister_blankPassword_throwsException() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("testuser", "", "12345678")));
        assertEquals("参数为空", exception.getMessage());
    }

    @Test
    @DisplayName("参数为空 - 确认密码为空抛出异常")
    void userRegister_blankCheckPassword_throwsException() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("testuser", "12345678", null)));
        assertEquals("参数为空", exception.getMessage());
    }

    // ==================== 账号校验 ====================

    @Test
    @DisplayName("账号过短（3 位）抛出异常")
    void userRegister_accountTooShort_throwsException() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("abc", "12345678", "12345678")));
        assertEquals("用户账号长度需在 4 ~ 32 之间", exception.getMessage());
    }

    @Test
    @DisplayName("账号过长（33 位）抛出异常")
    void userRegister_accountTooLong_throwsException() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("a".repeat(33), "12345678", "12345678")));
        assertEquals("用户账号长度需在 4 ~ 32 之间", exception.getMessage());
    }

    @Test
    @DisplayName("账号含非法字符（中文）抛出异常")
    void userRegister_accountWithChinese_throwsException() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("用户账号测试", "12345678", "12345678")));
        assertEquals("账号只能包含字母、数字、下划线", exception.getMessage());
    }

    @Test
    @DisplayName("账号含非法字符（连字符）抛出异常")
    void userRegister_accountWithHyphen_throwsException() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("test-user", "12345678", "12345678")));
        assertEquals("账号只能包含字母、数字、下划线", exception.getMessage());
    }

    // ==================== 密码校验 ====================

    @Test
    @DisplayName("密码过短（7 位）抛出异常")
    void userRegister_passwordTooShort_throwsException() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("testuser", "1234567", "1234567")));
        assertEquals("用户密码过短", exception.getMessage());
    }

    @Test
    @DisplayName("密码过长（UTF-8 字节超 72）抛出异常")
    void userRegister_passwordTooLong_throwsException() {
        // 73 个 ASCII 字符 = 73 字节 > 72
        String longPassword = "a".repeat(73);
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("testuser", longPassword, longPassword)));
        assertEquals("用户密码过长", exception.getMessage());
    }

    @Test
    @DisplayName("密码 24 个中文（72 字节）恰好不超限，走到后续逻辑")
    void userRegister_passwordExactly72Bytes_passesLengthCheck() {
        // 24 个中文 = 72 字节，等于上限，不抛"密码过长"
        String password = "密".repeat(24);
        when(userMapper.selectCountByQuery(any())).thenReturn(0L);
        // 模拟 MyBatis-Flex 插入时回填雪花 ID 的行为
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return 1;
        });

        long userId = authService.userRegister(buildRequest("testuser", password, password));

        assertTrue(userId > 0);
    }

    @Test
    @DisplayName("两次密码不一致抛出异常")
    void userRegister_passwordMismatch_throwsException() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("testuser", "12345678", "87654321")));
        assertEquals("两次输入的密码不一致", exception.getMessage());
    }

    // ==================== 账号重复 ====================

    @Test
    @DisplayName("账号已存在（count > 0）抛出异常")
    void userRegister_duplicateAccount_throwsException() {
        when(userMapper.selectCountByQuery(any())).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("testuser", "12345678", "12345678")));
        assertEquals("账号重复", exception.getMessage());
        // 不应执行插入
        verify(userMapper, org.mockito.Mockito.never()).insert(any(User.class));
    }

    // ==================== 注册成功 ====================

    @Test
    @DisplayName("注册成功返回 userId，密码经 BCrypt 加密入库")
    void userRegister_success_returnsUserIdAndEncryptsPassword() {
        when(userMapper.selectCountByQuery(any())).thenReturn(0L);
        // 模拟 MyBatis-Flex 插入时回填雪花 ID 的行为
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return 1;
        });

        long userId = authService.userRegister(buildRequest("testuser", "12345678", "12345678"));

        assertTrue(userId > 0);

        // 验证入库的实体内容
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        User savedUser = captor.getValue();

        assertEquals("testuser", savedUser.getUserAccount());
        // 密码不是明文
        assertNotNull(savedUser.getUserPassword());
        assertNotEquals("12345678", savedUser.getUserPassword());
        // 密码可用 BCrypt 校验通过
        assertTrue(BCrypt.checkpw("12345678", savedUser.getUserPassword()));
    }

    // ==================== 数据库异常 ====================

    @Test
    @DisplayName("插入返回 0 抛出系统异常")
    void userRegister_insertReturnZero_throwsSystemError() {
        when(userMapper.selectCountByQuery(any())).thenReturn(0L);
        when(userMapper.insert(any(User.class))).thenReturn(0);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("testuser", "12345678", "12345678")));
        assertEquals(50000, exception.getCode());
        assertEquals("注册失败，数据库错误", exception.getMessage());
    }

    @Test
    @DisplayName("并发下唯一索引冲突（DuplicateKeyException）转为账号重复异常")
    void userRegister_duplicateKeyException_convertedToBusinessException() {
        when(userMapper.selectCountByQuery(any())).thenReturn(0L);
        when(userMapper.insert(any(User.class)))
                .thenThrow(new org.springframework.dao.DuplicateKeyException("Duplicate entry"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.userRegister(buildRequest("testuser", "12345678", "12345678")));
        assertEquals(40000, exception.getCode());
        assertEquals("账号重复", exception.getMessage());
    }
}
