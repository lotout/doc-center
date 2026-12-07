# 在 IDEA 中运行本项目（CMS 版）

> 适用：本机已装 **Tomcat 9.0.85**（`E:\apache-tomcat-9.0.85`）、**JDK 17**、**MySQL 9.5**（3306 已启动）。
> **本机现状（已完成，可直接跑）**：库 `cms_db` 已建好，含 6 个账号、7 个栏目、8 篇文章；`jdbc.properties` 的 `jdbc.password` 已填；
> 上传目录 `E:/projects/doc-center/upload`（工程内）；war 已部署在 `E:/apache-tomcat-9.0.85/webapps/cms.war`。
>
> - 前台：<http://localhost:8080/cms/>
> - 后台：<http://localhost:8080/cms/admin/login>
>
> 未启动时双击 `start-server.cmd`（已锁定 JDK 17），停止用 `stop-server.cmd`。
> 注意：`E:\apache-tomcat-10.1.52` 是 Jakarta 版本，**不能用**（它没有 `javax.servlet`，本项目会报 `ClassNotFoundException`）。

## 一、准备数据库（只需一次）

```
sql/schema.sql       -- 旧库 ssm_file_db（CMS 迁移的数据来源）
sql/data.sql         -- 旧库的 3 个测试账号
sql/cms-schema.sql   -- 新建 cms_db，搬 sys_user / file_info，加 role / deleted / article_id
sql/cms-data.sql     -- CMS 账号、栏目、8 篇文章（5 发布 / 2 草稿 / 1 下架）
```

`cms-schema.sql` 里的 `ALTER` 不可重复执行；要重来先 `DROP DATABASE cms_db`。

然后改 `src/main/resources/jdbc.properties`：

```properties
jdbc.username=root
jdbc.password=你的 root 密码
```

> 连接串已指向 `cms_db`；MySQL 9.x 兼容（带 `allowPublicKeyRetrieval=true`，认证走 caching_sha2）。

## 二、IDEA 配置 Tomcat 9（Ultimate 版）

1. `File → Project Structure → Modules`：确认 **Module SDK = 17**（pom 已按 17 编译）。
2. `Run → Edit Configurations → + → Tomcat Server → Local`：
   - **Application server**：`E:\apache-tomcat-9.0.85`
   - **JRE**：`17`
   - **HTTP port**：`8080`
   - `Deployment` 页签 → `+` → `Artifact` → 选 **`cms:war exploded`**
   - 下方 **Application context** 填 `/cms`
3. 直接 Run，访问 <http://localhost:8080/cms/>

Community 版没有 Tomcat Server 时：

- **Smart Tomcat 插件**：配置 Tomcat 9 目录 + context path `/cms` + 模块；
- **命令行打 war**：`mvn clean package` → 把 `target/cms.war` 复制到 `E:\apache-tomcat-9.0.85\webapps\` → 双击 `start-server.cmd`。

> 换 context 路径时，`finalName` 与 IDEA 的 Application context 必须一致；
> 页面里统一用 `${pageContext.request.contextPath}`，没有硬编码 `/cms`。

## 三、跑起来先做这 5 步自检

| 步骤 | 预期 |
|---|---|
| 访问 `/cms/` | 前台首页，栏目导航 + 最新 4 篇 + 栏目速览（不跳登录页） |
| 访问 `/cms/admin/index` | 302 跳到 `/cms/admin/login?redirect=…` |
| `admin / 123456` 登录 | 进入仪表盘，页面有样式（说明 `/static/**` 被放行） |
| 写一篇草稿 → 打开发它的 `/cms/detail/{id}` | **404**；改成「已发布」保存后可见，刷新浏览量 +1 |
| 退出，`reader / 123456` 登录后访问 `/cms/admin/index` | **403**（前台依然能浏览） |

再试 `editor / 123456`：文章列表只有本人的 2 篇；手拼 `/cms/admin/article/edit?id=1`（admin 的文章）会得到「无权操作他人的文章」。

## 四、常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| 启动报 `ClassNotFoundException: javax.servlet.Filter` | 用了 Tomcat 10+ | 换 `E:\apache-tomcat-9.0.85` |
| 启动报 `NoClassDefFoundError: org/mybatis/logging/LoggerFactory` | 依赖里缺 `mybatis-spring` | pom 已显式声明；别把它删掉 |
| 所有 `baseMapper` 方法报 `Invalid bound statement` | 工厂类写成了 `org.mybatis.spring.SqlSessionFactoryBean` | 必须是 `MybatisSqlSessionFactoryBean` |
| 页面 500：`Access denied for user 'root'@'localhost'` | jdbc.properties 口令不对 | 改 `jdbc.password` 后重启 |
| 后台能打开但拦截器不生效 | `spring-mvc.xml` 多了 `<mvc:annotation-driven/>` | 删掉，只保留 `@EnableWebMvc` |
| 上传后磁盘没文件 | `upload.base.path` 目录无写权限 | 默认指向工程内 `upload/`，程序会自动建目录 |
| 中文乱码 | Tomcat 启动参数编码 | VM options 加 `-Dfile.encoding=UTF-8`；Connector 加 `URIEncoding="UTF-8"` |
| JSP 报 `Unable to compile class for JSP` | Tomcat 用 JDK 25 跑 JSP 编译 | 把 Tomcat 运行 JDK 调整为 17 |

## 五、回退到旧版演示

```bash
git checkout v1.1.1    # 文件中心版本，库仍是 ssm_file_db，访问 /doc-center/
git switch main
```

旧版的 `doc-center.war` 与本版的 `cms.war` 不要同时放在 `webapps/` 下，两个应用会各自占用一个上下文。
