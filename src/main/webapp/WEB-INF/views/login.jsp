<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>登录 - 资料上传下载系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261207">
</head>
<body>
<div class="login-wrap">
    <div class="login-card">
        <div class="login-brand">
            <span class="logo">档</span>
            <div>
                <h1>资料上传下载系统</h1>
                <div class="login-sub">登录后上传、管理并下载你的资料</div>
            </div>
        </div>

        <%-- 登录失败提示：由 Controller 放入 errorMsg，避免「账号不存在 / 密码错误」的差异泄露 --%>
        <c:if test="${not empty errorMsg}">
            <div class="alert alert-error"><c:out value="${errorMsg}"/></div>
        </c:if>
        <c:if test="${not empty msg}">
            <div class="alert alert-success"><c:out value="${msg}"/></div>
        </c:if>

        <form method="post" action="${ctx}/login" autocomplete="off">
            <%-- 被拦截器带过来的原始访问地址，登录成功后跳回 --%>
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

            <button class="btn btn-primary" type="submit">登 录</button>
        </form>

        <div class="login-foot">
            请使用已分配的账号登录。忘记密码或需要开通账号，请联系系统管理员。
        </div>
    </div>
</div>
</body>
</html>
