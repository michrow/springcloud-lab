# Spring Boot 单元测试知识点

## 一、测试框架概述

Spring Boot 提供了一套完整的测试支持框架，它基于业界最流行的测试框架进行整合，开箱即用。通过引入 `spring-boot-starter-test` 依赖，可以同时获得 JUnit 5、AssertJ、Mockito 和 Spring Test 等测试框架的支持，无需额外配置。

### 1.1 核心依赖说明

`spring-boot-starter-test` 是 Spring Boot 为测试提供的启动器依赖，**包含了测试所需的所有核心框架**。这意味着我们不需要单独引入 JUnit、AssertJ 或 Mockito 的依赖，Spring Boot 已经帮我们做好了版本管理和整合工作。

主要包含的测试框架及其作用：

| 框架 | 作用 | 说明 |
|------|------|------|
| **JUnit 5** | 测试框架核心 | Spring Boot 2.4+ 默认使用 JUnit 5，是 Java 单元测试的事实标准 |
| **AssertJ** | 流式断言库 | 提供更流畅、更易读的断言语法，支持链式调用 |
| **Mockito** | Mock 对象框架 | 用于创建测试替身，模拟依赖对象的行为 |
| **Spring Test** | Spring 测试支持 | 提供 Spring 容器测试、MockMvc 等集成测试能力 |
| **HtmlUnit** | Web 页面测试 | 用于测试 Web 页面，可以无浏览器渲染 HTML |
| **JsonPath** | JSON 断言 | 提供类似 XPath 的 JSON 数据查询和断言能力 |

```xml
<!-- Spring Boot Test 依赖 (已包含以下所有) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>

<!-- 注意：spring-boot-starter-test 包含的依赖版本由 Spring Boot 统一管理，
     不需要也不应该单独引入以下依赖（除非需要特定版本）
     - JUnit 5 (junit-jupiter)
     - AssertJ
     - Mockito
     - Spring Test
     - HtmlUnit
     - JsonPath
     - Jackson
-->
```

### 1.2 测试注解层次结构

Spring Boot Test 提供了多种**测试切片注解**，每个注解只加载应用上下文的一部分，这使得测试可以更快地启动并专注于特定层面。

**为什么要使用切片测试？**
- **加载速度**：完整应用上下文可能需要数十秒启动，切片测试只需几秒
- **隔离性**：只测试关注的部分，不受其他组件影响
- **专注性**：明确测试边界，更容易发现问题

```
@SpringBootTest                    # 完整应用上下文（启动最慢，适合集成测试）
    │
    ├── @WebMvcTest          # 只加载 Web 层（Controller、Filter、Interceptor）
    │                        # 适用于：Controller 层测试
    │
    ├── @WebFluxTest         # 只加载 WebFlux 层（响应式 Web 测试）
    │                        # 适用于：WebFlux Controller 测试
    │
    ├── @DataJpaTest         # 只加载 JPA 相关配置
    │                        # 适用于：Repository 测试，自动配置内存数据库
    │
    ├── @DataMongoTest       # 只加载 MongoDB 相关配置
    │                        # 适用于：MongoDB Repository 测试
    │
    ├── @DataRedisTest       # 只加载 Redis 相关配置
    │                        # 适用于：Redis Repository 测试
    │
    ├── @JdbcTest            # 简化 JDBC 配置（无 JPA）
    │                        # 适用于：JDBC 测试
    │
    ├── @JsonTest            # 只加载 JSON 序列化/反序列化配置
    │                        # 适用于：JSON 序列化测试
    │
    ├── @RestClientTest      # 只加载 REST 客户端相关配置
    │                        # 适用于：REST 客户端测试
    │
    └── @BootTestConfiguration # 自定义测试配置，与 @Configuration 类似
```

**选择建议**：
- 如果测试需要真实 Spring 容器（如测试事务），使用 `@SpringBootTest`
- 如果只测试 Web 层（Controller），使用 `@WebMvcTest`
- 如果只测试数据层（Repository），使用 `@DataJpaTest` 或自定义切片

---

## 二、JUnit 5 核心注解详解

JUnit 5 是 Java 8 以后推出的新一代测试框架，相比 JUnit 4 有重大改进。Spring Boot 2.4 开始默认使用 JUnit 5，不再支持 JUnit 4（但可以通过配置兼容）。

### 2.1 基础测试注解

JUnit 5 提供了一系列基础注解来标记和配置测试方法。**正确理解这些注解是编写测试的基础**。

| 注解 | 说明 | 使用场景 |
|------|------|----------|
| `@Test` | **必须注解**，标记方法为测试方法 | 任何测试方法都需要此注解 |
| `@DisplayName` | 为测试指定可读性更好的显示名称 | 测试类或方法上，提高报告可读性 |
| `@Disabled` | 临时禁用测试 | 跳过正在修复的测试、有已知问题的测试 |
| `@Tag` | 为测试添加标签，用于分组过滤 | 按标签选择性地运行测试，如 @Tag("slow") |

**使用建议**：
- `@DisplayName` 推荐使用**中文描述**，可以清晰地表达测试意图
- `@Disabled` 应该添加**原因说明**，方便团队了解为什么跳过
- `@Tag` 可以替代 JUnit 4 中的测试分组概念，用于 Maven/Spring 标签过滤

```java
@DisplayName("用户服务测试")
@Tag("service")  // 可用于 Maven: mvn test -Dgroups="service"
class UserServiceTest {

    @Test
    @DisplayName("查询用户 - 成功场景")
    void testFindUser() {
        // 测试逻辑
    }

    @Test
    @Disabled("等待修复 Bug #123 - 用户名特殊字符处理问题")
    void testPending() {
        // 不会执行
    }
}
```

### 2.2 生命周期注解执行顺序

JUnit 5 提供了四个生命周期注解，用于在测试执行的不同阶段进行初始化和清理工作。**理解执行顺序对于正确配置测试资源非常重要**。

执行顺序图解（**一个测试方法的完整生命周期**）：

```
┌─────────────────────────────────────────────────────┐
│                    测试类实例化                         │
│           （每个测试方法都会创建新实例）                    │
└─────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────┐
│ @BeforeAll (static) - 类级别初始化                    │
│   • 必须是 static 方法                               │
│   • 只执行一次（在所有测试之前）                         │
│   • 用于初始化expensive（昂贵）资源，如数据库连接         │
│   • 如果初始化失败，所有测试都不会执行                    │
└─────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────┐
│              @BeforeEach - 每个测试前                 │
│   • 每个测试方法执行前都会调用                          │
│   • 用于准备测试数据、重置状态                          │
│   • 注意：实例变量会在每个测试后重新创建                  │
│                        │                            │
│                   ┌────┴────┐                       │
│                   │  @Test  │  ← 被测试的方法        │
│                   └────┬────┘                       │
│                        │                            │
│              @AfterEach - 每个测试后                 │
│   • 每个测试方法执行后都会调用                          │
│   • 用于清理测试数据、释放临时资源                       │
└─────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────┐
│ @AfterAll (static) - 类级别清理                      │
│   • 必须是 static 方法                               │
│   • 只执行一次（在所有测试之后）                         │
│   • 用于释放 @BeforeAll 分配的资源                    │
└─────────────────────────────────────────────────────┘
```

**关键理解点**：

1. **@BeforeAll 和 @AfterAll 必须是 static**：因为它们在实例创建之前和之后执行
2. **每个测试方法都会创建新的测试类实例**：这是 JUnit 5 的改进，确保测试隔离
3. **实例变量在每个测试之间不共享**：避免了测试顺序依赖问题

**使用场景示例**：

```java
class LifecycleDemoTest {

    private static Connection dbConnection;  // 共享连接

    @BeforeAll
    static void initAll() {
        // 初始化昂贵资源（数据库连接、线程池等）
        // 只执行一次
        dbConnection = Database.connect();
    }

    @BeforeEach
    void setUp() {
        // 每个测试前执行
        // 准备测试数据
    }

    @Test
    void testOne() { }

    @Test
    void testTwo() { }

    @AfterEach
    void tearDown() {
        // 每个测试后执行
        // 清理测试数据
    }

    @AfterAll
    static void cleanAll() {
        // 释放资源
        dbConnection.close();
    }
}
```

### 2.3 测试执行顺序

**默认情况下，JUnit 5 不保证测试方法的执行顺序**。这实际上是**好事**，因为它强制测试之间保持独立。

如果确实需要控制执行顺序（如测试有依赖关系，或为了更容易复现问题），可以使用以下方式：

| 方式 | 说明 | 使用场景 |
|------|------|----------|
| `@TestMethodOrder(MethodOrderer.MethodName.class)` | 按方法名字母顺序 | 简单场景 |
| `@TestMethodOrder(MethodOrderer.DisplayName.class)` | 按 @DisplayName 排序 | 需要中文显示顺序 |
| `@TestMethodOrder(MethodOrderer.OrderAnnotation.class)` | 按 @Order 注解排序 | **最常用**，显式指定顺序 |
| `@TestMethodOrder(MethodOrderer.Random.class)` | 随机顺序 | 检测测试间依赖 |

**注意**：即使可以使用 @Order 控制顺序，**仍然强烈建议测试之间保持独立**，不要依赖执行顺序。

```java
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)  // 按 @Order 注解排序
class OrderedTest {

    @Test
    @Order(3)  // 第三个执行
    void third() { }

    @Test
    @Order(1)  // 第一个执行
    void first() { }

    @Test
    @Order(2)  // 第二个执行
    void second() { }
}
```

---

## 三、条件测试执行

**条件测试允许我们根据特定条件（如操作系统、JVM 版本、环境变量等）动态决定是否执行某个测试。** 这在跨平台测试、特定环境验证等场景下非常有用。

**使用场景**：
- 跨平台测试：某些功能只在特定操作系统上验证
- JDK 版本测试：新特性只在特定 JDK 版本上测试
- CI/CD 区分：只在 CI 环境执行特定测试
- 功能开关：某些功能需要特定配置才启用

### 3.1 基于系统的条件

`@EnabledOnOs` 和 `@DisabledOnOs` 注解用于控制测试是否在特定操作系统上执行。这对于**平台相关功能测试**非常有用。

**常用操作系统枚举值**：`OS.LINUX`、`OS.MAC`、`OS.WINDOWS`、`OS.SOLARIS`、`OS.AIX` 等。

**注意**：这里的 OS 是 `org.junit.jupiter.api.condition.OS` 类，不是 `java.lang.OperatingSystem`。

```java
// 场景1：只在 Linux 上运行（如文件路径测试）
@Test
@EnabledOnOs(OS.LINUX)
void testOnLinux() { }

// 场景2：只在 Windows 上运行
@Test
@EnabledOnOs(OS.WINDOWS)
void testOnWindows() { }

// 场景3：支持多个操作系统
@Test
@EnabledOnOs({OS.LINUX, OS.MAC})  // Linux 或 Mac
void testOnLinuxOrMac() { }

// 场景4：在 Windows 上禁用
@Test
@DisabledOnOs(OS.WINDOWS)
void notOnWindows() { }
```

### 3.2 基于 JVM 条件的测试

`@EnabledOnJre` 和 `@DisabledOnJre` 注解用于控制测试是否在特定 JDK 版本上执行。这对于**JDK 版本相关特性测试**很有用。

**常用 JRE 枚举值**：`JRE.JAVA_8`、`JRE.JAVA_9`、`JRE.JAVA_10` ... `JRE.JAVA_21`、`JRE.JAVA_22`，以及 `JRE.ANY`（任意版本）。

```java
// 场景1：只在 Java 17+ 上运行（新特性测试）
@Test
@EnabledOnJre({JRE.JAVA_17, JRE.JAVA_21})
void testOnJava17Or21() { }

// 场景2：Java 8 上禁用
@Test
@DisabledOnJre(JRE.JAVA_8)
void notOnJava8() { }

// 场景3：Java 11 及以上
@Test
@EnabledForJreRange(min = JRE.JAVA_11)
void testMinJava11() { }
```

### 3.3 自定义条件

除了预定义的系统条件，JUnit 5 还支持**完全自定义的条件**，通过 `@EnabledIf` 和 `@DisabledIf` 注解实现。

**使用场景**：
- 根据系统属性启用/禁用测试
- 根据环境变量启用/禁用测试
- 根据配置文件启用/禁用测试
- 任意自定义条件逻辑

