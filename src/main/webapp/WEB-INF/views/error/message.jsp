<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="false" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>操作未完成 - 资料上传下载系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261207">
</head>
<body>
<div class="container">
    <div class="card error-card">
        <div class="code">
            <c:choose>
                <c:when test="${code == 403}">403</c:when>
                <c:when test="${code == 404}">404</c:when>
                <c:when test="${code == 401}">401</c:when>
                <c:otherwise>提示</c:otherwise>
            </c:choose>
        </div>
        <h2>
            <c:choose>
                <c:when test="${code == 403}">无权访问</c:when>
                <c:when test="${code == 404}">文件不存在</c:when>
                <c:when test="${code == 401}">请先登录</c:when>
                <c:otherwise>操作未能完成</c:otherwise>
            </c:choose>
        </h2>
        <%-- 只展示业务层给出的可读原因，绝不输出异常堆栈 --%>
        <p><c:out value="${message}"/></p>
        <a class="btn btn-primary" href="${backUrl}">返回我的资料</a>
        <a class="btn" href="${ctx}/login">重新登录</a>
    </div>
</div>
</body>
</html>
