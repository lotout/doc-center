<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="仪表盘" scope="request"/>
<c:set var="menu" value="index" scope="request"/>
<jsp:include page="../common/admin-header.jsp"/>

<div class="page-head">
    <div>
        <h1>仪表盘</h1>
        <div class="sub">
            当前身份：<c:out value="${sessionScope.loginUser.roleText}"/>。
            <c:choose>
                <c:when test="${sessionScope.loginUser.admin}">你可以管理全部栏目与文章。</c:when>
                <c:otherwise>你的文章列表只显示本人创建的内容。</c:otherwise>
            </c:choose>
        </div>
    </div>
    <div class="actions">
        <a class="btn btn-primary" href="${ctx}/admin/article/edit">+ 写文章</a>
        <a class="btn" href="${ctx}/admin/category">栏目管理</a>
    </div>
</div>

<div class="stat-grid">
    <div class="stat">
        <div class="stat-label">文章总数</div>
        <strong>${articleTotal}</strong>
        <div class="hint">你可见：${myArticleTotal} 篇</div>
    </div>
    <div class="stat">
        <div class="stat-label">已发布</div>
        <strong>${publishedTotal}</strong>
        <div class="hint">前台可见</div>
    </div>
    <div class="stat">
        <div class="stat-label">草稿</div>
        <strong>${draftTotal}</strong>
        <div class="hint">前台不可见</div>
    </div>
    <div class="stat">
        <div class="stat-label">待审核</div>
        <strong>${pendingTotal}</strong>
        <c:if test="${sessionScope.loginPermissions.contains('article:audit') and pendingTotal > 0}">
            <a class="stat-link" href="${ctx}/admin/article/list?status=4">去审核 →</a>
        </c:if>
    </div>

    <div class="stat">
        <div class="stat-label">栏目</div>
        <strong>${categoryTotal}</strong>
        <div class="hint">含二级栏目</div>
    </div>
    <div class="stat">
        <div class="stat-label">附件</div>
        <strong>${attachmentTotal}</strong>
        <div class="hint">占用 ${attachmentSize}</div>
    </div>
</div>

<c:choose>
    <c:when test="${sessionScope.loginUser.admin}">
        <div class="card">
            <div class="card-head">
                <div>
                    <h2>最近操作</h2>
                    <div class="sub">由 AOP 切面自动记录，只追加不修改。</div>
                </div>
                <a class="btn btn-sm" href="${ctx}/admin/log">查看全部</a>
            </div>

            <c:choose>
                <c:when test="${empty recentLogs}">
                    <div class="empty">
                        <div class="empty-badge"></div>
                        <p>还没有操作记录，先去建一个栏目或写一篇文章。</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap">
                        <table class="table" style="min-width:600px">
                            <thead>
                            <tr>
                                <th style="width:150px">时间</th>
                                <th style="width:110px">操作人</th>
                                <th style="width:90px">模块</th>
                                <th style="width:90px">动作</th>
                                <th>明细</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="log" items="${recentLogs}">
                                <tr>
                                    <td class="muted"><fmt:formatDate value="${log.createTime}" pattern="MM-dd HH:mm:ss"/></td>
                                    <td><c:out value="${log.operator}"/></td>
                                    <td><c:out value="${log.module}"/></td>
                                    <td><c:out value="${log.action}"/></td>
                                    <td class="muted"><c:out value="${log.detail}"/></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </c:when>
    <c:otherwise>
        <div class="card">
            <div class="card-head">
                <div>
                    <h2>开始工作</h2>
                    <div class="sub">编辑角色可以新建文章，但只能修改自己创建的。</div>
                </div>
            </div>
            <div class="actions">
                <a class="btn btn-primary" href="${ctx}/admin/article/edit">写一篇新文章</a>
                <a class="btn" href="${ctx}/admin/article/list">我的文章</a>
                <a class="btn" href="${ctx}/admin/attachment">上传附件</a>
            </div>
            <div class="muted-note" style="margin-top:16px">
                操作日志只对管理员开放。你的发布、下架动作同样会被记录，可以在管理员那里追溯。
            </div>
        </div>
    </c:otherwise>
</c:choose>

<jsp:include page="../common/admin-footer.jsp"/>
