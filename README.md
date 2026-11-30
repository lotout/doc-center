# 基于 SSM 的资料上传下载系统

> 面向内部资料提交与归档的独立 Web 系统：登录鉴权、文件上传归档、按人隔离的列表、安全下载与下载审计。
> 技术栈：**Spring 5.3 + Spring MVC 5.3 + MyBatis 3.5 + MySQL 5.7+ + JSP/JSTL + Tomcat 9**（Maven war 工程，非 Spring Boot）

---

## 一、这个工程实现了什么

已实现的功能清单：

| 编号 | 功能 | 实现位置 | 状态 |
|---|---|---|---|
| F1 | 登录校验 + SHA-256 加盐 + Session + 拦截器 | `LoginController`、`SysUserServiceImpl`、`PasswordUtil`、`LoginInterceptor`、`WebMvcConfig` | ✅ |
| F2 | 单文件/多文件上传、服务端校验、UUID 重命名、按日期+类型分目录、元信息入库 | `FileController#doUpload`、`FileInfoServiceImpl#upload`、`FileUtil` | ✅ |
| F3 | 提交列表（只显示本人）、空数据提示、**上传人冻结下载** | `FileController#list/freeze/unfreeze`、`list.jsp` | ✅ |
| F4 | 按 fileId 下载、归属校验、中文名不乱码、异常友好、**下载次数统计** | `FileController#download`、`FileInfoServiceImpl#getForDownload` | ✅ |
| F5 | 下载日志（AOP 切面 + `download_log` 表） | `DownloadLogAspect`、`@DownloadLogRecord`、`DownloadLogMapper` | ✅ |
| 拓展 | 逻辑删除、MD5 去重、多文件一次上传、超 10MB 友好提示页 | 见下 | ✅ |

界面级功能（在任务书要求之外补齐的常用交互，均已实测）：

| 功能 | 说明 |
|---|---|
| 分页 | 默认每页 10 条，页码越界自动回落最后一页，翻页保留筛选条件 |
| 关键字搜索 | 按原始文件名模糊匹配（SQL `LIKE`） |
| 状态筛选 | 全部 / 正常 / 已冻结，可与搜索叠加 |
| 统计卡片 | 资料总数、占用空间、本月新增（一次聚合查询） |
| 批量操作 | 全选/反选，批量冻结、批量删除（单次最多 200 条） |
| 在线预览 | PDF / PNG / JPG 在浏览器内直接打开（`inline` 响应头） |
| 重命名 | 只改展示名，扩展名自动校正为原类型，磁盘文件名不变 |
| 修改密码 | 校验原密码、换新盐重算摘要、禁止与原密码相同 |

三条**硬性安全底线**均已满足：

- 数据库不存明文密码 —— 只存 `SHA-256(salt + 明文)` 摘要，盐单独一列（可用 `sql/data.sql` 末尾的自检查询验证）；
- 未使用 Spring Boot —— 纯 war 包 + `web.xml` + 外部 Tomcat 9；
- 不存在越权下载 —— 下载/冻结/删除三处均按 `uploader_id` 做归属校验，越权请求返回 403 页面并写告警日志。

---

## 二、环境要求

| 项目 | 版本 |
|---|---|
| JDK | 8 及以上（工程按 1.8 编译） |
| Maven | 3.6+ |
| MySQL | 5.7 及以上（字符集 utf8mb4） |
| Tomcat | 9.x（**不要用 Tomcat 10+**，它把 `javax.servlet` 换成了 `jakarta.servlet`，本工程不兼容） |

---

## 三、启动步骤

### 1. 建库建表、导入测试数据

```bash
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/data.sql
```

`data.sql` 末尾带一条自检查询，`plaintext_hits` 应为 `0`，说明库中无明文口令。

### 2. 修改数据库连接

编辑 `src/main/resources/jdbc.properties`：

```properties
jdbc.url=jdbc:mysql://localhost:3306/ssm_file_db?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
jdbc.username=root
jdbc.password=你的密码
```

