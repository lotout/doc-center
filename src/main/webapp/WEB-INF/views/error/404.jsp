<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>页面不存在 - 资料上传下载系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261207">
</head>
<body>
<div class="container">
    <div class="card error-card">
        <div class="code">404</div>
        <h2>页面不存在</h2>
        <p>你访问的地址没有对应的功能，可能是链接写错了或页面已被移除。</p>
        <a class="btn btn-primary" href="${ctx}/file/list">返回我的提交</a>
        <a class="btn" href="${ctx}/login">登录页</a>
    </div>
</div>
</body>
</html>