```java
// 场景1：根据系统属性启用
@Test
@EnabledIfSystemProperty(named = "build.profile", matches = "integration")
void testIntegrationOnly() {
    // 只在 -Dbuild.profile=integration 时运行
}

// 场景2：根据环境变量启用
@Test
@EnabledIfEnvironmentVariable(named = "CI", matches = "true")
void testCiOnly() {
    // 只在 CI=true 环境变量时运行
}

// 场景3：自定义条件方法
@Test
@EnabledIf("customCondition")
void testConditional() {
    // 只有 customCondition() 返回 true 时才执行
}

// 自定义条件方法（必须是类内可访问的方法）
boolean customCondition() {
    // 可以访问类属性进行复杂判断
    return System.getProperty("feature.x").equals("enabled");
}
```

---

## 四、Mockito 高级用法

Mockito 是 Java 领域最流行的 Mock 框架，用于创建测试替身（Test Double），隔离被测试类的依赖。**理解 Mockito 的各种用法是编写高质量单元测试的关键**。

### 4.1 @Mock vs @Spy 深度对比

这是 Mockito 中最容易混淆的概念。**简单来说**：
- `@Mock` 创建一个**完全的模拟对象**，所有方法都不会执行真实逻辑
- `@Spy` 创建一个**部分的模拟对象**，默认调用真实方法，只在被 stub 时才覆盖行为

**使用建议**：
- **优先使用 @Mock**：大多数情况下，我们希望完全控制被测试对象的依赖行为
- **使用 @Spy 的场景**：当需要测试真实方法与模拟方法混合存在的场景，或逐步过渡遗留代码的测试

**行为差异对比**：

| 行为 | @Mock | @Spy |
|------|-------|------|
| 方法调用 | 返回默认值（null、0、false、空集合） | 调用真实方法 |
| 添加元素 | 不执行任何操作 | 真实添加到集合 |
| 读取元素 | 返回 null | 真实从集合获取 |
| size() | 返回 0 | 返回真实大小 |
| 集合是否为空 | isEmpty() 返回 true | isEmpty() 返回 false |

```java
@ExtendWith(MockitoExtension.class)
class MockVsSpyDeepTest {

    // @Mock: 完全模拟，所有方法返回值都是默认值
    @Mock
    private List<String> mockList;

    // @Spy: 部分模拟，调用真实方法，除非被 stub
    @Spy
    private List<String> spyList = new ArrayList<>();

    @Test
    void mockBehavior() {
        // size() 返回默认值 0
        assertThat(mockList.size()).isEqualTo(0);
        // get(0) 返回默认值 null
        assertThat(mockList.get(0)).isNull();
        // add() 不执行任何操作
        mockList.add("test");
        // 仍然是空的
        assertThat(mockList).isEmpty();
    }

    @Test
    void spyBehavior() {
        // size() 调用真实方法，返回 0
        assertThat(spyList.size()).isEqualTo(0);
        // get(0) 调用真实方法，抛异常
        assertThatThrownBy(() -> spyList.get(0))
            .isInstanceOf(IndexOutOfBoundsException.class);

        // add() 调用真实方法
        spyList.add("test");
        assertThat(spyList).hasSize(1);
    }

    @Test
    void spyWithStubbing() {
        // 先调用真实方法
        spyList.add("real");

        // 覆盖 size() 方法
        doReturn(100).when(spyList).size();
        assertThat(spyList.size()).isEqualTo(100);

        // size() 仍然返回 100，但其他方法仍然调用真实方法
        assertThat(spyList).hasSize(1); // 这里调用真实方法
    }
}
```

### 4.2 @InjectMocks 自动注入

`@InjectMocks` 是 Mockito 提供的一个非常方便的注解，**它会自动将被 @Mock 注解的依赖注入到被测试对象中**。这大大减少了手动设置的工作量。

**工作原理**：
1. Mockito 会查找测试类中所有 @Mock 注解的字段
2. 尝试通过构造函数注入、setter 注入或字段注入的方式，将这些 Mock 对象注入到 @InjectMocks 标注的对象中
3. 优先使用构造函数注入

**限制**：
- `@InjectMocks` 不支持接口（因为无法确定实现类）
- 如果有多个构造函数，Mockito 会尝试使用可注入最多的那个
- 对于复杂的依赖注入场景，可能需要手动创建对象

```java
@ExtendWith(MockitoExtension.class)
class InjectMocksTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private UserService userService; // 自动注入 Mock 对象

    @Test
    void testAutoInjection() {
        // userService 内部已经注入了 userRepository 和 emailService
        User user = new User(1L, "Alice");
        when(userRepository.findById(1L)).thenReturn(user);

        User result = userService.getUser(1L);

        assertThat(result.getName()).isEqualTo("Alice");
        verify(userRepository).findById(1L);
    }
}
```

### 4.3 @MockBean vs @SpyBean (Spring 集成)

```java
@SpringBootTest
class SpringIntegrationTest {

    // @MockBean: 替换 Spring 容器中的 Bean
    @MockBean
    private ExternalApiService externalApiService;

    // @SpyBean: 包装 Spring 容器中的 Bean
    @SpyBean
    private UserRepository userRepository;

    @Autowired
    private PaymentService paymentService;

    @Test
    void testMockBean() {
        // ExternalApiService 被完全模拟
        when(externalApiService.getRate()).thenReturn(7.5);
        // 不会调用真实 API
        double rate = externalApiService.getRate();
        assertThat(rate).isEqualTo(7.5);
    }

    @Test
    void testSpyBean() {
        // UserRepository 保留真实方法，只在需要时覆盖
        doReturn(Optional.of(new User())).when(userRepository).findById(1L);

        User user = userRepository.findById(1L); // 返回 mock 值
        userRepository.save(new User()); // 调用真实方法
    }
}
```

### 4.4 深度 Stub (Deep Stubs)

**Deep Stubs（深度 Stub）** 是一种简化嵌套对象 Mock 的技术。当被测试代码依赖于嵌套对象链时（如 `orderService.getUser().getAddress().getCity()`），使用 Deep Stubs 可以避免创建多层 Mock 对象。

**使用场景**：
- 被测试方法需要访问深层嵌套对象的属性或方法
- 避免编写繁琐的多层 Mock 设置代码

```java
@ExtendWith(MockitoExtension.class)
class DeepStubsTest {

    @Mock
    private OrderService orderService;

    @Test
    void testDeepStubs() {
        // 使用 deep stubs 简化嵌套 mock
        // 无需为 getUser() 和 getAddress() 分别创建 Mock
        when(orderService.getUser().getAddress().getCity())
            .thenReturn("Beijing");

        String city = orderService.getUser().getAddress().getCity();
        assertThat(city).isEqualTo("Beijing");
    }
}
```

**深度 Stub 的限制（重要）**

深度 Stub 在某些场景下**不支持或行为不稳定**，特别是：

1. **Final 类或 Final 方法**：如 `HttpClient.response()` 返回的对象是 final 类
2. **Static 方法返回的对象**：如 `HttpResponse.statusCode()` 是静态方法
3. **第三方库的对象**：如 OkHttp、Apache HttpClient、RestTemplate 的响应对象

**问题示例**：

```java
@ExtendWith(MockitoExtension.class)
class HttpClientDeepStubTest {

    @Mock
    private HttpClient httpClient;

    @Test
    void testDeepStubHttpClient() {
        // ❌ 错误：假设 HttpClient.get() 返回一个 Response 对象，
        // 我们想 mock Response 的 getStatusCode() 方法
        // 这种深度 Stub 通常会失败
        when(httpClient.get(anyString()).getStatusCode()).thenReturn(200);
        when(httpClient.get(anyString()).getBody()).thenReturn("response body");
        // 问题：getStatusCode() 和 getBody() 通常返回的是真实对象，不是 Mock
    }
}
```

**解决方案：使用 thenAnswer() 动态创建返回对象**

```java
@ExtendWith(MockitoExtension.class)
class HttpClientAnswerTest {

    @Mock
    private HttpClient httpClient;

    @Test
    void testHttpClientWithAnswer() {
        // ✅ 正确：使用 thenAnswer 动态创建返回对象
        when(httpClient.get(anyString())).thenAnswer(invocation -> {
            // 创建一个真实的 Response 对象（不是 Mock）
            HttpResponse response = new HttpResponse();
            response.setStatusCode(200);
            response.setBody("response body");
            return response;
        });

        // 现在可以正常调用
        HttpResponse resp = httpClient.get("http://api.example.com");
        assertThat(resp.getStatusCode()).isEqualTo(200);
        assertThat(resp.getBody()).isEqualTo("response body");
    }
}
```

**更复杂的链式调用示例**：

```java
@Test
void testComplexChainWithAnswer() {
    // 如果需要 mock 链式调用的每一层
    when(httpClient.get(anyString())).thenAnswer(invocation -> {
        HttpResponse response = new HttpResponse();
        response.setStatusCode(200);
        // 嵌套对象也需要在 answer 中创建
        response.setHeaders(new HttpHeaders());
        response.getHeaders().setContentType("application/json");
        return response;
    });

    // 调用链：client.get(url).getHeaders().getContentType()
    String contentType = httpClient.get("http://api.example.com")
        .getHeaders()
        .getContentType();
    assertThat(contentType).isEqualTo("application/json");
}
```

**总结**：
- **简单 POJO 链式调用**：深度 Stub 通常可以工作
- **Final 类、第三方库对象**：使用 `thenAnswer()` 手动创建返回对象
- **HTTP 客户端响应**：几乎都需要用 `thenAnswer()` 因为响应对象是真实类

### 4.5 Answer 动态返回值

**Answer 接口** 允许我们根据调用的参数**动态计算返回值**，而不是固定值。这在以下场景特别有用：
- 根据输入参数动态生成返回对象
- 基于不同参数返回不同结果
- 模拟需要计算的方法

**与 `thenReturn` 的区别**：
- `thenReturn`：固定返回值
- `thenAnswer`：根据 invocation 上下文动态计算返回值

```java
@ExtendWith(MockitoExtension.class)
class AnswerTest {

    @Mock
    private ProductMapper productMapper;

    @Test
    void testAnswerWithCalculation() {
        // 根据传入的 ID 动态计算返回值
        when(productMapper.selectById(anyLong())).thenAnswer(invocation -> {
            Long id = invocation.getArgument(0);  // 获取传入参数
            Product product = new Product();
            product.setId(id);
            product.setPrice(BigDecimal.valueOf(id * 100));  // 动态计算价格
            product.setName("Product-" + id);  // 动态生成名称
            return product;
        });

        Product p1 = productMapper.selectById(1L);
        assertThat(p1.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(100));

        Product p5 = productMapper.selectById(5L);
        assertThat(p5.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(500));
    }

    @Test
    void testAnswerWithException() {
        // 根据参数动态决定是否抛出异常
        when(productMapper.selectById(-1L)).thenThrow(
            new IllegalArgumentException("ID cannot be negative")
        );

        assertThatThrownBy(() -> productMapper.selectById(-1L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("ID cannot be negative");
    }
}
```

### 4.6 验证模式详解

**Mock 验证** 是 Mockito 的核心功能之一，用于确认被测试代码是否按预期调用了依赖对象的方法。**验证应该在断言之后进行**，因为如果业务逻辑本身有问题，验证通过也没有意义。

**常用验证模式**：

| 验证方法 | 说明 | 使用场景 |
|----------|------|----------|
| `times(n)` | 验证调用恰好 n 次 | 精确控制调用次数 |
| `never()` | 验证从未调用 | 确认某方法未被调用 |
| `atLeastOnce()` | 至少调用一次 | 确保某方法被调用 |
| `atMost(n)` | 至多调用 n 次 | 控制调用上限 |
| `atLeast(n)` | 至少调用 n 次 | 确保调用次数下限 |
| `InOrder` | 按顺序验证 | 确保多个方法的调用顺序 |

```java
@ExtendWith(MockitoExtension.class)
class VerificationTest {

    @Mock
    private UserRepository userRepository;

    @Test
    void testVerificationModes() {
        User user = new User();
        userRepository.save(user);
        userRepository.save(user);
        userRepository.findById(1L);

        // 验证调用次数
        verify(userRepository, times(2)).save(user);
        verify(userRepository, never()).delete(any());

        // 验证至少/至多
        verify(userRepository, atLeastOnce()).save(user);  // 至少调用1次（实际调用2次）
        verify(userRepository, atMost(3)).save(user);  // 至多调用3次

        // 验证调用顺序
        InOrder inOrder = inOrder(userRepository);
        inOrder.verify(userRepository).save(user);  // 先调用 save
        inOrder.verify(userRepository).findById(1L);  // 后调用 findById

        // 验证没有其他交互
        verifyNoMoreInteractions(userRepository);
    }
}
```

### 4.6.1 参数捕获器 (ArgumentCaptor)