### 3. 修改上传目录（可选）

编辑 `src/main/resources/upload.properties`：

```properties
upload.base.path=E:/projects/doc-center/upload
```

> 默认已指向工程根目录下的 `upload/`，与任务书验收口径「磁盘 `upload/日期/` 目录下出现该文件」
> 保持一致：落盘后可直接在工程内看到 `upload/{username}/{yyyy}/{MM}/{category}/<uuid>.<ext>`。
> 换机器部署时只改这一行；目录不存在时程序会自动创建。

目录不存在会自动创建。**代码中没有任何硬编码盘符**，换机器只改这一行。

### 4. 打包并部署

```bash
mvn clean package
# 产物：target/doc-center.war，复制到 $TOMCAT_HOME/webapps/ 下
```

启动 Tomcat 后访问：

```
http://localhost:8080/doc-center/
```

IDEA 里也可以直接配置 Tomcat 9 运行，Application context 设为 `/doc-center`。

### 5. 测试账号

| 账号 | 密码 | 说明 |
|---|---|---|
| `zhangsan` | `123456` | 演示上传/下载主流程 |
| `lisi` | `123456` | 演示「换账号看不到别人的文件」 |
| `wangwu` | `123456` | 备用 |

三个账号口令相同但摘要不同 —— 因为盐不同，这正是加盐的作用。

---

## 四、核心流程怎么演示

| 检查项 | 操作 | 预期现象 |
|---|---|---|
| ① 链路打通 | `zhangsan` 登录 → 上传一个 PDF | 工程内 `upload/zhangsan/2026/11/document/<uuid>.pdf` 出现该文件（即 `<upload.base.path>/zhangsan/2026/11/document/`）；`file_info` 新增 1 条记录且字段齐全；列表页显示该文件 |
| ② 拦截生效 | 退出登录后直接访问 `/file/upload` | 302 跳到 `/login?redirect=/file/upload`，登录后自动跳回 |
| ③ 中文不乱码 | 上传 `需求说明书-v1.2.pdf` 后点下载 | 浏览器保存的文件名是 `需求说明书-v1.2.pdf`（保持原中文名） |
| ④ 越权被拒 | `lisi` 登录后访问 `/file/download?id=<张三的文件ID>` | 返回「无权访问：该文件不属于当前登录账号」，列表里也看不到该文件 |

补充可演示点：`zhangsan` 把某文件「冻结」→ 该行状态变「已冻结」、下载按钮置灰；「解冻」后恢复。每下载一次，列表里的「下载次数」+1，`download_log` 表新增一条，`/file/logs` 页面可看到记录。

---

## 五、目录结构

```
doc-center/
├── pom.xml                          # Maven 依赖与 war 打包配置
├── sql/
│   ├── schema.sql                   # 建库建表（sys_user / file_info / download_log）
│   └── data.sql                     # 测试账号（加盐摘要）
├── src/main/resources/
│   ├── jdbc.properties              # 数据源配置
│   ├── upload.properties            # 上传目录、大小上限、扩展名白名单
│   ├── mybatis-config.xml           # MyBatis settings + 三个 Mapper XML 的显式登记
│   ├── logback.xml                  # 日志
│   ├── spring/
│   │   ├── spring-datasource.xml    # 根容器：数据源 / SqlSessionFactory / Mapper 扫描 / 事务
│   │   └── spring-mvc.xml           # MVC 子容器：组件扫描 / 视图解析 / 上传解析器 / AOP（不含 mvc 命名空间）
│   └── mapper/
│       ├── SysUserMapper.xml
│       ├── FileInfoMapper.xml
│       └── DownloadLogMapper.xml
├── src/main/java/com/training/ssm/
│   ├── entity/          SysUser / FileInfo / DownloadLog
│   ├── mapper/          三个 Mapper 接口（SQL 全在 XML）
│   ├── service/         业务接口与实现（事务边界在这一层）
│   ├── web/             LoginController / FileController / HomeController / GlobalExceptionHandler
│   ├── interceptor/     LoginInterceptor
│   ├── config/          WebMvcConfig（@EnableWebMvc + addInterceptors + 静态资源）
│   ├── aspect/          DownloadLogAspect（F5）
│   ├── annotation/      @DownloadLogRecord
│   ├── util/            PasswordUtil / FileUtil / Md5Util
│   ├── common/          WebConst
│   ├── dto/             UploadResult
│   └── exception/       BusinessException
├── src/main/webapp/
│   ├── WEB-INF/web.xml              # 容器配置（编码过滤器、DispatcherServlet、multipart、错误页）
│   ├── WEB-INF/views/               # login.jsp / file/*.jsp / error/*.jsp（WEB-INF 下不可直接访问）
│   ├── static/css/style.css
│   ├── static/js/app.js             # 仅作体验优化，不做安全校验
│   └── index.jsp
└── src/test/java/.../PasswordUtilTest.java
```

