<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="操作日志" scope="request"/>
<c:set var="menu" value="log" scope="request"/>
<jsp:include page="../common/admin-header.jsp"/>

<div class="page-head">
    <div>
        <h1>操作日志</h1>
        <div class="sub">
            共 ${pageResult.total} 条。日志由 AOP 切面在方法正常返回后写入，只追加不修改。
        </div>
    </div>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/admin/log">
        <select class="input select" name="module" style="width:140px">
            <option value="">全部模块</option>
            <option value="文章" ${module == '文章' ? 'selected' : ''}>文章</option>
            <option value="栏目" ${module == '栏目' ? 'selected' : ''}>栏目</option>
            <option value="附件" ${module == '附件' ? 'selected' : ''}>附件</option>
        </select>
        <input class="input search" type="text" name="keyword"
               value="<c:out value='${keyword}'/>" placeholder="按操作人或明细搜索…">
        <button class="btn btn-primary" type="submit">筛选</button>
        <c:if test="${not empty module or not empty keyword}">
            <a class="btn" href="${ctx}/admin/log">重置</a>
        </c:if>
    </form>

    <c:choose>
        <c:when test="${empty logs}">
            <div class="empty">
                <div class="empty-badge"></div>
                <p>暂无日志记录。</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table class="table" style="min-width:820px">
                    <thead>
                    <tr>
                        <th style="width:150px">时间</th>
                        <th style="width:110px">操作人</th>
                        <th style="width:80px">模块</th>
                        <th style="width:90px">动作</th>
                        <th style="width:80px">对象 ID</th>
                        <th>明细</th>
                        <th style="width:120px">来源 IP</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="log" items="${logs}">
                        <tr>
                            <td class="muted"><fmt:formatDate value="${log.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></td>
                            <td><c:out value="${log.operator}"/></td>
                            <td><c:out value="${log.module}"/></td>
                            <td><c:out value="${log.action}"/></td>
                            <td class="mono">
                                <c:choose>
                                    <c:when test="${not empty log.targetId}">${log.targetId}</c:when>
                                    <c:otherwise>—</c:otherwise>
                                </c:choose>
                            </td>
                            <td class="muted"><c:out value="${log.detail}"/></td>
                            <td class="mono"><c:out value="${log.ip}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>

            <div class="pager">
                <span class="muted">共 ${pageResult.total} 条，第 ${pageResult.page} / ${pageResult.totalPages} 页</span>
                <div class="pager-btns">
                    <c:url var="prevUrl" value="/admin/log">
                        <c:param name="page" value="${pageResult.page - 1}"/>
                        <c:if test="${not empty module}"><c:param name="module" value="${module}"/></c:if>
                        <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                    </c:url>
                    <c:url var="nextUrl" value="/admin/log">
                        <c:param name="page" value="${pageResult.page + 1}"/>
                        <c:if test="${not empty module}"><c:param name="module" value="${module}"/></c:if>
                        <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                    </c:url>
                    <a class="btn btn-sm ${pageResult.hasPrev ? '' : 'disabled'}"
                       href="${pageResult.hasPrev ? prevUrl : '#'}">上一页</a>
                    <a class="btn btn-sm ${pageResult.hasNext ? '' : 'disabled'}"
                       href="${pageResult.hasNext ? nextUrl : '#'}">下一页</a>
                </div>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<jsp:include page="../common/admin-footer.jsp"/>