**ArgumentCaptor 用于捕获方法调用的参数值，以便进行更详细的断言**。与 `any()` 的模糊匹配不同，ArgumentCaptor 可以获取真实的参数对象并验证其属性。

**使用场景**：
- 验证传递给被测试方法的参数内容
- 参数对象属性较多，需要详细验证
- 需要在断言前对参数进行额外处理

```java
@ExtendWith(MockitoExtension.class)
class ArgumentCaptorTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void testArgumentCaptor() {
        // 创建Captor
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        User user = new User();
        user.setName("Alice");
        user.setEmail("alice@example.com");

        // 执行保存操作
        userService.saveUser(user);

        // 捕获 save 方法接收的参数
        verify(userRepository).save(userCaptor.capture());

        // 对捕获的参数进行详细断言
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getName()).isEqualTo("Alice");
        assertThat(savedUser.getEmail()).isEqualTo("alice@example.com");
        assertThat(savedUser.getCreatedAt()).isNotNull();
    }
}
```

**ArgumentCaptor vs ArgumentMatcher 对比**：

| 特性 | ArgumentCaptor | ArgumentMatcher |
|------|----------------|-----------------|
| 用途 | 捕获参数值进行验证 | 模糊匹配参数 |
| 灵活性 | 可对捕获值进行任意断言 | 只能判断是否匹配 |
| 适用场景 | 需要详细验证参数内容 | 只需判断参数是否符合条件 |
| 代码风格 | `verify().save(captor.capture())` | `verify().save(argThat(predicate))` |

```java
// ArgumentCaptor 适合详细验证
ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
verify(orderService).createOrder(orderCaptor.capture());
assertThat(orderCaptor.getValue().getTotalAmount()).isGreaterThan(BigDecimal.ZERO);

// ArgumentMatcher 适合简单条件
verify(orderService).createOrder(argThat(order -> order.getTotalAmount().compareTo(BigDecimal.ZERO) > 0));
```

### 4.6.2 验证超时 (verify with timeout)

**对于异步调用或并发场景，可以使用 `verify(..., timeout(n))` 来等待方法被调用**。这在测试消息队列、事件发布等异步场景时特别有用。

```java
@ExtendWith(MockitoExtension.class)
class TimeoutVerificationTest {

    @Mock
    private MessagePublisher messagePublisher;

    @InjectMocks
    private OrderService orderService;

    @Test
    void testAsyncMessagePublishing() {
        // 启动异步消息发送（假设在另一个线程）
        orderService.processOrderAsync(createTestOrder());

        // 等待最多 2 秒，每 100ms 检查一次
        // 如果在 2 秒内调用成功，测试通过
        // 如果 2 秒后仍未调用，测试失败
        verify(messagePublisher, timeout(2000).atLeastOnce())
            .publish(any(OrderEvent.class));
    }

    @Test
    void testTimeoutFailure() {
        // 注意：如果方法从未被调用，timeout 验证会失败（不是无限等待）
        verify(messagePublisher, timeout(1000).times(0))
            .publish(any());  // 如果有调用，测试失败
    }
}
```

**注意**：`timeout()` 验证仍然是同步的，它会在后台线程中等待指定时间，而不是真的开一个长时间运行的测试。

### 4.7 静态方法 Mock (Mockito 3.4+)

**静态方法的 Mock** 是 Mockito 3.4+ 引入的功能，使用 `MockedStatic` 来模拟静态方法和枚举。**使用静态方法 Mock 需要谨慎**，因为它可能影响代码的可测试性设计。

**警告**：静态方法通常是工具类方法或工具类，大量使用静态方法会降低代码的可测试性和可维护性。**优先考虑依赖注入或重构成实例方法**。

```java
class StaticMethodTest {

    @Test
    void testStaticMethodMock() {
        // 静态方法 Mock 必须放在 try-with-resources 中
        try (MockedStatic<UUID> mockedStatic = Mockito.mockStatic(UUID.class)) {
            // 配置静态方法的返回值
            mockedStatic.when(UUID::randomUUID)
                .thenReturn(new UUID(1L, 2L));

            // 调用静态方法
            String uuid = UUID.randomUUID().toString();
            assertThat(uuid).isEqualTo("00000001-00000000-00000000-00000002");
        }  // 退出 try 块后，Mock 自动失效
    }
}
```

**静态方法 Mock 如同 @Spy 一样默认执行真实方法**：

如果您希望静态方法默认执行真实实现，只在明确 stub 时才覆盖，可以使用 `lenient()` 模式：

```java
class StaticMethodSpyTest {

    @Test
    void testStaticMethodAsSpy() {
        // 使用 lenient() 让静态方法类似 @Spy 行为
        try (MockedStatic<UUID> mockedStatic = Mockito.mockStatic(UUID.class, Mockito.Answers.CALLS_REAL_METHODS)) {
            // 或使用 lenient() 方法
            // mockedStatic.lenient();  // 启用宽松模式

            // 默认调用真实方法
            String uuid1 = UUID.randomUUID().toString();
            assertThat(uuid1).isNotNull();  // 调用了真实方法

            // 只对特定方法进行 stub
            mockedStatic.when(() -> UUID.fromString("00000001-00000000-00000000-00000002"))
                .thenReturn(new UUID(1L, 2L));

            // 从现在起，这个特定调用返回 stub 值
            // 其他调用仍然执行真实方法
        }
    }
}
```

**核心区别**：
| 模式 | 行为 |
|------|------|
| 默认 `mockStatic()` | 所有方法返回默认值（null） |
| `CALLS_REAL_METHODS` | 默认调用真实方法，只在 stub 时覆盖 |
| `lenient()` | 宽松模式，未 stub 的调用执行真实方法 |

### 4.8 构造函数 Mock

**构造函数的 Mock** 是 Mockito 3.4+ 的另一个功能，使用 `MockedConstruction` 来模拟 `new` 操作符创建的对象。**这在测试需要复杂构造函数的对象时非常有用**。

**使用场景**：
- 模拟需要复杂初始化的依赖对象
- 测试使用工厂模式创建的对象
- 避免测试受外部对象创建的影响

```java
class ConstructorTest {

    @Test
    void testConstructorMock() {
        // Mock 构造函数创建的对象
        try (MockedConstruction<Date> mocked = Mockito.mockConstruction(Date.class)) {
            // 创建的 Date 对象是 Mock 对象
            Date date = new Date();
            when(date.getTime()).thenReturn(1234567890L);

            assertThat(date.getTime()).isEqualTo(1234567890L);

            // 可以在 Mock 作用域内创建多个对象
            Date date2 = new Date();
            assertThat(date2).isNotNull();
        }  // 退出后，构造函数 Mock 失效
    }
}
```

---

## 五、参数化测试

**参数化测试允许我们使用不同的参数多次执行同一个测试方法**，避免了为每个测试场景编写重复的测试方法。这对于边界测试、多种输入验证等场景非常有用。

**核心注解**：
- `@ParameterizedTest`：标记参数化测试方法
- `@ValueSource`：提供简单的值数组
- `@CsvSource`：提供 CSV 格式的多参数
- `@MethodSource`：提供复杂参数（从方法返回）
- `@EnumSource`：提供枚举值

**使用建议**：
- 参数化测试可以**大大减少重复代码**
- 对于复杂的参数组合，优先使用 `@MethodSource`
- 注意参数数量和类型必须与方法签名匹配

### 5.1 @ValueSource 多种数据类型

`@ValueSource` 是最简单参数来源，适用于**单参数测试场景**。它支持多种数据类型：int、long、double、String、Class 等。

```java
@ParameterizedTest
@ValueSource(ints = {1, 2, 3, 4, 5})
void testIntValues(int number) {
    assertThat(number).isPositive();
}

@ParameterizedTest
@ValueSource(longs = {100L, 200L, 300L})
void testLongValues(long value) {
    assertThat(value).isGreaterThan(50L);
}

@ParameterizedTest
@ValueSource(doubles = {1.1, 2.2, 3.3})
void testDoubleValues(double value) {
    assertThat(value).isGreaterThan(1.0);
}

@ParameterizedTest
@ValueSource(strings = {"apple", "banana", "cherry"})
void testStringValues(String fruit) {
    assertThat(fruit).isNotEmpty();
}

@ParameterizedTest
@ValueSource(classes = {String.class, Integer.class, LocalDate.class})
void testClassValues(Class<?> clazz) {
    assertThat(clazz).isNotNull();
}
```

### 5.2 @CsvSource 逗号分隔值

`@CsvSource` 适用于**多参数测试场景**，每个 CSV 行对应一次测试执行，逗号分隔的每个值对应一个方法参数。

**特点**：
- 支持自定义分隔符（`delimiter`）
- 支持空值处理（`nulls`）
- 支持单引号包裹含空格的字符串

```java
@ParameterizedTest
@CsvSource({
    "Alice, 25, true",    // 第一次执行：name=Alice, age=25, active=true
    "Bob, 30, false",    // 第二次执行：name=Bob, age=30, active=false
    "Charlie, 35, true"  // 第三次执行：name=Charlie, age=35, active=true
})
void testWithCsvSource(String name, int age, boolean active) {
    assertThat(name).isNotEmpty();
    assertThat(age).isGreaterThan(0);
    assertThat(active).isNotNull();
}

// 自定义分隔符
@ParameterizedTest
@CsvSource(delimiter = '|', value = {
    "Alice | 25 | true",
    "Bob | 30 | false"
})
void testWithCustomDelimiter(String name, int age, boolean active) {
    assertThat(name).isNotEmpty();
}

// 处理空值
@ParameterizedTest
@CsvSource(nulls = "SKIP", value = {
    "'Alice', 25",      // 跳过 null 值
    "'', 30",           // 空字符串
    "'Charlie', 35"
})
void testWithNulls(String name, int age) {
    if (name != null && !name.isEmpty()) {
        assertThat(name).isNotEmpty();
    }
}
```

### 5.3 @CsvFileSource 外部 CSV 文件

`@CsvFileSource` 适用于**大量测试数据或测试数据需要与代码分离**的场景。CSV 文件通常放在 `src/test/resources` 目录下。

**使用场景**：
- 测试数据量大，不适合放在代码中
- 测试数据需要非开发人员维护（如产品经理提供）
- 测试数据需要在多个测试类间共享

```java
@ParameterizedTest
@CsvFileSource(resources = "/test-data/users.csv", numLinesToSkip = 1)
void testWithCsvFile(String name, int age, String email) {
    assertThat(name).isNotEmpty();
    assertThat(age).isGreaterThan(0);
    assertThat(email).contains("@");
}
```

CSV 文件内容（`src/test/resources/test-data/users.csv`）：
```csv
name,age,email
Alice,25,alice@example.com
Bob,30,bob@example.com
Charlie,35,charlie@example.com
```

### 5.4 @MethodSource 复杂参数

`@MethodSource` 是**最灵活的参数来源**，适用于：
- 复杂对象作为参数
- 需要编程计算生成参数
- 参数来自数据库或文件

**特点**：
- 方法名必须与测试方法名对应（或通过参数指定）
- 返回类型必须是 `Stream<Arguments>` 或单值的 Stream
- 支持静态方法引用（无需实例化测试类）

```java
@ParameterizedTest
@MethodSource("provideUserArguments")
void testWithMethodSource(String name, int age, boolean isAdult) {
    assertThat(name).isNotEmpty();
    assertThat(age).isGreaterThan(0);
    if (isAdult) {
        assertThat(age).isGreaterThanOrEqualTo(18);
    }
}

// 方法名与测试方法名相同
static Stream<Arguments> provideUserArguments() {
    return Stream.of(
        Arguments.of("Alice", 25, true),
        Arguments.of("Bob", 30, true),
        Arguments.of("Charlie", 15, false)
    );
}

// 更简洁的写法 - 返回单个参数（自动包装为 Arguments）
@ParameterizedTest
@MethodSource("provideNumbers")
void testSingleArgument(int number) {
    assertThat(number).isPositive();
}

static IntStream provideNumbers() {
    return IntStream.range(1, 10);
}
```

### 5.5 组合参数化测试

`@ArgumentsSource` 提供了**完全自定义的参数提供者**，通过实现 `ArgumentsProvider` 接口来生成参数。这在以下场景特别有用：
- 参数来自外部系统或配置文件
- 需要根据测试上下文动态生成参数
- 实现自定义的参数转换逻辑

**实现步骤**：
1. 创建实现 `ArgumentsProvider` 接口的类
2. 实现 `provideArguments` 方法，返回 `Stream<Arguments>`
3. 使用 `@ArgumentsSource(CustomProvider.class)` 注解

