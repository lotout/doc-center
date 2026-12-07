<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>文件过大 - 资料上传下载系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261207">
</head>
<body>
<div class="container">
    <div class="card error-card">
        <div class="code">413</div>
        <h2>文件超过大小限制</h2>
        <p>
            单个文件最大允许 <strong>10 MB</strong>，你提交的文件超出了该限制，服务端已拒绝接收。<br>
            请压缩后重新上传，或拆分文件分批提交。
        </p>
        <a class="btn btn-primary" href="${backUrl}">返回上传页</a>
        <a class="btn" href="${ctx}/file/list">回到列表</a>
    </div>
</div>
</body>
</html>
