# Spring Boot 接入 MySQL + MyBatis-Flex 操作指南

> 适用环境：Spring Boot 4.2.1 / Java 21 / macOS（Docker 已就绪）
> 目标：从零把 MySQL 接入本项目，并跑通一套增删改查（CRUD）

---

## 〇、选型说明（先看，避免踩坑）

| 事项 | 结论 |
|---|---|
| 数据库 | MySQL 8.0，用 Docker 启动，不动系统环境 |
| ORM | MyBatis-Flex，最新版 **1.10.8** |
| ⚠️ 兼容性风险 | MyBatis-Flex 官方只有 `boot2` / `boot3` starter，**没有 boot4 版本**。本项目是 Spring Boot 4.2.1，需用 boot3 starter 实测。若启动报错，见文末「常见坑 #1」的三个备选方案 |
| 小提示 | 本机已拉取过 `mysql:8.0` 镜像，Docker 启动会很快 |

---

## 一、用 Docker 启动 MySQL

```bash
docker run -d \
  --name springboot-mysql \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=123456 \
  -e MYSQL_DATABASE=springboot_web \
  mysql:8.0
```

参数解释：
- `--name springboot-mysql`：容器名，方便后续管理
- `-p 3306:3306`：把容器的 3306 端口映射到本机
- `MYSQL_ROOT_PASSWORD`：root 密码（学习环境用 123456 即可）
- `MYSQL_DATABASE`：启动时自动创建名为 `springboot_web` 的库，省一步建库

**验证是否就绪**（MySQL 首次初始化约需 10~30 秒，别急着重连）：

```bash
docker ps                                          # 看容器是否 Up
docker exec -it springboot-mysql mysql -uroot -p123456 -e "SELECT 1;"
```

常用管理命令：

```bash
docker stop springboot-mysql      # 停止（数据不丢）
docker start springboot-mysql     # 再次启动
docker rm -f springboot-mysql     # 彻底删除容器（下次重跑上面的 run 命令）
```

> 进阶：正式一点的做法是加 `-v mysql-data:/var/lib/mysql` 做数据卷持久化，容器删了数据还在。学习阶段可以先不加。

---

## 二、pom.xml 添加依赖

在 `<dependencies>` 中加入两块：

```xml
<!-- MyBatis-Flex ORM（暂用 boot3 starter，兼容性见文档开头说明） -->
<dependency>
    <groupId>com.mybatis-flex</groupId>
    <artifactId>mybatis-flex-spring-boot3-starter</artifactId>
    <version>1.10.8</version>
</dependency>

<!-- MySQL 驱动（版本由 Spring Boot parent 统一管理，不用写版本号） -->
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <scope>runtime</scope>
</dependency>
```

**另外还要改一处（容易漏）**：本项目在 `maven-compiler-plugin` 里显式配置了 `annotationProcessorPaths`（目前只有 lombok）。一旦配了这个节点，**只有列在里面的注解处理器会生效**，所以要给 MyBatis-Flex 的 APT 也加上。`default-compile` 和 `default-testCompile` **两个 execution 都要加**：

```xml
<annotationProcessorPaths>
    <path>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
    </path>
    <path>
        <groupId>com.mybatis-flex</groupId>
        <artifactId>mybatis-flex-processor</artifactId>
        <version>1.10.8</version>
    </path>
</annotationProcessorPaths>
```

这个 processor 的作用：编译期自动生成 `UserTableDef` 这样的「表定义类」，让你能用 `USER.NAME.eq("x")` 这种类型安全的方式写查询条件，字段改名时编译期就能发现错误。

---

## 三、配置 application.yaml

在 `spring:` 节点下加 `datasource`，并新增 `mybatis-flex` 节点：

```yaml
spring:
  application:
    name: spring-boot-web
  datasource:
    url: jdbc:mysql://localhost:3306/springboot_web?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: root
    password: "123456"
    driver-class-name: com.mysql.cj.jdbc.Driver

# MyBatis-Flex
mybatis-flex:
  configuration:
    # 控制台打印实际执行的 SQL，学习阶段强烈建议开着
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
    # 数据库下划线列名 user_name 自动映射到 Java 驼峰属性 userName
    map-underscore-to-camel-case: true
```

URL 参数逐个解释：
- `serverTimezone=Asia/Shanghai`：不设时区，时间字段会差 8 小时
- `allowPublicKeyRetrieval=true`：MySQL 8 默认用 `caching_sha2_password` 认证，不加这个第一次连接会报错
- `useSSL=false`：本机学习环境关掉 SSL，省心

