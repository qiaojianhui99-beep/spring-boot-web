package org.example.springbootweb.model.entity;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;
import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Table("user")                       // 声明对应数据库里的 user 表
public class User implements Serializable {

    /**
     * 主键：雪花 ID，应用层插入时自动生成，无需数据库自增
     * @JsonSerialize 把 Long 转成字符串返回，避免前端 JS 大数精度丢失
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Id(keyType = KeyType.Generator, value = "snowFlakeId")
    private Long id;

    /** 登录账号，唯一 */
    private String userAccount;

    /** 密码（加密后存储） */
    private String userPassword;

    /** 用户昵称 */
    private String userName;

    /** 用户头像 */
    private String userAvatar;

    /** 用户简介 */
    private String userProfile;

    /** 用户角色：user / admin */
    private String userRole;

    private LocalDateTime editTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /**
     * 逻辑删除标记：0 未删 / 1 已删。
     * isLogicDelete = true 配置后：
     *  - 所有查询自动追加 isDelete = 0 条件
     *  - deleteById() 实际执行 UPDATE ... SET isDelete = 1
     */
    @Column(isLogicDelete = true)
    private Integer isDelete;
}