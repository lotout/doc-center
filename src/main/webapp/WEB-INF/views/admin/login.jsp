<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>后台登录 - 企业 CMS</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261208">
</head>
<body>
<div class="login-wrap">
    <div class="login-card">
        <div class="login-brand">
            <span class="logo">C</span>
            <div>
                <h1>企业 CMS 后台</h1>
                <div class="login-sub">栏目 · 文章 · 附件管理</div>
            </div>
        </div>

        <%-- 登录失败提示由 Controller 放入 errorMsg，不区分「账号不存在 / 密码错误」 --%>
        <c:if test="${not empty errorMsg}">
            <div class="alert alert-error"><c:out value="${errorMsg}"/></div>
        </c:if>
        <c:if test="${not empty msg}">
            <div class="alert alert-success"><c:out value="${msg}"/></div>
        </c:if>

        <form method="post" action="${ctx}/admin/login" autocomplete="off">
            <input type="hidden" name="redirect" value="<c:out value='${redirect}'/>">

            <div class="field">
                <label for="username">账号</label>
                <input class="input" type="text" id="username" name="username"
                       value="<c:out value='${username}'/>" placeholder="请输入登录账号" required autofocus>
            </div>

            <div class="field">
                <label for="password">密码</label>
                <input class="input" type="password" id="password" name="password"
                       placeholder="请输入登录密码" required>
            </div>

            <button class="btn btn-primary" type="submit">登 录后台</button>
        </form>

        <div class="login-foot">
            演示账号（口令均为 123456）：<br>
            <strong>admin</strong> 管理员 · <strong>editor</strong> 编辑 · <strong>reader</strong> 读者（无后台权限）<br>
            没有账号？<a href="${ctx}/register">注册一个</a> · <a href="${ctx}/">← 返回前台首页</a>
        </div>
    </div>
</div>
</body>
</html>