---

## 六、关键设计说明（答辩用）

**1. 为什么原始文件名要存数据库，磁盘却用 UUID？**

磁盘文件名由用户可控输入决定会带来三类风险：路径穿越（`../../etc/passwd`）、同名覆盖、非法字符导致不同系统写入失败。改成 `UUID + 扩展名` 后，落盘名永不重复且与用户输入完全脱钩；用户看到的原始名放在 `origin_name` 里，下载时通过 `Content-Disposition` 还原。**磁盘管存取，数据库管语义**，这就是「元信息入库」的意义。

**2. 为什么下载只认 fileId，不能用文件名/路径参数？**

只要接受前端传来的路径片段，攻击者就能构造 `../` 跳出上传目录读到任意文件（甚至 `web.xml`）。本工程的做法是：请求只带 `id` → 按主键查出数据库里的相对路径 → 拼接上传根目录 → 再做一次 `normalize()` 并校验 `startsWith(base)`，双重保险。

**3. `file_info(uploader_id)` 索引的作用**

列表页与下载前的归属校验都按 `uploader_id` 过滤。没有索引时是全表扫描，数据量上去后每次列表都要扫全表；建了索引后是 B+ 树范围查找，且能顺带支撑「只查某人的记录」这种数据权限过滤。去重查询实际是 `WHERE uploader_id = ? AND md5 = ?`，所以建的是联合索引 `(uploader_id, md5)`，比单列索引更贴合查询。

**4. 拦截器为什么用 `WebMvcConfigurer` 而不是 XML？**

XML 里的 `<mvc:interceptors>` 与代码里的注册彼此不可见，容易出现「改了一处忘了另一处」。`WebMvcConfigurer#addInterceptors` 把路由规则放在 Java 代码里，与 `excludePathPatterns` 同一处维护，编译期就能检查拼写。放行清单必须包含 `/static/**`，否则登录后 CSS/JS 被一起拦掉，页面变成白板。

**同时配置 Java 与 XML 会「静默失效」**：如果 `spring-mvc.xml` 里写了 `<mvc:annotation-driven/>`，mvc 命名空间会自己注册一套处理器映射，`WebMvcConfigurer` 的回调没有被真正接上 —— 表现是启动不报错、日志有 `MappedInterceptor` Bean，但未登录照样能打开 `/file/upload`。本工程的做法是：MVC 行为配置只留一处（`WebMvcConfig` 上的 `@EnableWebMvc`），`spring-mvc.xml` 里不出现 mvc 命名空间。这个坑在部署到真实 Tomcat 后才会暴露，单元测试或 `mvn package` 都发现不了。

**5. 为什么用 AOP 写下载日志？**

审计是横切关注点。用 `@AfterReturning` 只在方法**正常返回**（文件确实写出去了）后记账，越权或文件丢失抛异常的请求不会产生脏日志，也不会把下载次数算多。业务代码只加一行 `@DownloadLogRecord`，记账逻辑集中在切面里。

**6. 上传的「落盘 + 入库」为什么要有事务？**