> 好习惯：真实项目里密码不要写死提交到 git，可以用 `${MYSQL_PASSWORD:123456}` 这种写法从环境变量读，冒号后面是默认值。

---

## 四、建表

进容器执行 SQL（也可以用 Navicat / DataGrip / IDEA 自带的 Database 面板连 `localhost:3306` 可视化操作）：

```bash
docker exec -it springboot-mysql mysql -uroot -p123456 springboot_web
```

```sql
-- 用户表（基于你的 DDL，唯一改动：主键改雪花 ID，去掉了 auto_increment）
create table if not exists user
(
    id           bigint                                 not null comment 'id' primary key,
    userAccount  varchar(256)                           not null comment '账号',
    userPassword varchar(512)                           not null comment '密码',
    userName     varchar(256)                           null comment '用户昵称',
    userAvatar   varchar(1024)                          null comment '用户头像',
    userProfile  varchar(512)                           null comment '用户简介',
    userRole     varchar(256) default 'user'            not null comment '用户角色：user/admin',
    editTime     datetime     default CURRENT_TIMESTAMP not null comment '编辑时间',
    createTime   datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime   datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete     tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_userAccount (userAccount),
    INDEX idx_userName (userName)
) comment '用户' collate = utf8mb4_unicode_ci;
```

几个设计点的说明：

1. **为什么去掉了 `auto_increment`**：呼应前面定的雪花 ID 方案 —— id 由应用层在 insert 时生成，数据库不再自增。如果你又想要自增又想用这份 DDL，把 `not null` 改回 `bigint auto_increment` 并把实体注解换回 `@Id(keyType = KeyType.Auto)` 即可，二选一。
2. **列名是驼峰（userAccount）而不是下划线（user_account）**：MyBatis-Flex 默认直接拿实体字段名当列名，驼峰列名正好和 Java 字段一一对应，**不需要任何额外配置就能映射**。不过业界惯例是 snake_case，你保持和团队/教程统一就行，别混用。
3. **`isDelete` 是逻辑删除字段**：配合 Flex 的 `@Column(isLogicDelete = true)`（见下面实体），配置后所有查询会自动追加 `isDelete = 0` 条件，`deleteById` 实际执行的是 `UPDATE ... SET isDelete = 1`，数据不会真删 —— 这是用户表这种核心数据的标配做法。
4. **`editTime` 和 `updateTime` 功能重复**：原案例里两个都有，留着不影响使用；自己设计新表时留一个就够。
5. **`userPassword varchar(512)`**：密码必须加密后存储（BCrypt 或 MD5+盐），明文入库是大忌。

**⚠️ 雪花 ID 必须配套的一个坑**：雪花 ID 是超过 JavaScript 安全整数范围（2^53）的大数，直接以数字形式返回给前端，末几位会被截断变成错误数据。所以实体里的 id 要序列化成字符串返回（见 §五实体代码）。

---

## 五、写实体类和 Mapper

**`org.example.springbootweb.entity.User`**：

```java
package org.example.springbootweb.entity;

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
    @Id(keyType = KeyType.Generator, value = "snowflake")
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
```

> 注意：实体里**没有**给 `isDelete` / 时间字段手动赋值的地方 —— `isDelete` 有数据库默认值 0，三个时间字段靠数据库的 `DEFAULT CURRENT_TIMESTAMP` 自动填充，代码里都不用管。列名是驼峰且与字段名完全一致，所以不需要 `@Column("xxx")` 指定列名。
>
> 另一个注意点：import 用的是 `tools.jackson.*` 而不是 `com.fasterxml.jackson.*` —— Spring Boot 4 默认使用 Jackson 3，databind 模块的包名从 `com.fasterxml.jackson` 改成了 `tools.jackson`（只有注解包 `com.fasterxml.jackson.annotation` 保持不变）。如果 IDEA 提示「无法解析符号 databind」，先检查 import 前缀；**不要**用 IDEA 的「添加 Maven 依赖项」快速修复，那会引入老的 Jackson 2，方向反了。

**`org.example.springbootweb.mapper.UserMapper`**：

```java
package org.example.springbootweb.mapper;

import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.springbootweb.entity.User;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
```

