<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>注册账号 - 企业 CMS</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261208">
</head>
<body>
<div class="login-wrap">
    <div class="login-card">
        <div class="login-brand">
            <span class="logo">C</span>
            <div>
                <h1>注册账号</h1>
                <div class="login-sub">注册后可浏览前台，后台权限由管理员分配</div>
            </div>
        </div>

        <c:if test="${not empty errorMsg}">
            <div class="alert alert-error"><c:out value="${errorMsg}"/></div>
        </c:if>

        <form method="post" action="${ctx}/register" autocomplete="off">
            <div class="field">
                <label for="username">账号</label>
                <input class="input" type="text" id="username" name="username"
                       value="<c:out value='${username}'/>"
                       placeholder="3-20 位字母、数字或下划线" required autofocus
                       pattern="[A-Za-z0-9_]{3,20}">
            </div>

            <div class="field">
                <label for="realName">姓名 / 昵称</label>
                <input class="input" type="text" id="realName" name="realName"
                       value="<c:out value='${realName}'/>" placeholder="可选">
            </div>

            <div class="field">
                <label for="password">密码</label>
                <input class="input" type="password" id="password" name="password"
                       placeholder="6-32 位" required minlength="6" maxlength="32">
            </div>

            <div class="field">
                <label for="confirmPassword">确认密码</label>
                <input class="input" type="password" id="confirmPassword" name="confirmPassword"
                       placeholder="再输一次" required minlength="6" maxlength="32">
            </div>

            <button class="btn btn-primary" type="submit">注 册</button>
        </form>

        <div class="login-foot">
            注册后的角色是<strong>读者</strong>（只能浏览前台）。<br>
            已有账号？<a href="${ctx}/admin/login">去登录</a> · <a href="${ctx}/">返回前台首页</a>
        </div>
    </div>
</div>
</body>
</html>