```java
@ParameterizedTest
@ArgumentsSource(CustomArgumentsProvider.class)
void testWithCustomArguments(String name, int age, String email) {
    assertThat(name).isNotEmpty();
    assertThat(age).isGreaterThan(0);
    assertThat(email).contains("@");
}

// 自定义参数提供者
static class CustomArgumentsProvider implements ArgumentsProvider {
    @Override
    public Stream<? extends Arguments> provideArguments(ExtensionContext context) {
        // 可以访问测试上下文信息
        String testClass = context.getRequiredTestClass().getSimpleName();

        return Stream.of(
            Arguments.of("Alice", 25, "alice@example.com"),
            Arguments.of("Bob", 30, "bob@example.com")
        );
    }
}
```

### 5.6 @EnumSource 枚举参数

`@EnumSource` 是专门为**枚举类型参数**设计的，提供便捷的枚举值迭代方式。

**模式选项**：
- `EnumSource.Mode.ALL`：所有枚举值（默认）
- `EnumSource.Mode.INCLUDE`：只包含指定的值
- `EnumSource.Mode.EXCLUDE`：排除指定的值

```java
enum OrderStatus {
    PENDING, PAID, SHIPPED, DELIVERED, CANCELLED
}

// 测试所有枚举值
@ParameterizedTest
@EnumSource(OrderStatus.class)
void testAllOrderStatuses(OrderStatus status) {
    assertThat(status).isNotNull();
}

// 只测试部分枚举值
@ParameterizedTest
@EnumSource(value = OrderStatus.class, names = {"PENDING", "PAID"})
void testSpecificStatuses(OrderStatus status) {
    assertThat(status).isIn(OrderStatus.PENDING, OrderStatus.PAID);
}

// 排除某些枚举值
@ParameterizedTest
@EnumSource(value = OrderStatus.class, mode = EXCLUDE, names = {"CANCELLED"})
void testExcludeStatus(OrderStatus status) {
    assertThat(status).isNotEqualTo(OrderStatus.CANCELLED);
}
```

---

## 六、嵌套测试

**嵌套测试允许在测试类内部定义内部类，形成测试的层次结构**。这对于**将相关测试分组**非常有帮助，使测试代码更清晰、更易读。

**使用场景**：
- 将同一功能的不同测试场景分组（如成功场景、失败场景、边界场景）
- 共享测试数据的 setup/teardown
- 创建清晰的测试层次结构

**特点**：
- 嵌套类同样支持完整的 JUnit 5 生命周期注解
- 嵌套类可以访问外层类的成员（但要注意测试隔离）
- 嵌套层次不要太深，通常 1-2 层即可

### 6.1 嵌套测试结构

嵌套测试通过 `@Nested` 注解实现，可以将相关测试方法组织在一起。

```java
@DisplayName("用户管理测试")
class UserManagementTest {

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService();
    }

    @Nested
    @DisplayName("用户创建测试")  // 内部类也有 DisplayName
    class CreateUserTests {

        @Test
        @DisplayName("创建成功")
        void testCreateSuccess() {
            User user = userService.createUser("Alice", "alice@example.com");
            assertThat(user.getName()).isEqualTo("Alice");
        }

        @Test
        @DisplayName("创建失败 - 邮箱格式错误")
        void testCreateFailInvalidEmail() {
            assertThatThrownBy(() -> userService.createUser("Bob", "invalid"))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("用户查询测试")
    class QueryUserTests {

        @Test
        @DisplayName("按ID查询")
        void testFindById() {
            User created = userService.createUser("Charlie", "charlie@example.com");
            User found = userService.findById(created.getId());
            assertThat(found).isNotNull();
        }

        @Test
        @DisplayName("按邮箱查询")
        void testFindByEmail() {
            userService.createUser("Dave", "dave@example.com");
            User found = userService.findByEmail("dave@example.com");
            assertThat(found.getName()).isEqualTo("Dave");
        }
    }
}
```

### 6.2 嵌套测试的继承

```java
class BaseTest {
    @Mock
    protected UserRepository userRepository;

    protected UserService userService;

    @BeforeEach
    void initService() {
        userService = new UserService(userRepository);
    }
}

@ExtendWith(MockitoExtension.class)
class DerivedTest extends BaseTest {

    @Test
    void testFromBase() {
        when(userRepository.findById(1L)).thenReturn(new User());
        User user = userService.findById(1L);
        assertThat(user).isNotNull();
    }
}
```

---

## 七、重复测试

**重复测试允许我们指定某个测试方法执行多次**，这对于以下场景特别有用：
- 验证多次执行是否产生一致的结果（稳定性测试）
- 增加对偶发 bug 的发现概率
- 模拟压力测试的小规模版本

**注意**：`@RepeatedTest` 不同于 `@ParameterizedTest`，重复测试使用**相同的参数**，而参数化测试使用**不同的参数**。

### 7.1 基本重复测试

`@RepeatedTest` 注解需要指定执行次数，并通过 `RepetitionInfo` 获取当前重复次数信息。

```java
// 重复执行5次，使用自定义显示名称
@RepeatedTest(value = 5, name = "重复 {currentRepetition}/{totalRepetitions}")
void testRepeated(RepetitionInfo info) {
    assertThat(info.getCurrentRepetition()).isBetween(1, 5);
    assertThat(info.getTotalRepetitions()).isEqualTo(5);
}

// 使用预定义显示名称格式
@RepeatedTest(value = 3, name = RepeatedTest.CURRENT_CLASS)
void testWithClassName(RepetitionInfo info) {
    // 显示: DerivedTest :: testWithClassName :: repetition 1 of 3
}

@RepeatedTest(value = 3, name = RepeatedTest.CURRENT_METHOD)
void testWithMethodName(RepetitionInfo info) {
    // 显示: repetition 1 of 3 :: testWithMethodName
}
```

---

## 八、动态测试

**动态测试是在运行时通过代码生成的测试**，与静态定义的测试方法不同，`@TestFactory` 返回的 `DynamicTest` 是在测试执行时动态创建的。

**使用场景**：
- 根据输入数据动态生成测试用例
- 测试场景需要在运行时确定
- 避免编写大量重复的测试方法

**注意**：`@TestFactory` 方法**不是测试方法**，而是**测试工厂**，它返回的才是测试用例。

### 8.1 DynamicTest 工厂方法

```java
class DynamicTestsDemo {

    @TestFactory
    Collection<DynamicTest> dynamicTests() {
        List<String> inputs = List.of("apple", "banana", "cherry");
        List<String> outputs = List.of("APPLE", "BANANA", "CHERRY");

        Collection<DynamicTest> tests = new ArrayList<>();

        for (int i = 0; i < inputs.size(); i++) {
            int index = i;
            tests.add(DynamicTest.dynamicTest(
                "Transform test: " + inputs.get(i),
                () -> {
                    String result = transform(inputs.get(index));
                    assertThat(result).isEqualTo(outputs.get(index));
                }
            ));
        }

        return tests;
    }

    private String transform(String input) {
        return input.toUpperCase();
    }
}
```

---

## 九、AssertJ 高级断言

**AssertJ 是 Java 流行的流式断言库**，相比 JUnit 的原生断言，它提供了更流畅、更易读的断言语法。

**AssertJ 的优势**：
1. **链式调用**：支持无限链式调用，代码更流畅
2. **丰富的断言**：对 String、Collection、Map、File 等类型提供了大量专用断言
3. **友好的错误信息**：断言失败时提供详细的期望值和实际值对比
4. **类型安全**：编译时检查，减少运行时错误

**核心语法**：`assertThat(actual).is...()` 或 `assertThat(actual).has...()`

### 9.1 字符串深度断言

AssertJ 对 String 提供了丰富的断言方法，可以链式验证多个条件。

```java
@Test
void testStringAssertions() {
    String text = "Hello World";

    assertThat(text)
        .isNotBlank()                      // 不为空或空白
        .hasSize(11)                       // 长度为11
        .contains("World")                 // 包含 "World"
        .contains("Hello")                 // 包含 "Hello"
        .doesNotContain("Java")            // 不包含 "Java"
        .startsWith("Hello")               // 以 "Hello" 开头
        .endsWith("World")                 // 以 "World" 结尾
        .isEqualToIgnoringCase("hello world")  // 忽略大小写相等
        .matches("\\w+\\s\\w+");           // 正则匹配
}
```

### 9.2 集合深度断言

```java
@Test
void testCollectionAssertions() {
    List<String> names = List.of("Alice", "Bob", "Charlie", "David");

    assertThat(names)
        .hasSize(4)
        .contains("Alice")
        .containsExactlyInAnyOrder("Bob", "Alice", "Charlie", "David")
        .doesNotContain("Eve")
        .startsWith("Alice")
        .endsWith("David")
        .allMatch(name -> name.length() >= 3)
        .anyMatch(name -> name.startsWith("A"))
        .noneMatch(name -> name.isEmpty());

    // 提取
    assertThat(names)
        .extracting(String::toUpperCase)
        .containsExactly("ALICE", "BOB", "CHARLIE", "DAVID");

    // 二元运算
    assertThat(names)
        .filteredOn(name -> name.length() > 4)
        .hasSize(2)
        .contains("Charlie", "David");
}
```

### 9.3 Map 断言

```java
@Test
void testMapAssertions() {
    Map<String, Integer> ages = Map.of(
        "Alice", 25,
        "Bob", 30,
        "Charlie", 35
    );

    assertThat(ages)
        .hasSize(3)
        .containsKey("Alice")
        .containsValue(30)
        .containsEntry("Bob", 30)
        .doesNotContainKey("Eve")
        .allSatisfy((name, age) -> {
            assertThat(age).isGreaterThan(20);
        })
        .anyMatch((name, age) -> age > 30);
}
```

### 9.4 泛型类型断言

```java
@Test
void testGenericType() {
    List<Number> numbers = List.of(1, 2.0, 3L);

    assertThat(numbers)
        .hasSize(3)
        .areAtLeast(2, ConditionHelper.condition(n -> n.intValue() > 0))
        .haveAtLeastOne(new TypeSafeCondition<Number>() {
            @Override
            protected boolean matches(Number value) {
                return value instanceof Long;
            }
        });
}
```

### 9.5 异常断言

```java
@Test
void testExceptionAssertions() {
    // 方式1: assertThatThrownBy
    assertThatThrownBy(() -> {
        throw new IllegalArgumentException("Invalid argument: null");
    })
    .isInstanceOf(IllegalArgumentException.class)
    .hasMessage("Invalid argument: null")
    .hasMessageContaining("null")
    .hasMessageStartingWith("Invalid")
    .hasMessageEndingWith("null")
    .hasRootCauseInstanceOf(RuntimeException.class);

    // 方式2: assertThatExceptionOfType
    assertThatExceptionOfType(IllegalArgumentException.class)
        .isThrownBy(() -> {
            throw new IllegalArgumentException("Invalid");
        })
        .withMessage("Invalid");

    // 方式3: assertDoesNotThrow
    assertThatCode(() -> {
        // 不抛异常的代码
    }).doesNotThrowAnyException();

    // 方式4: 捕获异常后断言
    Throwable exception = catchThrowable(() -> {
        throw new RuntimeException("Test");
    });
    assertThat(exception)
        .isInstanceOf(RuntimeException.class)
        .hasMessage("Test");
}
```

### 9.6 软断言 (Soft Assertions)

```java
@Test
void testSoftAssertions() {
    User user = new User();
    user.setId(1L);
    user.setName("Alice");
    user.setEmail("alice@example.com");
    user.setAge(25);

    // 普通断言: 遇到第一个失败就停止
    // 软断言: 收集所有失败，最后统一报告
    assertSoftly(soft -> {
        soft.assertThat(user.getId()).isEqualTo(1L);
        soft.assertThat(user.getName()).isEqualTo("Alice");
        soft.assertThat(user.getEmail()).contains("@");
        soft.assertThat(user.getAge()).isGreaterThan(18);
    });
}
```

### 9.7 所有断言类型一览

```java
// 基础
assertThat(actual).isEqualTo(expected);
assertThat(actual).isNotEqualTo(expected);
assertThat(actual).isNull();
assertThat(actual).isNotNull();
assertThat(actual).isSameAs(expected);
assertThat(actual).isIn(expected1, expected2);

// 布尔
assertThat(bool).isTrue();
assertThat(bool).isFalse();

// 数字
assertThat(num).isEqualByComparingTo(other);
assertThat(num).isGreaterThan(other);
assertThat(num).isLessThan(other);
assertThat(num).isBetween(min, max);

// 字符串
assertThat(str).contains(substr);
assertThat(str).startsWith(prefix);
assertThat(str).endsWith(suffix);
assertThat(str).matches(regex);

// 日期/时间
assertThat(date).isBefore(other);
assertThat(date).isAfter(other);
assertThat(date).isBetween(start, end);

// 集合
assertThat(list).hasSize(size);
assertThat(list).contains(element);
assertThat(list).containsExactly(elements);

// 文件/路径
assertThat(path).exists();
assertThat(path).isFile();
assertThat(path).isDirectory();
```