核心点：继承 `BaseMapper<User>` 之后，**一行 SQL 都不用写**，就自动拥有 `insert` / `deleteById` / `updateById` / `selectOneById` / `selectListByQuery` / `paginate` 等一堆方法。

---

## 六、补上 Service 层（业务逻辑层）

前面 Controller 直接注入 Mapper 是为了先跑通链路的简化写法。**正规项目必须有 Service 层**，三层各司其职：

```
Controller（接口层）   只做：接收参数 → 调 Service → 包装 BaseResponse
Service（业务层）      承载业务规则：账号查重、密码加密、组合多步操作、事务边界（@Transactional 加在这里）
Mapper（数据层）       只负责和数据库交互，一条 SQL 对应一个方法
```

为什么不能省？比如「注册」背后其实是「查重 → 加密 → 插入」三步：写进 Controller 的话，这三步没法被其他 Controller 复用、没法单独写单元测试、事务也没地方加。业务逻辑一旦超过一行，就应该下沉到 Service。

**`org.example.springbootweb.service.UserService`**（接口继承 Flex 的 `IService<User>`，自带 `getById` / `removeById` / `updateById` / `save` 等通用方法，自定义方法只写业务特有的）：

```java
package org.example.springbootweb.service;

import com.mybatisflex.core.service.IService;
import org.example.springbootweb.entity.User;

import java.util.List;

public interface UserService extends IService<User> {

    /** 注册：校验账号唯一 + 加密密码 + 插入，返回新用户 id */
    long register(String userAccount, String userPassword, String userName);

    /** 按昵称模糊搜索 */
    List<User> searchByUserName(String keyword);
}
```

**`org.example.springbootweb.service.impl.UserServiceImpl`**：

```java
package org.example.springbootweb.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import org.example.springbootweb.entity.User;
import org.example.springbootweb.entity.table.UserTableDef;
import org.example.springbootweb.exception.BusinessException;
import org.example.springbootweb.exception.ErrorCode;
import org.example.springbootweb.mapper.UserMapper;
import org.example.springbootweb.service.UserService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    public long register(String userAccount, String userPassword, String userName) {
        // 1. 业务校验：账号被占用就抛异常，由你已有的 GlobalExceptionHandler 统一兜底
        long count = mapper.selectCountByQuery(
                QueryWrapper.create().where(UserTableDef.USER.USER_ACCOUNT.eq(userAccount)));
        if (count > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号已存在");
        }
        // 2. 组装数据并落库
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(userPassword);   // TODO 实际项目先加密（BCrypt / MD5+盐）再存
        user.setUserName(userName);
        user.setUserRole("user");
        mapper.insert(user);
        return user.getId();
    }

    @Override
    public List<User> searchByUserName(String keyword) {
        QueryWrapper query = QueryWrapper.create()
                .where(UserTableDef.USER.USER_NAME.like(keyword))
                .orderBy(UserTableDef.USER.ID.desc());
        return mapper.selectListByQuery(query);
    }
}
```

要点：`ServiceImpl` 里直接用继承来的 `mapper` 字段就能访问 `UserMapper`；如果将来一个方法里有多次写库操作（如「建用户 + 初始化配置表」），在方法上加 `@Transactional(rollbackFor = Exception.class)` 即可保证原子性 —— 这就是事务边界放 Service 的原因。

---

## 七、Controller 改成薄薄一层

**`org.example.springbootweb.controller.UserController`**（注入 `UserService` 而不是 Mapper）：

```java
package org.example.springbootweb.controller;

import jakarta.annotation.Resource;
import org.example.springbootweb.common.BaseResponse;
import org.example.springbootweb.common.ResultUtils;
import org.example.springbootweb.entity.User;
import org.example.springbootweb.service.UserService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;

    /** 注册：POST /api/user/register?userAccount=zhangsan&userPassword=123456&userName=三三 */
    @PostMapping("/register")
    public BaseResponse<?> register(String userAccount, String userPassword, String userName) {
        return ResultUtils.success(userService.register(userAccount, userPassword, userName));
    }

    /** 按主键查：GET /api/user/1 */
    @GetMapping("/{id}")
    public BaseResponse<?> getUser(@PathVariable Long id) {
        return ResultUtils.success(userService.getById(id));
    }

    /** 按昵称模糊搜索：GET /api/user/search?keyword=三 */
    @GetMapping("/search")
    public BaseResponse<?> search(String keyword) {
        return ResultUtils.success(userService.searchByUserName(keyword));
    }

    /** 改昵称：PUT /api/user/1?userName=新昵称 */
    @PutMapping("/{id}")
    public BaseResponse<?> updateName(@PathVariable Long id, String userName) {
        User user = new User();
        user.setId(id);
        user.setUserName(userName);   // 只 set 过的字段才会出现在 UPDATE 语句里
        return ResultUtils.success(userService.updateById(user));
    }

    /** 删除：逻辑删除生效后，实际执行的是 UPDATE ... SET isDelete = 1 */
    @DeleteMapping("/{id}")
    public BaseResponse<?> deleteUser(@PathVariable Long id) {
        return ResultUtils.success(userService.removeById(id));
    }
}
```

