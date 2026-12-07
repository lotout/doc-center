<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>上传材料 - 资料上传下载系统</title>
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
        <a class="btn btn-sm" href="${ctx}/user/password">修改密码</a>
        <a class="btn btn-sm" href="${ctx}/logout">退出</a>
    </div>
</div>

<div class="container">
    <div class="card">
        <div class="card-head">
            <div>
                <h2>上传资料</h2>
                <div class="sub">
                    支持一次选择多个文件；单文件不超过 <strong>${maxSizeText}</strong>，
                    支持类型：<span class="mono">${allowedExt}</span>
                </div>
            </div>
        </div>

        <c:if test="${not empty errorMsg}">
            <div class="alert alert-error"><c:out value="${errorMsg}"/></div>
        </c:if>

        <%--
            上传表单三要素：
            1. method=post
            2. enctype=multipart/form-data（少了它 MultipartFile 永远是 null）
            3. name=files 必须与 Controller 的 @RequestParam("files") 一致
        --%>
        <form id="uploadForm" method="post" action="${ctx}/file/upload"
              enctype="multipart/form-data"
              data-max-size="${maxSizeBytes}"
              data-allowed-ext="${allowedExt}">

            <div class="dropzone" id="dropzone">
                <div class="dz-icon">↑</div>
                <div class="big">点击选择文件，或把文件拖到这里</div>
                <div>文件将按类型与日期自动归档保存</div>
                <input type="file" id="fileInput" name="files" multiple style="display:none">
            </div>

            <ul class="selected-list" id="selectedList">
                <li class="muted">未选择文件</li>
            </ul>

            <div class="form-actions">
                <button class="btn btn-primary" type="submit">开始上传</button>
                <a class="btn" href="${ctx}/file/list">取消</a>
            </div>
        </form>
    </div>

    <div class="card">
        <div class="card-head" style="margin-bottom:8px">
            <h2 style="font-size:15px">上传须知</h2>
        </div>
        <ul class="muted upload-tips">
            <li>单个文件不超过 ${maxSizeText}；</li>
            <li>支持 <span class="mono">${allowedExt}</span> 类型的文件；</li>
            <li>可以一次选择多个文件，逐个上传互不影响；</li>
            <li>内容相同的文件不会重复保存；</li>
            <li>上传后可在“我的资料”中下载、冻结或删除。</li>
        </ul>
    </div>
</div>

<script src="${ctx}/static/js/app.js?v=20261207"></script>
</body>
</html>