---

## 十、Spring Boot Test 切片测试

**切片测试是 Spring Boot Test 提供的核心功能**，它允许我们只加载应用上下文的一部分进行测试，大大提高了测试启动速度和专注性。

**为什么需要切片测试？**
- 完整应用上下文启动可能需要 30+ 秒
- 切片测试通常只需要 1-3 秒
- 切片测试更专注于特定层次，减少干扰

**选择切片的依据**：
- 测试 Controller → `@WebMvcTest`
- 测试 JPA Repository → `@DataJpaTest`
- 测试完整业务流程 → `@SpringBootTest`

### 10.1 切片测试对比

Spring Boot 提供了多种切片测试注解，每个只加载特定层次的组件。

| 注解 | 加载内容 | 使用场景 |
|------|----------|----------|
| `@SpringBootTest` | 完整应用上下文 | 集成测试、端到端测试 |
| `@WebMvcTest` | 仅 Web 层（Controller、Filter、Interceptor） | Controller 测试 |
| `@WebFluxTest` | 仅 WebFlux 层 | 响应式 Controller 测试 |
| `@DataJpaTest` | 仅 JPA 配置 + 内存数据库 | JPA Repository 测试 |
| `@DataMongoTest` | 仅 MongoDB 配置 | MongoDB Repository 测试 |
| `@DataRedisTest` | 仅 Redis 配置 | Redis 测试 |
| `@JdbcTest` | 简化 JDBC 配置（无 JPA） | JDBC 测试 |
| `@JsonTest` | 仅 JSON 序列化配置 | JSON 序列化/反序列化测试 |
| `@RestClientTest` | REST 客户端相关配置 | REST 客户端测试 |

### 10.2 @WebMvcTest 详解

`@WebMvcTest` 是专门为 **Controller 测试** 设计的切片测试。它只加载 Web 层组件，不加载 Service、Repository 等其他层次的 Bean。

**自动配置内容**：
- `@Controller`、`@ControllerAdvice`
- `Jackson` JSON 序列化/反序列化
- `MockMvc` Bean

**需要手动 Mock 的内容**：
- `@Service` 注解的 Service 类
- `@Repository` 注解的 Repository 类
- 其他非 Web 层组件

```java
@WebMvcTest(controllers = UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean          // 需要 @MockBean 替换 Spring 容器中的 Bean
    private UserService userService;

    @MockBean
    private ValidationService validationService;

    @Test
    void testGetUser() throws Exception {
        User user = new User(1L, "Alice", "alice@example.com");
        when(userService.findById(1L)).thenReturn(user);

        mockMvc.perform(get("/api/users/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.name").value("Alice"))
            .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void testCreateUser() throws Exception {
        when(userService.createUser(any(UserRequest.class))).thenReturn(1L);

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Bob\",\"email\":\"bob@example.com\"}"))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(cookie().exists("session_id"));
    }

    @Test
    void testValidationError() throws Exception {
        when(validationService.validate(any())).thenReturn(
            List.of(new ValidationError("name", "Name is required"))
        );

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"invalid\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("name"));
    }
}
```

### 10.2.1 @WebMvcTest 不适用的场景（重要）

**`@WebMvcTest` 并非适用于所有项目**。以下场景可能导致 `@WebMvcTest` 无法正常工作：

**1. 使用动态数据源（如 dynamic-datasource）**

当项目使用 `dynamic-datasource-spring-boot-starter` 等动态数据源时，`@WebMvcTest` 只加载 Web 层，但动态数据源的自动配置可能仍然触发，导致启动失败。

```java
// 问题：@WebMvcTest 加载时，动态数据源配置仍然生效
@WebMvcTest(OrderController.class)
class OrderControllerWebMvcTest {
    // 启动失败：找不到数据源配置
}
```

**解决方案**：使用纯 Mockito + `@InjectMocks` 方式测试 Controller

```java
@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private OrderService orderService;  // 纯 Mockito Mock

    @InjectMocks
    private OrderController orderController;  // 自动注入 Mock

    @Test
    void testGetOrder() {
        // 直接调用 Controller 方法，不经过 Spring MVC
        when(orderService.getOrderById(1L)).thenReturn(testOrder);

        ResponseEntity<OrderDTO> response = orderController.getOrder(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getOrderNo()).isEqualTo("ORD123456");
    }
}
```

**2. 使用 Nacos 等配置中心**

当项目依赖 Nacos 配置中心时，`@WebMvcTest` 可能无法正确禁用 Nacos，导致启动时尝试连接 Nacos 服务器。

**解决方案**：在测试配置中显式禁用

```yaml
# application-test.yml
spring:
  cloud:
    nacos:
      config:
        enabled: false
      discovery:
        enabled: false
```

**3. 复杂的自动配置依赖**

某些项目的自动配置之间存在复杂依赖，`@WebMvcTest` 的切片可能无法完全隔离这些依赖。

**@WebMvcTest vs 纯 Mockito 测试对比**：

| 方式 | 优点 | 缺点 | 适用场景 |
|------|------|------|----------|
| `@WebMvcTest` | 测试完整的 HTTP 请求流程、验证参数校验、JSON 序列化 | 需要正确配置 Spring 上下文 | 简单 Spring Boot 项目 |
| 纯 Mockito | 无需启动 Spring、测试速度快、不受自动配置影响 | 不测试 HTTP 层、不验证 JSON 序列化 | 复杂配置项目、快速单元测试 |

**最佳实践**：
- **简单项目**：优先使用 `@WebMvcTest`，测试完整的 Web 层行为
- **复杂配置项目**：使用纯 Mockito 测试 Controller 业务逻辑，配合集成测试验证 HTTP 层
- **混合策略**：核心 Controller 用 `@WebMvcTest`，其他 Controller 用纯 Mockito

### 10.2.2 Controller 层集成测试

当 `@WebMvcTest` 不适用时，可以使用 `@SpringBootTest` + `MockMvc` 进行集成测试。这种方式会加载完整的应用上下文，但仍然使用 MockMvc 模拟 HTTP 请求。

**适用场景**：
- 项目使用动态数据源、Nacos 等复杂配置
- 需要测试完整的请求流程（包括 Filter、Interceptor）
- 需要验证真实的 Service 层行为

**示例：使用 @SpringBootTest 进行 Controller 集成测试**

```java
@SpringBootTest
@AutoConfigureMockMvc  // 自动配置 MockMvc
@ActiveProfiles("test")  // 使用测试配置
@Transactional          // 测试结束后自动回滚
class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;  // 自动注入 MockMvc

    @Autowired
    private OrderService orderService;  // 注入真实的 Service

    @MockBean
    private ExternalApiService externalApiService;  // Mock 外部依赖

    @Test
    void testCreateOrder() throws Exception {
        // Mock 外部 API 调用
        when(externalApiService.validateProduct(1L)).thenReturn(true);

        // 发送真实的 HTTP 请求（经过完整的 Spring MVC 流程）
        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":1001,\"items\":[{\"productId\":1,\"quantity\":2}]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.orderNo").isNotEmpty())
            .andExpect(jsonPath("$.totalAmount").isNumber());

        // 验证数据库中的数据（真实 Service 执行）
        List<OrderDTO> orders = orderService.listOrdersByUserId(1001L);
        assertThat(orders).hasSize(1);
    }

    @Test
    void testGetOrder() throws Exception {
        // 先创建一条测试数据
        OrderDTO order = orderService.createOrder(createTestOrderRequest());

        // 通过 HTTP 请求查询
        mockMvc.perform(get("/api/orders/{id}", order.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(order.getId()))
            .andExpect(jsonPath("$.orderNo").value(order.getOrderNo()));
    }

    @Test
    void testGetOrderNotFound() throws Exception {
        mockMvc.perform(get("/api/orders/{id}", 99999L))
            .andExpect(status().isNotFound());
    }

    @Test
    void testListOrdersByUserId() throws Exception {
        // 创建多条测试数据
        orderService.createOrder(createTestOrderRequest());
        orderService.createOrder(createTestOrderRequest());

        mockMvc.perform(get("/api/orders/user/{userId}", 1001L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(2));
    }
}
```

**@SpringBootTest vs @WebMvcTest 对比**：

| 特性 | @WebMvcTest | @SpringBootTest + MockMvc |
|------|-------------|---------------------------|
| 加载内容 | 仅 Web 层 | 完整应用上下文 |
| 启动速度 | 快（1-3秒） | 较慢（10-30秒） |
| Service 层 | 需要 Mock | 使用真实 Bean |
| 数据库操作 | 不涉及 | 可真实执行（配合 @Transactional 回滚） |
| 适用场景 | Web 层单元测试 | 集成测试、端到端测试 |

**注意事项**：
1. **必须配合 `@Transactional`**：避免测试数据污染数据库
2. **使用 `@ActiveProfiles("test")`**：确保使用测试配置（如 H2 数据库）
3. **Mock 外部依赖**：如第三方 API、消息队列等，使用 `@MockBean`
4. **测试数据隔离**：每个测试方法应该独立，不依赖其他测试的数据

**@MockBean vs @Mock 的关键区别**：

在集成测试中使用 `@MockBean` 而非 `@Mock` 是因为它们的作用范围不同：

| 特性 | @Mock | @MockBean |
|------|-------|-----------|
| 来源 | Mockito | Spring Boot Test |
| 创建方式 | 纯 Mockito 对象 | 注册到 Spring 容器 |
| 依赖注入 | 需要 `@InjectMocks` 手动注入 | Spring 自动注入到所有依赖它的 Bean |
| 适用场景 | 纯单元测试（无 Spring） | Spring 集成测试 |
| 生命周期 | 测试类级别 | Spring 容器级别 |

**为什么集成测试必须用 @MockBean？**

```java
@SpringBootTest
class OrderControllerIntegrationTest {

    // ❌ 错误：使用 @Mock
    @Mock
    private ExternalApiService externalApiService;
    
    // 问题：OrderService 中注入的 ExternalApiService 是真实的 Bean，
    // 而这里的 @Mock 对象没有注册到 Spring 容器，
    // 所以 OrderService 调用的是真实 ExternalApiService，而非 Mock 对象！

    // ✅ 正确：使用 @MockBean
    @MockBean
    private ExternalApiService externalApiService;
    
    // 正确：@MockBean 会替换 Spring 容器中的 ExternalApiService Bean，
    // OrderService 中注入的就是这个 Mock 对象，调用会被拦截。
}
```

**总结**：
- **纯单元测试**（`@ExtendWith(MockitoExtension.class)`）：使用 `@Mock` + `@InjectMocks`
- **Spring 集成测试**（`@SpringBootTest`、`@WebMvcTest`）：使用 `@MockBean`，Spring 自动替换容器中的 Bean

**@MockBean 的行为特点（重要）**

当 `@MockBean` 创建 Mock 对象时，**它是一个纯 Mockito Mock，不执行任何真实方法**。即使该 Bean 有依赖的其他服务，这些依赖也不会被调用。

```java
@Service
public class ExternalApiService {
    
    @Autowired
    private HttpClient httpClient;  // 依赖 HttpClient
    
    @Autowired
    private CacheService cacheService;  // 依赖缓存服务
    
    public String callExternalApi(String url) {
        // 先查缓存
        String cached = cacheService.get(url);
        if (cached != null) return cached;
        
        // 调用 HTTP 客户端
        return httpClient.get(url);
    }
}

@SpringBootTest
class OrderControllerIntegrationTest {

    @MockBean
    private ExternalApiService externalApiService;
    
    // 问题：externalApiService 是纯 Mock 对象
    // 当调用 externalApiService.callExternalApi() 时：
    // - 不会执行真实方法
    // - cacheService 和 httpClient 都不会被调用
    // - 直接返回默认值（null）
    
    @Test
    void testOrder() {
        // 必须手动 stub，否则返回 null
        when(externalApiService.callExternalApi(anyString()))
            .thenReturn("mocked_response");
    }
}
```

**如果需要部分真实行为，使用 @SpyBean**：

