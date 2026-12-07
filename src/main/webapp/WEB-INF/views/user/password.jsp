<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>修改密码 - 资料上传下载系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261207">
</head>
<body>

<div class="topbar">
    <div class="brand">
        <span class="logo">档</span>
        <span>资料上传下载系统</span>
    </div>
    <div class="userbox">
        <span>当前用户：<strong><c:out value="${sessionScope.loginUser.displayName}"/></strong></span>
        <a class="btn btn-sm" href="${ctx}/file/list">返回列表</a>
        <a class="btn btn-sm" href="${ctx}/logout">退出</a>
    </div>
</div>

<div class="container">
    <div class="card" style="max-width:520px;margin:0 auto">
        <div class="card-head">
            <div>
                <h2>修改密码</h2>
                <div class="sub">修改成功后立即生效，下次登录请使用新密码</div>
            </div>
        </div>

        <c:if test="${not empty errorMsg}">
            <div class="alert alert-error"><c:out value="${errorMsg}"/></div>
        </c:if>

        <form method="post" action="${ctx}/user/password" autocomplete="off">
            <div class="field">
                <label for="oldPassword">原密码</label>
                <input class="input" type="password" id="oldPassword" name="oldPassword" required>
            </div>
            <div class="field">
                <label for="newPassword">新密码</label>
                <input class="input" type="password" id="newPassword" name="newPassword"
                       minlength="6" maxlength="32" required>
                <div class="hint">6~32 位；建议字母与数字组合</div>
            </div>
            <div class="field">
                <label for="confirmPassword">确认新密码</label>
                <input class="input" type="password" id="confirmPassword" name="confirmPassword"
                       minlength="6" maxlength="32" required>
            </div>
            <div class="form-actions">
                <button class="btn btn-primary" type="submit">确认修改</button>
                <a class="btn" href="${ctx}/file/list">取消</a>
            </div>
        </form>
    </div>
</div>

</body>
</html>