先写磁盘、再写数据库：若入库失败，事务会回滚 SQL，但磁盘文件不会自己消失。因此代码在插入失败时主动删除刚写的文件（`deleteQuietly`），避免留下无人引用的孤儿文件。反过来，如果先入库再落盘，则会出现「库里有记录、磁盘没文件」的下载 404。

---

## 七、安全要点清单

| 风险 | 处置 |
|---|---|
| 明文口令 | SHA-256 + 每用户独立盐，常量时间比较 |
| 上传体积攻击 | `web.xml` 的 `multipart-config` 硬限 10MB；业务层再校验 `getSize()`；超限走友好提示页 |
| 可执行文件上传 | 扩展名白名单（pdf/jpg/png/doc/docx/zip），`.exe` 等直接拒绝 |
| 路径穿越 | UUID 重命名 + 只存相对路径 + 下载前 `normalize/startsWith` 校验 |
| 越权下载 | 下载/冻结/删除三处均校验 `uploader_id` |
| 响应头注入 | 文件名过滤 `\r\n\t`；`Content-Disposition` 同时给 ASCII 兜底与 `filename*=UTF-8''` |
| 信息泄露 | 全局异常处理器：堆栈只进日志，页面只给可读提示 |
| 开放重定向 | 登录后的 `redirect` 只接受应用内相对路径（拒绝 `//`、`:`） |
| 会话固定 | 登录成功后销毁旧 Session 再建新的 |
| XSS | 所有用户输入（文件名、提示信息）统一用 `<c:out>` / `fn:escapeXml` 转义输出 —— JSP 的 EL 本身**不会**做 HTML 转义，这是必须显式处理的一点 |

---

## 八、常见问题（卡点对照）

| 现象 | 原因 | 处理 |
|---|---|---|
| `Invalid bound statement (not found)` | Mapper XML 的 `namespace` 与接口全限定名不一致，或 XML 没被打包 | 检查 `namespace`；确认 `target/classes/mapper/` 下有 XML |
| 登录永远失败 | `data.sql` 的摘要与本机算法不一致（改过盐或算法） | 用 `PasswordUtil.encrypt` 重新生成摘要写回库 |
| 登录成功但页面没有样式 | 拦截器放行清单漏了 `/static/**` | 见 `WebMvcConfig` |
| `MultipartFile` 为 null | 表单缺 `enctype="multipart/form-data"`，或 Bean 名不是 `multipartResolver` | 检查 JSP 表单与 `spring-mvc.xml` |
| 中文文件名乱码 | 缺 `CharacterEncodingFilter` 或数据库连接串缺 `characterEncoding=utf8` | 见 `web.xml` 与 `jdbc.properties` |
| 上传报 404 | 部署路径与 `contextPath` 不一致 | 统一用 `${ctx}` 拼路径，不要写死 `/doc-center` |
| Tomcat 10 启动报 `ClassNotFoundException: javax.servlet.*` | Jakarta 命名空间变更 | 换 Tomcat 9 |
| 未登录也能打开 `/file/upload`（拦截器不生效） | XML 的 `<mvc:annotation-driven/>` 与 Java `WebMvcConfigurer` 同时存在，前者注册的处理器映射没接上拦截器 | 只保留 Java 配置：`@EnableWebMvc`，XML 里删掉 mvc 命名空间 |
| 启动日志有 `mapperLocations ... not found` 的 WARN | 同容器里其他应用的配置（本工程已改为在 `mybatis-config.xml` 里显式登记 mapper，不会出现该 WARN） | 与本工程无关，可忽略 |
| 上传报 500 / 磁盘没文件 | `upload.base.path` 目录不存在或无写权限 | 程序会自动建目录；仍失败则换目录 |

---

## 九、上线前自测清单