```java
@SpringBootTest
class OrderControllerIntegrationTest {

    @SpyBean  // 使用 @SpyBean 而非 @MockBean
    private ExternalApiService externalApiService;
    
    // @SpyBean 创建的是 Spy 对象：
    // - 默认调用真实方法
    // - cacheService 和 httpClient 是真实的 Bean，会被调用
    // - 只在明确 stub 时才覆盖行为
    
    @Test
    void testOrder() {
        // 默认调用真实方法（会调用 httpClient）
        String result = externalApiService.callExternalApi("http://api.example.com");
        
        // 只覆盖特定方法
        doReturn("cached_value").when(externalApiService).callExternalApi("cached_url");
    }
}
```

**@MockBean vs @SpyBean 对比**：

| 特性 | @MockBean | @SpyBean |
|------|-----------|----------|
| 方法行为 | 返回默认值（null、空集合） | 调用真实方法 |
| 依赖调用 | 不调用依赖的真实服务 | 调用依赖的真实服务 |
| 适用场景 | 完全隔离外部依赖 | 部分真实行为 + 部分覆盖 |
| Stub 方式 | `when().thenReturn()` | `doReturn().when()`（推荐） |

**选择建议**：
- **完全隔离**：使用 `@MockBean`，不执行任何真实逻辑
- **部分真实**：使用 `@SpyBean`，保留真实行为，只覆盖特定方法
- **外部依赖**：如第三方 API、消息队列，建议 `@MockBean` 避免真实调用
- **内部服务**：如缓存、数据库，可考虑 `@SpyBean` 测试真实交互

### 10.3 @DataJpaTest 详解

```java
@DataJpaTest
@EntityScan(basePackages = "com.example.entity")
@EnableJpaAuditing
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void testSave() {
        User user = new User();
        user.setName("Alice");
        user.setEmail("alice@example.com");

        entityManager.persist(user);
        entityManager.flush();

        assertThat(userRepository.findByName("Alice"))
            .isPresent()
            .hasValueSatisfying(u -> assertThat(u.getEmail()).isEqualTo("alice@example.com"));
    }

    @Test
    void testDerivedQuery() {
        User user1 = new User("Bob", "bob@example.com");
        User user2 = new User("Charlie", "charlie@example.com");
        entityManager.persistAndFlush(user1);
        entityManager.persistAndFlush(user2);

        List<User> found = userRepository.findByEmailContaining("example");
        assertThat(found).hasSize(2);
    }

    @Test
    @Rollback(false) // 不回滚，查看实际数据
    void testWithNoRollback() {
        User user = new User("Dave", "dave@example.com");
        userRepository.save(user);
    }
}
```

### 10.4 @JsonTest 详解

```java
@JsonTest
class UserJsonTest {

    @Autowired
    private JacksonTester<User> json;

    @Test
    void testSerialize() throws IOException {
        User user = new User(1L, "Alice", "alice@example.com");

        JsonContent<User> result = json.write(user);

        assertThat(result).hasJsonPathStringValue("$.name");
        assertThat(result).hasJsonPathNumberValue("$.id");
        assertThat(result).extractingJsonPathStringValue("$.name").isEqualTo("Alice");
    }

    @Test
    void testDeserialize() throws IOException {
        String content = "{\"id\":1,\"name\":\"Bob\",\"email\":\"bob@example.com\"}";

        User user = json.parseObject(content);

        assertThat(user.getId()).isEqualTo(1L);
        assertThat(user.getName()).isEqualTo("Bob");
    }
}
```

---

## 十一、MockMvc 高级用法

**MockMvc 是 Spring 提供的用于测试 Web 层的工具**，它可以模拟 HTTP 请求并验证处理结果，而无需启动真实的 HTTP 服务器。

**核心优势**：
- **无需启动服务器**：测试启动快，节省时间
- **直接验证**：可以验证请求、响应、Model、View 的各个方面
- **完整控制**：可以模拟各种 HTTP 场景（参数、头、Cookie 等）

**基本流程**：
1. `MockMvcRequestBuilders`：构建请求（GET、POST、PUT、DELETE）
2. `MockMvcResultMatchers`：验证响应状态、内容、视图等
3. `MockMvcResultHandlers`：处理结果（如打印到控制台）

### 11.1 请求构建

MockMvc 支持各种 HTTP 方法和请求参数构建方式。

```java
// GET 请求
mockMvc.perform(get("/api/users"))
    .andExpect(status().isOk());

// 带查询参数（?name=Alice&age=25）
mockMvc.perform(get("/api/users")
        .param("name", "Alice")
        .param("age", "25"))
    .andExpect(status().isOk());

// RESTful 路径参数（/users/1）
mockMvc.perform(get("/api/users/{id}", 1))
    .andExpect(status().isOk());

// 请求头
mockMvc.perform(get("/api/users")
        .header("Authorization", "Bearer token123")
        .accept(MediaType.APPLICATION_JSON))
    .andExpect(status().isOk());

// Cookie
mockMvc.perform(get("/api/users")
        .cookie(new Cookie("session_id", "abc123")))
    .andExpect(status().isOk());
```

### 11.2 POST/PUT/DELETE 请求

```java
// POST JSON
mockMvc.perform(post("/api/users")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"Alice\",\"email\":\"alice@example.com\"}"))
    .andExpect(status().isCreated());

// 使用 ObjectMapper
mockMvc.perform(post("/api/users")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(userRequest)))
    .andExpect(status().isOk());

// 文件上传
mockMvc.perform(multipart("/api/upload")
        .file("file", "content".getBytes())
        .param("description", "Test file"))
    .andExpect(status().isOk());

// 表单提交
mockMvc.perform(post("/api/users/form")
        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .param("name", "Alice")
        .param("email", "alice@example.com"))
    .andExpect(status().isOk());
```

### 11.3 MockMvc 结果匹配

```java
// 状态码
.andExpect(status().isOk())
.andExpect(status().isCreated())
.andExpect(status().isNotFound())
.andExpect(status().isBadRequest())
.andExpect(status().isInternalServerError());

// JSON 路径
.andExpect(jsonPath("$.id").value(1))
.andExpect(jsonPath("$.name").value("Alice"))
.andExpect(jsonPath("$.email").exists())
.andExpect(jsonPath("$.age").isNumber())
.andExpect(jsonPath("$.address.city").value("Beijing"));

// Header
.andExpect(header().string("X-Custom-Header", "value"))
.andExpect(header().exists("Location"))
.andExpect(content().contentType(MediaType.APPLICATION_JSON));

// Cookie
.andExpect(cookie().value("session_id", "abc123"))
.andExpect(cookie().httpOnly("session_id", true));

// Model
.andExpect(model().attribute("user", user))
.andExpect(model().attributeExists("user"))
.andExpect(model().hasNoErrors());
```

---

## 十二、测试配置

**测试配置用于在测试环境中自定义 Spring 应用上下文的行为**。Spring Boot 提供了多种方式来实现测试配置。

**常用场景**：
- 禁用部分自动配置（如禁用 Redis、RabbitMQ 等）
- 自定义测试专用的 Bean
- 注入测试辅助工具

### 12.1 测试配置类

`@TestConfiguration` 是专门为测试设计的配置类注解，它**不会在生产启动时被扫描**，只会在测试环境中生效。

**两种配置方式**：
1. `@Import(TestConfig.class)`：显式导入测试配置类
2. `@TestConfiguration` + `@Import`：将测试配置类定义为内部类

```java
@SpringBootTest
@Import(TestConfig.class)
class IntegrationTest {

    @Autowired
    private TestConfig testConfig;

    @Test
    void test() {
        assertThat(testConfig.getBaseUrl()).isNotEmpty();
    }
}

@TestConfiguration
static class TestConfig {

    @Bean
    public String baseUrl() {
        return "http://localhost:8080";
    }

    @Bean
    public MockRestServiceServer mockServer(RestTemplate restTemplate) {
        return MockRestServiceServer.createServer(restTemplate);
    }
}
```

### 12.2 测试切片与自定义配置

```java
@WebMvcTest(controllers = UserController.class)
@Import(TestSecurityConfig.class)
class SecureUserControllerTest {

    @Test
    void testWithCustomSecurity() {
        // 使用自定义安全配置
    }
}

@TestConfiguration
static class TestSecurityConfig {
    @Bean
    public SecurityFilterChain testFilterChain() {
        // 自定义安全配置
    }
}
```

---

## 十三、测试事务管理

**测试事务管理确保测试数据的隔离性**，通过在测试结束时自动回滚事务，避免测试数据污染数据库。

**核心原则**：
- 测试应该相互独立，不依赖执行顺序
- 测试不应该留下脏数据
- 测试数据应该可以被重复插入

### 13.1 @Transactional 测试

`@Transactional` 注解会自动为测试方法开启事务，测试结束后自动回滚。这是**最常用的测试数据隔离方式**。

```java
@SpringBootTest
@Transactional
class TransactionalTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void testDataPersisted() {
        User user = new User("Alice", "alice@example.com");
        userRepository.save(user);

        // 数据已保存到数据库（但会回滚）
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Rollback(false)    // 禁用自动回滚
    @Test
    void testNoRollback() {
        // 数据会真实提交到数据库
        userRepository.save(new User("Bob", "bob@example.com"));
    }
}
```

### 13.2 TestTransaction 编程式管理

`TestTransaction` 提供了**编程式的事务管理**，适用于需要在测试中途提交或回滚的场景。

```java
@SpringBootTest
@Transactional
class ProgrammaticTransactionTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void testMidpoint() {
        userRepository.save(new User("Alice", "alice@example.com"));
        assertThat(userRepository.count()).isEqualTo(1);

        TestTransaction.flagForCommit();
        TestTransaction.end();

        // 新事务开始
        TestTransaction.start();
        assertThat(userRepository.count()).isEqualTo(1);

        TestTransaction.flagForRollback();
    }
}
```

---

## 十四、异步测试

**异步测试需要特殊处理，因为异步任务的执行时间不确定**。Spring Boot 提供了 `@Async` 支持，但测试异步方法时需要等待异步完成。

**测试策略**：
- 使用 `CompletableFuture.get()` 等待结果
- 使用 Awaitability 库轮询异步状态
- 设置合理的超时时间

### 14.1 @Async 测试

```java
@SpringBootTest
class AsyncServiceTest {

    @Autowired
    private AsyncService asyncService;

    @Test
    void testAsyncVoid() {
        asyncService.executeAsync();
        // 等待异步完成（最多5秒）
        await().atMost(5, TimeUnit.SECONDS)
            .untilAsserted(() ->
                assertThat(asyncService.isCompleted()).isTrue()
            );
    }

    @Test
    void testAsyncReturn() throws Exception {
        CompletableFuture<String> future = asyncService.getValueAsync();

        String result = future.get(5, TimeUnit.SECONDS);
        assertThat(result).isEqualTo("async_value");
    }
}
```

---

## 十五、JaCoCo 覆盖率配置

**JaCoCo（Java Code Coverage Library）是常用的测试覆盖率工具**，可以统计代码被测试覆盖的程度。

**核心目标**：
- `LINE`：行覆盖率 - 代码行数被测试执行的比例
- `BRANCH`：分支覆盖率 - 条件分支（如 if/else）被测试覆盖的比例
- `CLASS`：类覆盖率 - 类被测试覆盖的比例

**执行阶段配置**：
- `prepare-agent`：准备 JaCoCo Agent（收集覆盖率数据）
- `report`：生成覆盖率报告
- `check`：验证覆盖率是否达到阈值（可设置失败条件）

### 15.1 完整配置示例（含排除规则）

