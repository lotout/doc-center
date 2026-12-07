<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="false" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>无权访问 - 企业 CMS</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261208">
</head>
<body>
<div class="container">
    <div class="card error-card">
        <div class="code">403</div>
        <h2>无权访问</h2>
        <%-- 拦截器通过 sendError 带过来的原因，取容器属性；没有就给一句通用说明 --%>
        <p>
            <c:choose>
                <c:when test="${not empty errorMessage}"><c:out value="${errorMessage}"/></c:when>
                <c:otherwise>当前账号的权限不足以访问该功能。</c:otherwise>
            </c:choose>
        </p>
        <p class="muted" style="font-size:13px">
            读者账号只能浏览前台；编辑可管栏目与本人文章；日志与账号管理仅管理员可用。
        </p>
        <a class="btn btn-primary" href="${ctx}/">返回前台首页</a>
        <a class="btn" href="${ctx}/admin/index">回到仪表盘</a>
        <a class="btn" href="${ctx}/admin/logout">换个账号登录</a>
    </div>
</div>
</body>
</html>
