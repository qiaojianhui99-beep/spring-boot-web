package org.example.springbootweb.model.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

@Data
public class UserRegisterRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 3191241716373120793L;

    /**
     * 账号
     */
    @Schema(description = "用户账号，4~32 位，仅字母、数字、下划线", example = "testuser")
    @NotBlank(message = "账号不能为空")
    @Size(min = 4, max = 32, message = "账号长度需在 4 ~ 32 位之间")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "账号只能包含字母、数字、下划线")
    private String userAccount;

    /**
     * 密码
     */
    @Schema(description = "密码，至少 8 位", example = "12345678")
    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 72, message = "密码长度需在 8 ~ 72 位之间")
    private String userPassword;

    /**
     * 确认密码
     */
    @Schema(description = "确认密码，需与密码一致", example = "12345678")
    @NotBlank(message = "确认密码不能为空")
    private String checkPassword;
}
