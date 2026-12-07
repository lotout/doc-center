<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<jsp:include page="../common/portal-header.jsp"/>

<section class="hero">
    <h1>把企业资料，整理成可检索的内容</h1>
    <p>
        栏目负责归类，文章承载内容，附件跟着文章走。所有内容在后台录入并审核状态，
        前台只展示已发布的部分——草稿与下架的文章在任何地址上都不可见。
    </p>
    <div class="hero-meta">
        <span><strong>${publishedTotal}</strong>篇已发布文章</span>
        <span><strong>${categoryTotal}</strong>个栏目</span>
        <span>内容每日更新</span>
    </div>
</section>

<%-- ------------------------- 最新发布 ------------------------- --%>
<div class="section-head">
    <h2>最新发布</h2>
    <span class="more">默认按发布时间倒序</span>
</div>

<c:choose>
    <c:when test="${empty latest}">
        <div class="portal-empty">
            还没有已发布的文章。请到<a href="${ctx}/admin/login">后台</a>发布第一篇。
        </div>
    </c:when>
    <c:otherwise>
        <div class="card-grid">
            <c:forEach var="a" items="${latest}">
                <a class="article-card" href="${ctx}/detail/${a.id}">
                    <div class="thumb">
                        <c:choose>
                            <c:when test="${not empty a.coverPath}">
                                <img src="${ctx}${a.coverPath}" alt="<c:out value='${a.title}'/>" loading="lazy">
                            </c:when>
                            <c:otherwise>
                                <div class="noimg">暂无封面</div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                    <div class="body">
                        <h3><c:out value="${a.title}"/></h3>
                        <p class="desc"><c:out value="${a.displaySummary}"/></p>
                        <div class="meta">
                            <span><fmt:formatDate value="${a.publishTime}" pattern="yyyy-MM-dd"/></span>
                            <span>浏览 ${a.viewCount}</span>
                        </div>
                    </div>
                </a>
            </c:forEach>
        </div>
    </c:otherwise>
</c:choose>

<%-- ------------------------- 各栏目最新 ------------------------- --%>
<c:if test="${not empty byCategory and not empty nav}">
    <div class="section-head">
        <h2>栏目速览</h2>
        <span class="more">每个栏目最新 3 篇</span>
    </div>

    <div class="cat-blocks">
        <c:forEach var="c" items="${nav}">
            <c:set var="rows" value="${byCategory[c.id]}"/>
            <div class="cat-block">
                <h3>
                    <span><c:out value="${c.name}"/></span>
                    <a href="${ctx}/list/${c.code}">查看全部 →</a>
                </h3>
                <c:choose>
                    <c:when test="${empty rows}">
                        <div class="muted" style="font-size:13px">该栏目暂无已发布文章。</div>
                    </c:when>
                    <c:otherwise>
                        <ul>
                            <c:forEach var="a" items="${rows}">
                                <li>
                                    <a href="${ctx}/detail/${a.id}"><c:out value="${a.title}"/></a>
                                    <span><fmt:formatDate value="${a.publishTime}" pattern="MM-dd"/></span>
                                </li>
                            </c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
            </div>
        </c:forEach>
    </div>
</c:if>

<jsp:include page="../common/portal-footer.jsp"/>