注意 Controller 里已经看不到任何 SQL 和 QueryWrapper 了 —— 它只关心「HTTP 进、BaseResponse 出」。以后加接口（比如登录、分页查询），在 `UserService` 加方法、Controller 调用即可。

---

## 八、启动验证

```bash
./mvnw spring-boot:run
```

看到启动日志没有报错即成功。然后逐个验证：

```bash
curl -X POST 'http://localhost:8123/api/user/register?userAccount=zhangsan&userPassword=123456&userName=三三'
curl 'http://localhost:8123/api/user/1'
curl 'http://localhost:8123/api/user/search?keyword=三'
curl -X PUT 'http://localhost:8123/api/user/1?userName=新昵称'
curl -X DELETE 'http://localhost:8123/api/user/1'
```

两个值得特意验证的行为：
- **重复注册**：把第一条 curl 原样再发一次，应该返回 `code: 40000, message: 账号已存在` —— 这说明 Service 层的业务校验和你已有的全局异常处理器已经串起来了
- **逻辑删除**：删除后用 `GET /api/user/1` 查一次，查不到就是生效了（数据库里记录还在，只是 `isDelete` 变成了 1）

同时观察控制台：因为开了 SQL 日志，每次请求都会打印实际执行的 SQL 和参数，这是学习 MyBatis-Flex 最直观的方式。也可以打开 Knife4j 文档页调试：`http://localhost:8123/api/doc.html`

---

## 常见坑（重点收藏）

**#1 启动报错（Boot 4 + boot3 starter 兼容性）**
如果启动时抛 `ClassNotFoundException` / `NoSuchMethodError` 之类与 `SqlSessionFactory`、自动配置相关的错，说明 MyBatis-Flex 1.10.8 的 boot3 starter 与 Spring Boot 4.2 不兼容，三个方案按优先级试：
1. 把 `mybatis-flex-spring-boot3-starter` 换成其依赖的 `mybatis-flex-core` + 手动注册 `SqlSessionFactory` Bean（改动大，不推荐新手）；
2. 查一下 Maven Central 是否已发布 `mybatis-flex-spring-boot4-starter`（发出来就直接换）；
3. 实在不行退一步：ORM 换 Spring Data JPA（Boot 4 官方支持，零兼容问题），或把项目 Spring Boot 版本降到 3.5.x。

**#2 第一次连接报 `Public Key Retrieval is not allowed`**
URL 里加 `allowPublicKeyRetrieval=true`（本文配置已含）。

**#3 时间差 8 小时**
URL 里加 `serverTimezone=Asia/Shanghai`（已含）。

**#4 改了实体字段但 `UserTableDef` 没更新**
APT 是编译期生成，重新 `mvn compile`；IDEA 里如果还报红，Build → Rebuild Project。

**#5 容器连不上**
先 `docker ps` 确认容器 Up 且端口映射是 `0.0.0.0:3306->3306`；MySQL 首次启动初始化需要十几秒。

---

## 后续进阶路线

1. **分页查询**：`userService.page(Page.of(pageNum, pageSize), query)`，配合你已有的 `PageRequest` 类
2. **事务**：Service 方法上加 `@Transactional(rollbackFor = Exception.class)`，多次写库操作保证原子性
3. **参数对象化**：把 Controller 方法的一堆 String 参数换成 DTO 类（如 `UserRegisterRequest`），配合参数校验注解，接口更规范
4. **代码生成器**：`mybatis-flex-codegen`，从已有表反向生成实体/Mapper/Service 全套
5. **Redis**：本机已装 Redis，下一步可以练缓存（比如用户查询结果缓存）

---
*文档版本：2026-12-20 · 环境：Spring Boot 4.2.1 / Java 21 / MySQL 8.0 / MyBatis-Flex 1.10.8*
