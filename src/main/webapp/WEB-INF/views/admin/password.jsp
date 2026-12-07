<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="修改密码" scope="request"/>
<c:set var="menu" value="password" scope="request"/>
<jsp:include page="../common/admin-header.jsp"/>

<div class="page-head">
    <div>
        <h1>修改密码</h1>
        <div class="sub">口令以 SHA-256(盐 + 明文) 存储，改密会同时更换盐，全库不存在明文口令。</div>
    </div>
</div>

<div class="card" style="max-width:520px">
    <form method="post" action="${ctx}/admin/password" autocomplete="off">
        <div class="field">
            <label for="oldPassword">原密码</label>
            <input class="input" type="password" id="oldPassword" name="oldPassword" required>
        </div>
        <div class="field">
            <label for="newPassword">新密码</label>
            <input class="input" type="password" id="newPassword" name="newPassword"
                   minlength="6" maxlength="32" required>
            <div class="hint">6–32 位，不能与原密码相同。</div>
        </div>
        <div class="field">
            <label for="confirmPassword">确认新密码</label>
            <input class="input" type="password" id="confirmPassword" name="confirmPassword"
                   minlength="6" maxlength="32" required>
        </div>
        <div class="form-actions">
            <button class="btn btn-primary" type="submit">保存新密码</button>
            <a class="btn" href="${ctx}/admin/index">取消</a>
        </div>
    </form>
</div>

<jsp:include page="../common/admin-footer.jsp"/>