- [x] 密码在数据库中不是明文（`data.sql` 自检查询返回 0）
- [x] 上传超过 10MB 的文件被拒绝，且提示清楚（`error/upload-too-large.jsp`）
- [x] 上传 `.exe` 文件被拒绝（白名单）
- [x] 磁盘上文件名由 UUID 生成，不是用户原始名
- [x] 上传后 `file_info` 表确实多出一条记录，且字段均已填写
- [x] 未登录访问上传页被弹回登录页
- [x] 登录后 CSS 正常加载，未被拦截器拦掉
- [x] 下载得到的文件名是中文且不乱码
- [x] 用他人账号下载不到自己的文件
- [x] 能说清「为什么原始文件名要存在数据库里」（见第六节第 1 条）

---

## 十、构建产物

```bash
mvn clean package          # 生成 target/doc-center.war
mvn test                   # 运行 PasswordUtilTest（校验预置摘要与算法一致）
```

---

## 十一、任务书条款对照

逐章（版本调整 / 技术约束 / 功能需求 / 数据库 / 课时 / 验收与评分 / 拓展与自查 / 教师建议 / 评分登记表）的落实情况与自评，见 **[docs/任务书条款对照与自评.md](docs/任务书条款对照与自评.md)**。

---

## 十二、本机实跑验证记录

环境：**MySQL 9.5.0**（`E://Program Files\MySQL\MySQL Server 9.5`，3306）、**Tomcat 9.0.85**（`E://apache-tomcat-9.0.85`）、**JDK 17**。

已完成：

1. 执行 `sql/schema.sql` + `sql/data.sql`，库 `ssm_file_db` 建好，`plaintext_hits = 0`；
2. `mvn clean package` → `target/doc-center.war`，复制到 `webapps/`，JDK 17 启动；
3. 用 curl 模拟浏览器把核心流程全跑了一遍，实际结果：

| 检查项 | 实际操作 | 实际结果 |
|---|---|---|
| ① 链路打通 | 登录 `zhangsan` → 一次上传 3 个文件（PDF / PNG / ZIP） | 分别落到 `upload/zhangsan/2026/11/document|image|archive/<uuid>.ext`；`file_info` 3 条记录，原始名/UUID 落盘名/相对路径/扩展名/字节数/content_type/uploader_id/status/md5 均齐全；列表显示「成功上传 3 个文件」 |
| ② 拦截生效 | 未登录 GET `/file/upload` | `302 → /login?redirect=%2Ffile%2Fupload`；`/static/css/style.css` 仍 200 |
| ③ 中文不乱码 | 下载该文件 | `Content-Disposition: attachment; filename="____-__.pdf"; filename*=UTF-8''%E7%BB%93%E4%B8%9A…`，内容与原文件字节一致 |
| ④ 越权被拒 | `lisi` 登录后访问 `/file/download?id=1` | 列表 0 条命中，下载 `403 无权访问：该文件不属于当前登录账号` |

附加验证（同为实际请求）：

- 冻结 → 列表状态「已冻结」、下载 `403 该文件已被上传人冻结下载`；解冻后恢复 200；
- 上传 11MB PDF → `413` + 友好提示页「文件超过大小限制 10 MB」；
- 上传 `virus.exe` → 被拒：「不支持的文件类型（.exe），仅允许 pdf,jpg,png,doc,docx,zip」；
- 一次上传 2 个文件 → 分别落到 `image/` 与 `archive/` 目录，列表计数正确；
- 逻辑删除 → 列表消失、下载 `404`，磁盘文件仍在；
- 每次下载：`file_info.download_count` +1、`last_download_time` 刷新、`download_log` 增一行，`/file/logs` 页面可见。

> 当前库里保留了 3 条演示数据（需求说明书 / 流程示意图 / 归档材料）。要重置：
> `mysql -uroot -p < sql/schema.sql && mysql -uroot -p < sql/data.sql`。

停止 / 启动 Tomcat（本机验证时是用命令行起的，也可以直接双击脚本）：

```bat
E://apache-tomcat-9.0.85//bin//shutdown.bat
E://apache-tomcat-9.0.85//bin//startup.bat
```
