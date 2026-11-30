# 在 IDEA 中运行本项目

> 适用：本机已装 **Tomcat 9.0.85**（`E:\apache-tomcat-9.0.85`）、**JDK 17**、**MySQL 9.5**（3306 已启动）。
> **本机现状（已完成，可直接跑）**：库 `ssm_file_db` 已建好并导入 3 个测试账号；`jdbc.properties` 的 `jdbc.password` 已填；
> 上传目录 `E:/projects/doc-center/upload`（工程内，与任务书「磁盘 upload/日期/ 目录」口径一致）；war 已部署在 `E:/apache-tomcat-9.0.85/webapps/`，访问 <http://localhost:8080/doc-center/>
> （未启动时双击 `bin/startup.bat`，停止用 `bin/shutdown.bat`）。
> 注意：`E:\apache-tomcat-10.1.52` 是 Jakarta 版本，**不能用**（它没有 `javax.servlet`，本项目会报 `ClassNotFoundException`）。

## 一、准备数据库（只需一次）

用任意客户端（Navicat / IDEA Database / MySQL Workbench）以 `root` 连接本机 3306，依次执行：

```
sql/schema.sql      -- 建库 ssm_file_db + 三张表
sql/data.sql        -- 三个测试账号（口令都是 123456）
```

`data.sql` 末尾有一条自检查询 `plaintext_hits`，结果必须是 **0**（证明库里没有明文口令）。

然后改 `src/main/resources/jdbc.properties`：

```properties
jdbc.username=root
jdbc.password=你的 root 密码
```

> MySQL 9.x 也兼容本工程（连接串已带 `allowPublicKeyRetrieval=true`，认证走 caching_sha2）。

## 二、IDEA 配置 Tomcat 9（Ultimate 版）

1. `File → Project Structure → Modules`：确认 **Module SDK = 17**（Language level 8 即可，pom 已按 1.8 编译）。
2. `Run → Edit Configurations → + → Tomcat Server → Local`：
   - **Application server**：`E:\apache-tomcat-9.0.85`
   - **JRE**：`17`
   - **HTTP port**：`8080`
   - `Deployment` 页签 → `+` → `Artifact` → 选 **`doc-center:war exploded`**
   - 下方 **Application context** 填 `/doc-center`
3. 直接 Run。访问 <http://localhost:8080/doc-center/>

如果 IDEA 是 Community 版（没有 Tomcat Server），两种替代方案：

- **Smart Tomcat 插件**：`Settings → Plugins` 搜 Smart Tomcat，配置 Tomcat 9 目录 + context path `/doc-center` + 模块；
- **命令行打 war**：`mvn clean package` → 把 `target/doc-center.war` 复制到 `E:\apache-tomcat-9.0.85\webapps\` → 双击 `bin\startup.bat`。

## 三、跑起来后先做这 4 步自检

| 步骤 | 预期 |
|---|---|
| 访问 `/doc-center/` | 自动跳到登录页（拦截器生效） |
| `zhangsan / 123456` 登录 | 进入「我的提交」，页面有样式（说明 `/static/**` 被放行） |
| 上传一个 PDF | 磁盘 `<上传根目录>/zhangsan/2026/11/document/<uuid>.pdf` 出现文件；列表多一行 |
| 点「下载」 | 保存下来的文件名是中文原名，不乱码 |

再退出，用 `lisi / 123456` 登录：看不到张三的文件；手工拼 URL `/doc-center/file/download?id=1` 会得到「无权访问」。

## 四、常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| 启动报 `ClassNotFoundException: javax.servlet.Filter` | 用了 Tomcat 10+ | 换 `E:\apache-tomcat-9.0.85` |
| 页面 500：`Access denied for user 'root'@'localhost'` | jdbc.properties 口令不对 | 改 `jdbc.password` 后重启 |
| 上传后磁盘没文件 | `upload.base.path` 目录无写权限 | 默认指向工程内 `upload/`；如换目录，改成可写路径即可，程序会自动建目录 |
| 中文乱码 | Tomcat 启动参数编码 | IDEA 的 VM options 加 `-Dfile.encoding=UTF-8`；Tomcat 的 `conf/server.xml` Connector 加 `URIEncoding="UTF-8"` |
| JSP 报 `Unable to compile class for JSP` | Tomcat 用了 JDK 25 跑 JSP 编译 | 把 Tomcat 运行 JDK 调整为 17 |
