# 农业社区服务代码安全检查报告

**检查日期**: 2026-02-12  
**检查范围**: `agri-service/src/main/java/com/agri/service/service/impl/` 下的所有Service实现类  
**检查目标**: 识别生产环境部署前存在的安全风险和潜在问题

---

## 一、高危风险 (High Risk) - 必须修复

### 1. SQL注入风险 [CRITICAL]

**位置**:
- `PointServiceImpl.java:69`
- `UserActionServiceImpl.java:122`

**问题描述**:
```java
// PointServiceImpl.java 第69行
.setSql("points = points + " + amount);

// UserActionServiceImpl.java 第122行
String sqlSegment = "like_count = like_count + " + delta;
```

使用了字符串拼接的方式构建SQL语句，虽然`amount`和`delta`看起来是数值类型，但如果这些值来自外部输入且未经严格校验，攻击者可能通过构造特殊值注入恶意SQL。

**风险等级**: 🔴 高危  
**修复建议**:
```java
// 使用参数化查询或MyBatis的表达式
.setSql("points = points + {0}", amount);
// 或者使用数学表达式API避免字符串拼接
```

---

### 2. 敏感信息泄露 [HIGH]

**位置**: `UserServiceImpl.java:91-92`

**问题描述**:
```java
System.out.println("输入密码: " + dto.getPassword());
System.out.println("DB库密码: " + user.getPassword());
```

在生产环境中打印明文密码到控制台/日志，存在严重的安全隐患。日志文件可能被未授权访问，导致用户密码泄露。

**风险等级**: 🔴 高危  
**修复建议**:
```java
// 删除或替换为无敏感信息的日志
log.debug("登录失败: 用户名={}, 原因=密码不匹配", dto.getUsername());
```

---

### 3. 空指针异常风险 [HIGH]

**位置**: `AnswerServiceImpl.java:80-84`

**问题描述**:
```java
if (answer.getUserId().equals(currentUserId)) {  // 第80行
    throw new BusinessException("不能采纳自己的回答");
}

if (answer == null) throw new BusinessException("回答不存在");  // 第84行
```

代码先访问`answer.getUserId()`，然后再检查`answer`是否为null。如果`answer`为null，第80行会抛出NPE。

**风险等级**: 🟠 高危  
**修复建议**:
```java
if (answer == null) throw new BusinessException("回答不存在");
if (answer.getUserId().equals(currentUserId)) {
    throw new BusinessException("不能采纳自己的回答");
}
```

---

## 二、中危风险 (Medium Risk) - 强烈建议修复

### 4. 重复数据库查询 [MEDIUM]

**位置**: `UserServiceImpl.java:73-112`

**问题描述**:
`login`方法中存在逻辑混乱，重复查询了两次用户数据（第79行和第97行），且两次都进行了密码校验。这会导致：
- 不必要的性能开销
- 代码逻辑难以维护
- 可能存在逻辑漏洞

**风险等级**: 🟡 中危  
**修复建议**: 重构login方法，移除重复代码。

---

### 5. 线程池资源泄露 [MEDIUM]

**位置**: `QuestionServiceImpl.java:48-53`

**问题描述**:
```java
private final ExecutorService executor = new ThreadPoolExecutor(
    10, 20, 60L, TimeUnit.SECONDS,
    new ArrayBlockingQueue<>(100),
    Executors.defaultThreadFactory(),
    new ThreadPoolExecutor.AbortPolicy()
);
```

创建了线程池但没有看到关闭逻辑。当应用重启或热部署时，线程池中的线程可能无法正常关闭，导致资源泄露。

**风险等级**: 🟡 中危  
**修复建议**: 
```java
@PreDestroy
public void destroy() {
    executor.shutdown();
    try {
        if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
            executor.shutdownNow();
        }
    } catch (InterruptedException e) {
        executor.shutdownNow();
    }
}
```

---

### 6. 网络连接资源管理 [MEDIUM]

**位置**: `QuestionServiceImpl.java:163-276`

**问题描述**:
使用`HttpURLConnection`调用外部API时，虽然finally块中调用了`disconnect()`，但在高并发场景下可能存在问题：
- 连接没有及时释放回连接池
- 没有设置连接超时和读取超时