以下是一个完整的 JaCoCo 配置，包含覆盖率阈值检查和排除规则：

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.12</version>
    <executions>
        <!-- 1. 准备 Agent：在测试执行前插入 JaCoCo Agent -->
        <execution>
            <goals>
                <goal>prepare-agent</goal>
            </goals>
        </execution>
        
        <!-- 2. 生成报告：测试后生成 HTML/XML 报告 -->
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals>
                <goal>report</goal>
            </goals>
        </execution>
        
        <!-- 3. 检查覆盖率：验证是否达到阈值 -->
        <execution>
            <id>check</id>
            <phase>test</phase>
            <goals>
                <goal>check</goal>
            </goals>
            <configuration>
                <!-- 排除非业务代码 -->
                <excludes>
                    <exclude>**/dto/**</exclude>           <!-- 数据传输对象 -->
                    <exclude>**/entity/**</exclude>        <!-- 实体类 -->
                    <exclude>**/*Config*.java</exclude>    <!-- 配置类 -->
                    <exclude>**/*Application*.java</exclude><!-- 启动类 -->
                </excludes>
                
                <!-- 覆盖率阈值规则 -->
                <rules>
                    <rule>
                        <element>BUNDLE</element>
                        <limits>
                            <!-- 行覆盖率至少 80% -->
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.80</minimum>
                            </limit>
                            <!-- 分支覆盖率至少 80% -->
                            <limit>
                                <counter>BRANCH</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.80</minimum>
                            </limit>
                            <!-- 方法覆盖率至少 70% -->
                            <limit>
                                <counter>METHOD</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.70</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

**配置说明**：

| 配置项 | 说明 |
|--------|------|
| `prepare-agent` | 在 JVM 启动时注入 JaCoCo Agent，收集执行数据 |
| `report` | 生成覆盖率报告（HTML 在 `target/site/jacoco/`） |
| `check` | 验证覆盖率是否达标，不达标则构建失败 |
| `excludes` | 排除不需要统计覆盖率的类 |
| `minimum` | 覆盖率阈值（0.80 = 80%） |

**常见排除项**：
- `**/dto/**` - DTO 类通常只有 getter/setter，无需测试
- `**/entity/**` - Entity 类映射数据库表，测试由 DAO 层覆盖
- `**/*Config*.java` - 配置类通常是 Spring 自动配置
- `**/*Application*.java` - 启动类只有 main 方法

---

## 十六、常见问题与最佳实践

**本章节汇总了单元测试中的常见问题和最佳实践**，帮助开发者避免常见的测试陷阱。

### 16.1 测试隔离问题

```java
// 问题：静态变量共享
class BadTest {
    private static int counter = 0;

    @Test
    void test1() {
        counter++;
        assertThat(counter).isEqualTo(1); // 可能失败！
    }

    @Test
    void test2() {
        counter++; // 可能受 test1 影响
    }
}

// 解决：使用实例变量
class GoodTest {
    private int counter = 0; // 每个测试独立实例

    @Test
    void test1() {
        counter++;
        assertThat(counter).isEqualTo(1);
    }

    @Test
    void test2() {
        counter++; // 独立实例，不受影响
        assertThat(counter).isEqualTo(1);
    }
}
```

### 16.2 Mock 对象调用真实方法问题

```java
// 问题：when() 会先调用真实方法
class BadSpyTest {
    @Spy
    private List<String> spyList = new ArrayList<>();

    @Test
    void testBad() {
        when(spyList.size()).thenReturn(10); // 调用真实方法，可能有副作用
    }
}

// 解决：使用 doReturn().when()
class GoodSpyTest {
    @Spy
    private List<String> spyList = new ArrayList<>();

    @Test
    void testGood() {
        doReturn(10).when(spyList).size(); // 不会调用真实方法
    }
}
```

### 16.3 参数化测试参数不匹配

```java
// 问题：参数数量不匹配
@ParameterizedTest
@CsvSource({"Alice, 25"}) // 只有2个参数
void testBad(String name, int age, String email) { // 需要3个参数
    // 运行时错误
}

// 解决：确保参数匹配
@ParameterizedTest
@CsvSource({"Alice, 25, alice@example.com"})
void testGood(String name, int age, String email) {
    assertThat(name).isNotEmpty();
}
```

### 16.4 测试命名规范

```java
// 推荐：描述性名称
@Test
void shouldReturnUserWhenIdExists() { }

@Test
void shouldThrowExceptionWhenUserNotFound() { }

@Test
void shouldValidateEmailFormat() { }

// 或使用 @DisplayName
@Test
@DisplayName("当用户存在时，返回用户信息")
void testGetUser() { }
```

### 16.5 AAA 模式

```java
@Test
void testWithdrawMoney() {
    // Arrange - 准备测试数据
    Account account = new Account(BigDecimal.valueOf(1000));
    account.setFrozen(true);

    // Act - 执行被测试的方法
    account.withdraw(BigDecimal.valueOf(100));

    // Assert - 验证结果
    assertThat(account.getBalance())
        .isEqualByComparingTo(BigDecimal.valueOf(900));
    assertThat(account.isFrozen()).isTrue();
}
```

---

## 十七、快速参考

**本章节提供测试相关知识的快速查阅**，将常用的注解、断言、方法等以速查表的形式呈现，方便在实际开发中快速查找。

### 17.1 常用注解速查

```java
// 生命周期:
@BeforeAll      // 所有测试前执行一次（必须是 static 方法）
@AfterAll       // 所有测试后执行一次（必须是 static 方法）
@BeforeEach     // 每个测试前执行
@AfterEach      // 每个测试后执行

// 测试执行:
@Test                       // 测试方法
@ParameterizedTest          // 参数化测试
@RepeatedTest(n)            // 重复测试 n 次
@Disabled                    // 禁用测试
@Tag("tag")                 // 测试分组

// 条件执行:
@EnabledOnOs(OS.LINUX)                // 只在 Linux 运行
@EnabledOnJre(JRE.JAVA_17)            // 只在 Java 17 运行
@EnabledIfEnvironmentVariable(named, value)  // 环境变量条件

// Mock:
@Mock            // Mockito Mock 对象（需 @ExtendWith(MockitoExtension)）
@Spy             // Mockito Spy 对象
@MockBean        // Spring Boot Mock Bean（注册到 Spring 容器）
@SpyBean         // Spring Boot Spy Bean
@InjectMocks     // 自动注入到被测试对象

// Spring 测试:
@SpringBootTest  // 完整应用测试
@WebMvcTest      // Web 层切片
@DataJpaTest     // JPA 切片
@JsonTest        // JSON 序列化测试
@Transactional    // 测试事务（自动回滚）
@ActiveProfiles  // 激活指定配置
```

### 17.2 AssertJ 常用断言

```
对象:
  isEqualTo()     - 相等
  isNotEqualTo()  - 不等
  isNull()        - 为空
  isNotNull()     - 不为空
  isSameAs()      - 同一引用
  isInstanceOf()  - 类型检查

字符串:
  contains()      - 包含
  startsWith()    - 开头
  endsWith()      - 结尾
  matches()       - 正则匹配
  isEmpty()       - 为空
  isBlank()       - 为空白

数字:
  isGreaterThan() - 大于
  isLessThan()   - 小于
  isBetween()    - 之间
  isPositive()   - 正数
  isNegative()   - 负数

集合:
  hasSize()       - 大小
  contains()      - 包含
  containsExactly()  // 精确包含
  isEmpty()         // 为空
  allMatch()        // 全部匹配
  anyMatch()        // 任意匹配

// 异常:
assertThatThrownBy(() -> {}).isInstanceOf()
assertThatExceptionOfType().isThrownBy()
```

### 17.3 Mockito 常用方法

Mockito 主要用于**模拟（Mock）依赖对象**，使测试更加专注和快速。

```java
// Stubbing - 设置方法返回值
when(mock.method()).thenReturn(value);           // 返回值
when(mock.method()).thenThrow(exception);       // 抛出异常
when(mock.method()).thenAnswer(invocation -> {}); // 动态返回值
doReturn(value).when(mock).method();            // doReturn 风格

// 验证 - 确认方法被调用
verify(mock).method();                           // 验证调用一次
verify(mock, times(n)).method();                 // 验证调用 n 次
verify(mock, never()).method();                  // 验证从未调用
verify(mock, atLeastOnce()).method();           // 至少调用一次
verify(mock, atMost(n)).method();               // 至多调用 n 次

// 复杂场景
when(mock.getUser().getAddress().getCity()).thenReturn("Beijing"); // 深度 Stub
verifyNoMoreInteractions(mock);                 // 验证无其他调用
verifyZeroInteractions(mock);                   // 验证从未调用
```

---

## 十八、分层架构测试最佳实践

### 18.1 各层测试职责概述

在典型的 Spring Boot 分层架构中，测试需要覆盖 Controller 层、Service 层和 DAO/Mapper 层。**每层测试的关注点不同**，合理分配测试资源可以提高测试效率和质量。

| 层级 | 测试重点 | 测试类型 | 执行速度 |
|------|----------|----------|----------|
| **Controller** | 请求响应、参数校验、异常处理 | 单元测试/集成测试 | 快 |
| **Service** | 业务逻辑、事务边界、复杂计算 | 单元测试 | 非常快 |
| **DAO/Mapper** | SQL 正确性、数据持久化 | 集成测试 | 较慢 |

### 18.2 Controller 层测试

#### 18.2.1 测试目标

Controller 层是系统的对外接口，测试重点包括：
- **HTTP 状态码**：返回是否符合预期（200、201、400、404、500等）
- **响应数据**：返回的 JSON 结构是否正确
- **参数校验**：无效参数是否被正确拒绝
- **异常处理**：异常情况是否返回友好的错误信息

#### 18.2.2 推荐方案：@WebMvcTest 切片测试

`@WebMvcTest` 是专门为 Controller 测试设计的切片测试注解，它**只加载 Web 层组件**，不加载完整的应用上下文，因此启动速度很快。

```java
@WebMvcTest(controllers = UserController.class)  // 只加载 UserController
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean          // 替换 Spring 容器中的 UserService
    private UserService userService;

    @MockBean
    private ValidationService validationService;

    @Test
    @DisplayName("GET /api/users/{id} - 用户存在时返回200")
    void testGetUser_Success() throws Exception {
        // 准备测试数据
        User user = new User(1L, "Alice", "alice@example.com");
        when(userService.findById(1L)).thenReturn(user);

        // 执行 GET 请求并验证
        mockMvc.perform(get("/api/users/1"))
            .andExpect(status().isOk())                    // 验证状态码
            .andExpect(jsonPath("$.id").value(1))           // 验证 JSON 结构
            .andExpect(jsonPath("$.name").value("Alice"))
            .andExpect(jsonPath("$.email").value("alice@example.com"));

        // 验证交互
        verify(userService).findById(1L);
    }

    @Test
    @DisplayName("GET /api/users/{id} - 用户不存在时返回404")
    void testGetUser_NotFound() throws Exception {
        when(userService.findById(999L)).thenReturn(null);

        mockMvc.perform(get("/api/users/999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("用户不存在"));

        verify(userService).findById(999L);
    }

    @Test
    @DisplayName("POST /api/users - 参数校验失败返回400")
    void testCreateUser_ValidationError() throws Exception {
        when(validationService.validate(any()))
            .thenReturn(List.of(new ValidationError("email", "邮箱格式不正确")));

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"email\":\"invalid\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("email"));

        verify(validationService).validate(any());
    }
}
```

#### 18.2.3 为什么使用 @MockBean 而不是 @Mock？

```java
@MockBean   // 替换 Spring 容器中的 Bean，用于 @WebMvcTest、@DataJpaTest 等切片测试
private UserService userService;

@Mock       // 仅创建 Mock 对象，不注入 Spring 容器，用于纯单元测试
private UserService userService;
```

**关键区别**：`@MockBean` 会将 Mock 对象放入 Spring 容器中，替换原有的 Bean；而 `@Mock` 只是创建一个普通的 Mockito Mock 对象。

#### 18.2.4 常见的 MockMvc 请求验证方法

```java
// 状态码验证
.andExpect(status().isOk())
.andExpect(status().isCreated())
.andExpect(status().isBadRequest())
.andExpect(status().isNotFound())
.andExpect(status().isInternalServerError())

// JSON 路径验证
.andExpect(jsonPath("$.id").value(1))
.andExpect(jsonPath("$.name").exists())
.andExpect(jsonPath("$.address.city").value("Beijing"))
.andExpect(jsonPath("$").isArray())
.andExpect(jsonPath("$.length()").value(3))

// Header 验证
.andExpect(header().string("X-Request-Id", "12345"))
.andExpect(header().exists("Authorization"))

// ContentType 验证
.andExpect(content().contentType(MediaType.APPLICATION_JSON))

// Model 属性验证
.andExpect(model().attribute("user", user))
.andExpect(model().hasNoErrors())
```

### 18.3 Service 层测试

#### 18.3.1 测试目标

Service 层是业务逻辑的核心，测试重点包括：
- **业务逻辑**：计算、转换、规则判断是否正确
- **事务边界**：事务是否正确开启、提交或回滚
- **依赖调用**：是否正确调用了依赖的 DAO 或外部服务
- **边界条件**：空值、极值的处理

#### 18.3.2 推荐方案：纯 Mockito 单元测试

Service 层测试推荐使用**纯单元测试**方式，不启动 Spring 容器，使用 Mockito 模拟依赖。这种方式**执行速度最快**，且测试用例之间完全隔离。

```java
@ExtendWith(MockitoExtension.class)  // 使用 MockitoExtension，无需 Spring 容器
class OrderServiceTest {

    @Mock           // 模拟依赖的 DAO/Mapper
    private OrderMapper orderMapper;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks    // 自动注入 Mock 对象到 OrderService
    private OrderService orderService;

    @Test
    @DisplayName("创建订单 - 验证库存扣减和订单保存")
    void testCreateOrder() {
        // 准备测试数据
        OrderRequest request = new OrderRequest();
        request.setUserId(1L);
        request.setProductId(10L);
        request.setQuantity(2);

        Product product = new Product();
        product.setId(10L);
        product.setStock(100);
        product.setPrice(new BigDecimal("99.00"));

        Order order = new Order();
        order.setId(1L);
        order.setOrderNo("ORD20240101001");

        // Stub 行为
        when(productMapper.selectById(10L)).thenReturn(product);
        when(orderMapper.insert(any(Order.class))).thenReturn(1);

        // 执行
        Order result = orderService.createOrder(request);

        // 验证结果
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTotalAmount())
            .isEqualByComparingTo(new BigDecimal("198.00"));

        // 验证交互
        verify(productMapper).selectById(10L);
        verify(productMapper).updateStock(10L, 2);  // 验证库存扣减
        verify(orderMapper).insert(any(Order.class));
    }

    @Test
    @DisplayName("创建订单 - 库存不足时抛出异常")
    void testCreateOrder_InsufficientStock() {
        Product product = new Product();
        product.setId(10L);
        product.setStock(1);  // 库存不足

        when(productMapper.selectById(10L)).thenReturn(product);

        OrderRequest request = new OrderRequest();
        request.setProductId(10L);
        request.setQuantity(10);  // 需求量大于库存

        assertThatThrownBy(() -> orderService.createOrder(request))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("库存不足");

        // 验证订单未被保存
        verify(orderMapper, never()).insert(any(Order.class));
    }
}
```

#### 18.3.3 何时使用 @Spy 而非 @Mock？

当需要**保留真实方法调用**，只覆盖部分行为时，使用 `@Spy`：

```java
@Spy
private OrderService orderService;  // 使用真实对象

@Test
void testWithPartialRealBehavior() {
    // stub 部分方法
    doReturn(true).when(orderService).isVipUser(anyLong());

    // 其他方法仍然调用真实实现
    Order result = orderService.calculateDiscount(order);

    assertThat(result.getDiscount()).isGreaterThan(0);
}
```

#### 18.3.4 事务测试

Service 层通常涉及事务管理，测试时需要注意：

```java
@Test
@DisplayName("批量操作 - 事务回滚测试")
void testTransactionRollback() {
    // 使用 Spring 容器测试才能验证事务
    // 此时需要使用 @SpringBootTest + @Transactional
}

@SpringBootTest
@Transactional  // 测试结束后自动回滚
class OrderServiceTransactionTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderMapper orderMapper;

    @Test
    @DisplayName("异常发生时事务回滚")
    void testTransactionRollback() {
        int countBefore = orderMapper.selectCount(null);

        assertThatThrownBy(() -> orderService.createOrderWithError())
            .isInstanceOf(RuntimeException.class);

        // 事务回滚，数据库记录不变
        int countAfter = orderMapper.selectCount(null);
        assertThat(countAfter).isEqualTo(countBefore);
    }
}
```

### 18.4 DAO/Mapper 层测试

#### 18.4.1 测试目标

DAO/Mapper 层直接与数据库交互，测试重点包括：
- **SQL 正确性**：查询条件、分页、排序是否正确
- **数据持久化**：新增、修改、删除是否成功
- **关联查询**：多表关联查询结果是否正确
- **事务处理**：批量操作的事务行为

#### 18.4.2 推荐方案：@DataJpaTest 或 @SpringBootTest + H2

MyBatis-Plus 的 Mapper 测试推荐使用**嵌入式数据库（如 H2）** 进行集成测试，避免对正式数据库的影响。

```java
@SpringBootTest
@ActiveProfiles("test")           // 激活测试配置，使用 H2 数据源
@Transactional                     // 测试结束后自动回滚
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProductMapperTest {

    @Autowired
    private ProductMapper productMapper;

    @Test
    @Order(1)
    @DisplayName("插入商品 - 验证自增ID")
    void testInsert() {
        Product product = new Product();
        product.setName("Test Product");
        product.setPrice(new BigDecimal("99.00"));
        product.setStock(100);
        product.setCategory("测试分类");
        product.setStatus(1);

        int result = productMapper.insert(product);

        assertThat(result).isEqualTo(1);
        assertThat(product.getId()).isNotNull();  // 验证自增 ID
    }

    @Test
    @Order(2)
    @DisplayName("根据ID查询 - 验证返回对象完整性")
    void testSelectById() {
        Product product = productMapper.selectById(1L);

        assertThat(product).isNotNull();
        assertThat(product.getId()).isEqualTo(1L);
        assertThat(product.getName()).isNotBlank();
        assertThat(product.getPrice()).isNotNull();
    }

    @Test
    @DisplayName("条件查询 - LambdaQueryWrapper")
    void testSelectByWrapper() {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getCategory, "手机")
               .gt(Product::getPrice, new BigDecimal("5000"))
               .orderByDesc(Product::getCreateTime)
               .last("LIMIT 10");

        List<Product> products = productMapper.selectList(wrapper);

        assertThat(products).isNotEmpty();
        assertThat(products).allMatch(p -> p.getCategory().equals("手机"));
        assertThat(products).allMatch(p -> p.getPrice().compareTo(new BigDecimal("5000")) > 0);
    }

    @Test
    @DisplayName("分页查询 - 验证分页结果")
    void testSelectPage() {
        IPage<Product> page = new Page<>(1, 2);  // 第1页，每页2条

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(Product::getId);

        IPage<Product> result = productMapper.selectPage(page, wrapper);

        assertThat(result.getCurrent()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(2);
        assertThat(result.getTotal()).isGreaterThan(0);
    }

    @RepeatedTest(3)  // 重复执行3次，验证插入稳定性
    @DisplayName("批量插入 - 重复测试")
    void testBatchInsert(RepetitionInfo info) {
        for (int i = 0; i < 10; i++) {
            Product product = new Product();
            product.setName("Batch Product " + i);
            product.setPrice(new BigDecimal("10.00"));
            product.setStock(10);
            product.setStatus(1);

            productMapper.insert(product);
        }

        assertThat(productMapper.selectCount(null)).isGreaterThan(0);
    }

    @Test
    @DisplayName("更新商品 - 验证更新结果")
    void testUpdate() {
        Product product = productMapper.selectById(1L);
        String originalName = product.getName();
        String newName = "Updated " + originalName;

        product.setName(newName);
        int result = productMapper.updateById(product);

        assertThat(result).isEqualTo(1);

        Product updated = productMapper.selectById(1L);
        assertThat(updated.getName()).isEqualTo(newName);
    }

    @Test
    @DisplayName("删除商品 - 验证软删除")
    void testDelete() {
        // 先插入一条数据
        Product product = new Product();
        product.setName("To Be Deleted");
        product.setPrice(new BigDecimal("1.00"));
        product.setStock(1);
        product.setStatus(1);
        productMapper.insert(product);
        Long deletedId = product.getId();

        // 执行删除
        int result = productMapper.deleteById(deletedId);

        assertThat(result).isEqualTo(1);

        // 验证是否软删除（查询不到）
        Product deleted = productMapper.selectById(deletedId);
        assertThat(deleted).isNull();  // MyBatis-Plus 自动处理逻辑删除
    }
}
```

#### 18.4.3 测试数据配置

使用 `@Sql` 注解加载测试数据：

```java
@Sql(scripts = "/db/test-data.sql", executionPhase = BEFORE_TEST_METHOD)
@Sql(scripts = "/db/cleanup.sql", executionPhase = AFTER_TEST_METHOD)
@Test
void testWithTestData() {
    // 测试方法执行前加载数据，执行后清理
}
```

或者使用 `H2` 的 `data-h2.sql` 文件自动加载：

```properties
# application-test.yml
spring:
  datasource:
    url: jdbc:h2:mem:testdb;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
    driver-class-name: org.h2.Driver
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema-h2.sql
      data-locations: classpath:db/data-h2.sql
```

### 18.5 测试金字塔策略

#### 18.5.1 金字塔模型

```
                    ▲
                   /█\        UI/端到端测试 (少量)
                  /███\
                 /█████\     集成测试 (适量)
                /███████\
               /█████████\   单元测试 (大量)
              /███████████\
             ▔▔▔▔▔▔▔▔▔▔▔▔▔
```

#### 18.5.2 各层测试比例建议

| 层级 | 建议比例 | 说明 |
|------|----------|------|
| **单元测试** | 70% | Controller、Service 的纯逻辑测试 |
| **集成测试** | 20% | Mapper 测试、使用 H2 的 DAO 测试 |
| **端到端测试** | 10% | 关键业务流程、跨系统交互 |

#### 18.5.3 实际项目中的测试策略

```
┌─────────────────────────────────────────────────────────────┐
│                    Controller 层                            │
│  • @WebMvcTest 切片测试                                      │
│  • Mock 所有 Service 依赖                                   │
│  • 验证 HTTP 响应、状态码、参数校验                           │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼ (Mock)
┌─────────────────────────────────────────────────────────────┐
│                    Service 层                               │
│  • @ExtendWith(MockitoExtension.class) 纯单元测试            │
│  • Mock Mapper/其他 Service 依赖                            │
│  • 验证业务逻辑、计算、事务                                   │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼ (使用 H2)
┌─────────────────────────────────────────────────────────────┐
│                    Mapper/DAO 层                            │
│  • @SpringBootTest + @ActiveProfiles("test")                │
│  • 使用嵌入式 H2 数据库                                     │
│  • 验证 SQL 正确性、数据持久化                                │
└─────────────────────────────────────────────────────────────┘
```

### 18.6 常见问题与解决方案

#### 问题1：MockMvc 返回 404

**可能原因**：
- `@WebMvcTest` 未指定正确的 Controller
- Controller 未被扫描到（缺少 `@RestController` 注解）

**解决方案**：
```java
@WebMvcTest(controllers = UserController.class)
@Import(UserController.class)  // 显式导入
class UserControllerTest { }
```

#### 问题2：Mock 对象没有注入成功

**可能原因**：
- 使用了 `@Mock` 而不是 `@MockBean`（在 Spring 测试中）
- `@InjectMocks` 不支持构造函数注入

**解决方案**：
```java
// 错误：@Mock 用于纯单元测试
@Mock
private UserService userService;

// 正确：在 Spring 测试中使用 @MockBean
@MockBean
private UserService userService;
```

#### 问题3：Service 测试中 Mock 对象为 null

**可能原因**：
- 忘记添加 `@ExtendWith(MockitoExtension.class)`
- `@InjectMocks` 无法找到合适的构造函数

**解决方案**：
```java
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    // 显式构造函数
    private UserService userService;

    UserServiceTest() {
        userService = new UserService(userRepository);
    }

    // 或者使用 @InjectMocks 自动注入
}
```

#### 问题4：Mapper 测试数据不干净

**可能原因**：
- 测试之间数据相互影响
- 未使用 `@Transactional` 回滚

**解决方案**：
```java
@SpringBootTest
@Transactional  // 自动回滚
class ProductMapperTest {
    // 每个测试方法结束后数据回滚
}
```

### 18.7 测试代码规范

#### 命名规范

```java
// 推荐：描述性测试名称
@Test
void shouldReturnUserWhenUserIdExists() { }

@Test
void shouldThrowExceptionWhenUserNotFound() { }

@Test
@DisplayName("当用户已存在时，抛出重复注册异常")
void testDuplicateRegistration() { }

// 不推荐：模糊的名称
@Test
void testGetUser() { }  // 什么情况下的 getUser？

@Test
void test1() { }  // 完全不知道测试什么
```

#### 测试结构（AAA 模式）

```java
@Test
void testOrderCreation() {
    // Arrange - 准备测试数据（可选）
    OrderRequest request = new OrderRequest();
    request.setUserId(1L);
    request.setProductId(10L);

    Product product = createTestProduct(10L);
    when(productMapper.selectById(10L)).thenReturn(product);

    // Act - 执行被测试的方法
    Order order = orderService.createOrder(request);

    // Assert - 验证结果
    assertThat(order).isNotNull();
    assertThat(order.getId()).isNotNull();
    assertThat(order.getTotalAmount())
        .isEqualByComparingTo(product.getPrice());

    // Verify - 验证交互（可选）
    verify(orderMapper).insert(any(Order.class));
}
```

#### 测试隔离原则

```java
class BadTest {
    private static int counter = 0;  // ❌ 静态变量导致测试间共享

    @Test
    void test1() {
        counter++;
    }
}

class GoodTest {
    private int counter = 0;  // ✅ 实例变量，每个测试独立

    @Test
    void test1() {
        counter++;
    }
}
```