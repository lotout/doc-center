<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="文章管理" scope="request"/>
<c:set var="menu" value="article" scope="request"/>
<jsp:include page="../common/admin-header.jsp"/>

<div class="page-head">
    <div>
        <h1>文章管理</h1>
        <div class="sub">
            共 <strong>${pageResult.total}</strong> 篇（第 ${pageResult.page} / ${pageResult.totalPages} 页）。
            <c:choose>
                <c:when test="${sessionScope.loginUser.admin}">管理员可见全部文章。</c:when>
                <c:otherwise>你只能看到并操作自己创建的文章。</c:otherwise>
            </c:choose>
        </div>
    </div>
    <a class="btn btn-primary" href="${ctx}/admin/article/edit">+ 写文章</a>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/admin/article/list">
        <select class="input select" name="categoryId" style="width:170px">
            <option value="">全部栏目</option>
            <c:forEach var="c" items="${categories}">
                <option value="${c.id}" ${categoryId == c.id ? 'selected' : ''}>
                    <c:if test="${c.parentId != 0}">&nbsp;&nbsp;└ </c:if><c:out value="${c.name}"/>
                </option>
            </c:forEach>
        </select>

        <select class="input select" name="status" style="width:130px">
            <option value="">全部状态</option>
            <option value="1" ${status == 1 ? 'selected' : ''}>草稿</option>
            <option value="2" ${status == 2 ? 'selected' : ''}>已发布</option>
            <option value="3" ${status == 3 ? 'selected' : ''}>已下架</option>
            <option value="4" ${status == 4 ? 'selected' : ''}>待审核</option>
        </select>

        <input class="input search" type="text" name="keyword"
               value="<c:out value='${keyword}'/>" placeholder="按标题搜索…">

        <button class="btn btn-primary" type="submit">筛选</button>
        <c:if test="${not empty keyword or not empty status or not empty categoryId}">
            <a class="btn" href="${ctx}/admin/article/list">重置</a>
        </c:if>
    </form>

    <c:choose>
        <c:when test="${empty articles}">
            <div class="empty">
                <div class="empty-badge"></div>
                <c:choose>
                    <c:when test="${not empty keyword or not empty status or not empty categoryId}">
                        <p>没有符合条件的文章</p>
                        <a class="btn" href="${ctx}/admin/article/list">清除筛选条件</a>
                    </c:when>
                    <c:otherwise>
                        <p>还没有文章</p>
                        <a class="btn btn-primary" href="${ctx}/admin/article/edit">写第一篇</a>
                    </c:otherwise>
                </c:choose>
            </div>
        </c:when>
        <c:otherwise>
            <c:url var="listBase" value="/admin/article/list">
                <c:param name="keyword" value="${keyword}"/>
                <c:param name="categoryId" value="${categoryId}"/>
                <c:param name="status" value="${status}"/>
            </c:url>
            <%-- 排序：点表头切换升/降序，字段走白名单键（ArticleQuery#SORT_COLUMNS），
                 前端传什么都拼不出任意列名 --%>
            <div class="sort-bar">
                <span class="muted">排序：</span>
                <a class="chip ${sortField == 'updateTime' ? 'chip-on' : ''}"
                   href="${listBase}&sortField=updateTime&sortOrder=${sortField == 'updateTime' && sortOrder == 'desc' ? 'asc' : 'desc'}">
                    最后更新${sortField == 'updateTime' ? (sortOrder == 'asc' ? ' ↑' : ' ↓') : ''}
                </a>
                <a class="chip ${sortField == 'createTime' ? 'chip-on' : ''}"
                   href="${listBase}&sortField=createTime&sortOrder=${sortField == 'createTime' && sortOrder == 'desc' ? 'asc' : 'desc'}">
                    创建时间${sortField == 'createTime' ? (sortOrder == 'asc' ? ' ↑' : ' ↓') : ''}
                </a>
                <a class="chip ${sortField == 'viewCount' ? 'chip-on' : ''}"
                   href="${listBase}&sortField=viewCount&sortOrder=${sortField == 'viewCount' && sortOrder == 'desc' ? 'asc' : 'desc'}">
                    浏览量${sortField == 'viewCount' ? (sortOrder == 'asc' ? ' ↑' : ' ↓') : ''}
                </a>
                <a class="chip ${sortField == 'title' ? 'chip-on' : ''}"
                   href="${listBase}&sortField=title&sortOrder=${sortField == 'title' && sortOrder == 'asc' ? 'desc' : 'asc'}">
                    标题${sortField == 'title' ? (sortOrder == 'asc' ? ' ↑' : ' ↓') : ''}
                </a>
            </div>

            <%-- 批量操作：勾选行 → 在这里统一提交。表单包在表格外面，
                 靠每个 checkbox 的 form="batchForm" 关联，避免 table/form 嵌套导致渲染错乱 --%>
            <form id="batchForm" class="sort-bar" method="post" action="${ctx}/admin/article/submit"
                  onsubmit="return ArticleBatch.check(this)">
                <span class="muted">已选 <strong id="checkedCount">0</strong> 篇，批量：</span>
                <button class="btn btn-sm" type="submit"
                        formaction="${ctx}/admin/article/submit">提交审核</button>
                <c:if test="${sessionScope.loginPermissions.contains('article:audit')}">
                    <button class="btn btn-sm btn-primary" type="submit"
                            formaction="${ctx}/admin/article/publish">审核通过</button>
                    <button class="btn btn-sm" type="submit"
                            formaction="${ctx}/admin/article/reject">退回草稿</button>
                </c:if>
                <c:if test="${sessionScope.loginPermissions.contains('article:publish')}">
                    <button class="btn btn-sm" type="submit"
                            formaction="${ctx}/admin/article/offline">批量下架</button>
                </c:if>
                <button class="btn btn-sm danger" type="submit"
                        formaction="${ctx}/admin/article/delete"
                        onclick="return confirm('确认删除所选文章？删除后不再出现在任何列表。')">批量删除</button>
            </form>

            <div class="table-wrap">
                <table class="table" style="min-width:880px">
                    <thead>
                    <tr>
                        <th style="width:36px"><input type="checkbox" id="checkAll" title="全选本页"></th>
                        <th style="width:38%">标题</th>
                        <th style="width:12%">栏目</th>
                        <th style="width:10%">状态</th>
                        <th style="width:11%">作者</th>
                        <th style="width:7%">浏览</th>
                        <th style="width:12%">最后更新</th>
                        <th style="width:20%">操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="a" items="${articles}">
                        <tr>
                            <td><input class="row-check" type="checkbox" name="ids" form="batchForm" value="${a.id}"></td>
                            <td class="col-title">
                                <a class="name" href="${ctx}/admin/article/edit?id=${a.id}">
                                    <c:out value="${a.title}"/>
                                </a>
                                <div class="mono">
                                    <c:if test="${not empty a.publishTime}">
                                        发布于 <fmt:formatDate value="${a.publishTime}" pattern="yyyy-MM-dd HH:mm"/>
                                    </c:if>
                                </div>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty a.categoryName}"><c:out value="${a.categoryName}"/></c:when>
                                    <c:otherwise><span class="muted">未分类</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td><span class="badge ${a.statusClass}"><c:out value="${a.statusText}"/></span></td>
                            <td><c:out value="${a.authorName}"/></td>
                            <td>${a.viewCount}</td>
                            <td class="muted"><fmt:formatDate value="${a.updateTime}" pattern="MM-dd HH:mm"/></td>
                            <td>
                                <div class="actions">
                                    <a class="btn btn-sm" href="${ctx}/admin/article/edit?id=${a.id}">编辑</a>

                                    <c:choose>
                                        <%-- 已发布：可以看前台、可以下架 --%>
                                        <c:when test="${a.status == 2}">
                                            <a class="btn btn-sm" href="${ctx}/detail/${a.id}" target="_blank" rel="noopener">前台</a>
                                            <form method="post" action="${ctx}/admin/article/offline"
                                                  data-confirm="下架后《${fn:escapeXml(a.title)}》在前后台都不可见，确认下架？">
                                                <input type="hidden" name="id" value="${a.id}">
                                                <button class="btn btn-sm" type="submit">下架</button>
                                            </form>
                                        </c:when>

                                        <%-- 待审核：只有审核权的人能放行或退回 --%>
                                        <c:when test="${a.status == 4}">
                                            <c:if test="${sessionScope.loginPermissions.contains('article:audit')}">
                                                <form method="post" action="${ctx}/admin/article/publish">
                                                    <input type="hidden" name="id" value="${a.id}">
                                                    <button class="btn btn-sm btn-primary" type="submit">通过</button>
                                                </form>
                                                <form method="post" action="${ctx}/admin/article/reject">
                                                    <input type="hidden" name="id" value="${a.id}">
                                                    <button class="btn btn-sm" type="submit">退回</button>
                                                </form>
                                            </c:if>
                                            <c:if test="${not sessionScope.loginPermissions.contains('article:audit')}">
                                                <span class="muted">等管理员审核</span>
                                            </c:if>
                                        </c:when>

                                        <%-- 草稿 / 已下架：有审核权直接发，否则提交审核 --%>
                                        <c:otherwise>
                                            <c:choose>
                                                <c:when test="${sessionScope.loginPermissions.contains('article:audit')}">
                                                    <form method="post" action="${ctx}/admin/article/publish">
                                                        <input type="hidden" name="id" value="${a.id}">
                                                        <button class="btn btn-sm" type="submit">发布</button>
                                                    </form>
                                                </c:when>
                                                <c:otherwise>
                                                    <form method="post" action="${ctx}/admin/article/submit">
                                                        <input type="hidden" name="id" value="${a.id}">
                                                        <button class="btn btn-sm" type="submit">提交审核</button>
                                                    </form>
                                                </c:otherwise>
                                            </c:choose>
                                        </c:otherwise>
                                    </c:choose>

                                    <form method="post" action="${ctx}/admin/article/delete"
                                          data-confirm="确认删除《${fn:escapeXml(a.title)}》？删除后不再出现在任何列表。">
                                        <input type="hidden" name="id" value="${a.id}">
                                        <button class="btn-link danger" type="submit">删除</button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>

            <%-- 分页：筛选条件随页码一起带上，翻页不丢条件 --%>
            <div class="pager">
                <span class="muted">共 ${pageResult.total} 条，第 ${pageResult.page} / ${pageResult.totalPages} 页</span>
                <div class="pager-btns">
                    <c:url var="prevUrl" value="/admin/article/list">
                        <c:param name="page" value="${pageResult.page - 1}"/>
                        <c:if test="${not empty categoryId}"><c:param name="categoryId" value="${categoryId}"/></c:if>
                        <c:if test="${not empty status}"><c:param name="status" value="${status}"/></c:if>
                        <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                        <c:if test="${not empty sortField}"><c:param name="sortField" value="${sortField}"/></c:if>
                        <c:if test="${not empty sortOrder}"><c:param name="sortOrder" value="${sortOrder}"/></c:if>
                    </c:url>
                    <c:url var="nextUrl" value="/admin/article/list">
                        <c:param name="page" value="${pageResult.page + 1}"/>
                        <c:if test="${not empty categoryId}"><c:param name="categoryId" value="${categoryId}"/></c:if>
                        <c:if test="${not empty status}"><c:param name="status" value="${status}"/></c:if>
                        <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                        <c:if test="${not empty sortField}"><c:param name="sortField" value="${sortField}"/></c:if>
                        <c:if test="${not empty sortOrder}"><c:param name="sortOrder" value="${sortOrder}"/></c:if>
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

<script>
    // 批量选择：全选、计数、提交前校验。逻辑很薄，没必要单独开文件。
    var ArticleBatch = {
        boxes: function () {
            return Array.prototype.slice.call(document.querySelectorAll('.row-check'));
        },
        update: function () {
            var checked = this.boxes().filter(function (b) { return b.checked; }).length;
            var label = document.getElementById('checkedCount');
            if (label) { label.textContent = checked; }
            var all = document.getElementById('checkAll');
            if (all) { all.checked = checked > 0 && checked === this.boxes().length; }
        },
        check: function () {
            if (!this.boxes().some(function (b) { return b.checked; })) {
                alert('请先勾选要操作的文章');
                return false;
            }
            return true;
        }
    };

    document.getElementById('checkAll').addEventListener('change', function () {
        var on = this.checked;
        ArticleBatch.boxes().forEach(function (b) { b.checked = on; });
        ArticleBatch.update();
    });

    document.addEventListener('change', function (e) {
        if (e.target && e.target.classList.contains('row-check')) {
            ArticleBatch.update();
        }
    });
</script>

<jsp:include page="../common/admin-footer.jsp"/>