**风险等级**: 🟡 中危  
**修复建议**:
```java
connection.setConnectTimeout(5000);  // 连接超时5秒
connection.setReadTimeout(30000);    // 读取超时30秒
connection.setRequestProperty("Connection", "close"); // 不使用长连接
```

---

### 7. 双重积分增加 [MEDIUM]

**位置**: `PointServiceImpl.java:52,55`

**问题描述**:
```java
addPoints(userId, 5, "SIGN_IN", "每日签到");  // 第52行
// 3. 加积分 (+5分)
addPoints(userId, 5, "SIGN_IN", "每日签到");  // 第55行
```

签到时重复调用了两次`addPoints`，会导致用户一次签到获得10积分，与注释说明的"+5分"不符。

**风险等级**: 🟡 中危  
**修复建议**: 删除重复的调用。

---

## 三、低危风险 (Low Risk) - 建议优化

### 8. 硬编码魔法值 [LOW]

**位置**:
- `QuestionServiceImpl.java:167,265,370-371` - 积分值5硬编码
- `UserServiceImpl.java:62` - 初始积分50硬编码
- `PointServiceImpl.java:52,55` - 签到积分5硬编码

**风险等级**: 🟢 低危  
**修复建议**: 使用常量或配置中心管理这些值。

---

### 9. 分页参数未校验 [LOW]

**位置**: 多个分页查询方法

**问题描述**:
多个方法如`getPage(int page, int size, ...)`未对参数进行校验，可能导致：
- `page`为负数或0
- `size`过大导致内存溢出

**风险等级**: 🟢 低危  
**修复建议**:
```java
public Page<ArticleVO> getPage(int page, int size, ...) {
    page = Math.max(1, page);
    size = Math.min(size, 100); // 限制最大每页100条
    // ...
}
```

---

### 10. 数据不一致性 [LOW]

**位置**: `UserServiceImpl.java:177-178`

**问题描述**:
```java
articlePage.setTotal(actionPage.getTotal());
```

过滤掉已删除文章后，返回的total仍是原始的total值，与实际的记录数不符。

**风险等级**: 🟢 低危  
**修复建议**: 
```java
articlePage.setTotal(sortedArticles.size());
```

---

### 11. 缺少事务传播配置 [LOW]

**位置**: `AnswerServiceImpl.java:39`

**问题描述**:
`publish`方法涉及数据库操作但没有加`@Transactional`注解，如果后续扩展逻辑可能导致数据不一致。

**风险等级**: 🟢 低危  
**修复建议**: 添加`@Transactional`注解。

---

## 四、代码质量建议

### 12. 重复代码

多个Service类中存在相似的`convertToVO`方法，建议抽取为公共工具类。

### 13. 日志规范

部分代码使用`System.out.println`，建议统一使用SLF4J/Logback。

### 14. 异常处理

`QuestionServiceImpl`中的JSON解析异常被静默忽略：
```java
catch (Exception ignore) {}  // 第229行
```
建议至少记录日志。

---

## 五、修复优先级

| 优先级 | 问题 | 文件 |
|--------|------|------|
| P0 | SQL注入风险 | PointServiceImpl, UserActionServiceImpl |
| P0 | 敏感信息泄露 | UserServiceImpl |
| P0 | 空指针风险 | AnswerServiceImpl |
| P1 | 线程池资源泄露 | QuestionServiceImpl |
| P1 | 重复数据库查询 | UserServiceImpl |
| P1 | 双重积分增加 | PointServiceImpl |
| P2 | 网络连接管理 | QuestionServiceImpl |
| P2 | 分页参数校验 | 多个文件 |
| P3 | 硬编码魔法值 | 多个文件 |
| P3 | 代码质量优化 | 多个文件 |

---

## 六、部署前检查清单

- [ ] 修复所有P0级别问题
- [ ] 配置合适的JVM参数（堆内存、GC策略）
- [ ] 配置数据库连接池参数
- [ ] 设置合理的线程池大小
- [ ] 配置日志级别为WARN/ERROR（生产环境）
- [ ] 启用SQL防火墙或WAF
- [ ] 配置监控告警（线程池活跃度、连接池使用率）
- [ ] 进行压力测试验证线程池配置

---

**报告生成工具**: 人工代码审计  
**建议复查周期**: 每次重大功能迭代后
