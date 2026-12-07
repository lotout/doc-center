<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="栏目管理" scope="request"/>
<c:set var="menu" value="category" scope="request"/>
<jsp:include page="../common/admin-header.jsp"/>

<div class="page-head">
    <div>
        <h1>栏目管理</h1>
        <div class="sub">两级树结构。栏目下还有文章时不允许删除，避免前台出现无归属的文章。</div>
    </div>
</div>

<div class="split">

    <%-- ------------------------- 左：栏目表格 ------------------------- --%>
    <div class="card">
        <div class="card-head">
            <div>
                <h2>栏目列表</h2>
                <div class="sub">共 ${fn:length(categories)} 个栏目，标识（code）用于前台 URL：/list/{code}</div>
            </div>
        </div>

        <c:choose>
            <c:when test="${empty categories}">
                <div class="empty">
                    <div class="empty-badge"></div>
                    <p>还没有栏目，先在右侧新增一个。</p>
                </div>
            </c:when>
            <c:otherwise>
                <div class="table-wrap">
                    <table class="table" style="min-width:640px">
                        <thead>
                        <tr>
                            <th style="width:38%">栏目名称</th>
                            <th style="width:16%">标识</th>
                            <th style="width:10%">排序</th>
                            <th style="width:10%">文章数</th>
                            <th style="width:10%">状态</th>
                            <th style="width:16%">操作</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="c" items="${categories}">
                            <tr>
                                <td>
                                    <c:if test="${c.parentId != 0}">
                                        <span class="tree-indent">└</span>
                                    </c:if>
                                    <strong><c:out value="${c.name}"/></strong>
                                    <c:if test="${c.parentId != 0}">
                                        <span class="muted" style="font-size:12px">
                                            （上级：<c:out value="${parentNames[c.parentId]}"/>）
                                        </span>
                                    </c:if>
                                </td>
                                <td class="mono"><c:out value="${c.code}"/></td>
                                <td>${c.sort}</td>
                                <td>
                                    <c:choose>
                                        <c:when test="${c.articleCount > 0}">
                                            <a href="${ctx}/admin/article/list?categoryId=${c.id}">${c.articleCount}</a>
                                        </c:when>
                                        <c:otherwise><span class="muted">0</span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td>
                                    <span class="badge ${c.status == 1 ? 'badge-ok' : 'badge-deleted'}">
                                        <c:out value="${c.statusText}"/>
                                    </span>
                                </td>
                                <td>
                                    <div class="actions">
                                        <a class="btn btn-sm" href="${ctx}/admin/category?id=${c.id}">编辑</a>
                                        <form method="post" action="${ctx}/admin/category/toggle">
                                            <input type="hidden" name="id" value="${c.id}">
                                            <button class="btn btn-sm" type="submit">
                                                <c:choose>
                                                    <c:when test="${c.status == 1}">停用</c:when>
                                                    <c:otherwise>启用</c:otherwise>
                                                </c:choose>
                                            </button>
                                        </form>
                                        <form method="post" action="${ctx}/admin/category/delete"
                                              data-confirm="确认删除栏目《${fn:escapeXml(c.name)}》？删除后不可恢复。">
                                            <input type="hidden" name="id" value="${c.id}">
                                            <button class="btn-link danger" type="submit">删除</button>
                                        </form>
                                    </div>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </div>

    <%-- ------------------------- 右：新增 / 编辑 ------------------------- --%>
    <div class="card">
        <div class="card-head">
            <div>
                <h2>${empty editing ? '新增栏目' : '编辑栏目'}</h2>
                <div class="sub">${empty editing ? '标识保存后建议不要再改，前台链接会失效。' : '修改后前台导航即时生效。'}</div>
            </div>
            <c:if test="${not empty editing}">
                <a class="btn btn-sm" href="${ctx}/admin/category">取消编辑</a>
            </c:if>
        </div>

        <form method="post" action="${ctx}/admin/category/save">
            <input type="hidden" name="id" value="${editing.id}">

            <div class="field">
                <label for="name">栏目名称</label>
                <input class="input" type="text" id="name" name="name" maxlength="50" required
                       value="<c:out value='${editing.name}'/>" placeholder="例如：公司动态">
            </div>

            <div class="field">
                <label for="code">栏目标识</label>
                <input class="input" type="text" id="code" name="code" maxlength="50" required
                       value="<c:out value='${editing.code}'/>" placeholder="例如：news">
                <div class="hint">小写字母 / 数字 / 下划线 / 短横线，前台地址为 /list/{标识}</div>
            </div>

            <div class="field">
                <label for="parentId">上级栏目</label>
                <select class="input" id="parentId" name="parentId">
                    <option value="0">无（作为一级栏目）</option>
                    <c:forEach var="root" items="${roots}">
                        <c:if test="${empty editing or root.id != editing.id}">
                            <option value="${root.id}"
                                    ${editing.parentId == root.id ? 'selected' : ''}>
                                <c:out value="${root.name}"/>
                            </option>
                        </c:if>
                    </c:forEach>
                </select>
                <div class="hint">只支持两级：二级栏目不能再有下级。</div>
            </div>

            <div class="form-grid">
                <div class="field">
                    <label for="sort">排序</label>
                    <input class="input" type="number" id="sort" name="sort" min="0" max="9999"
                           value="${empty editing ? 0 : editing.sort}">
                </div>
                <div class="field">
                    <label for="status">状态</label>
                    <select class="input" id="status" name="status">
                        <option value="1" ${empty editing or editing.status == 1 ? 'selected' : ''}>启用</option>
                        <option value="0" ${editing.status == 0 ? 'selected' : ''}>停用</option>
                    </select>
                </div>
            </div>

            <div class="form-actions">
                <button class="btn btn-primary" type="submit">${empty editing ? '新增栏目' : '保存修改'}</button>
                <a class="btn" href="${ctx}/admin/category">重置</a>
            </div>
        </form>

        <div class="muted-note" style="margin-top:16px">
            删除规则：栏目下有子栏目 → 先删子栏目；栏目下有文章 → 先转移或删除文章。
            停用只是让前台不显示该栏目，历史文章不会被删除。
        </div>
    </div>
</div>

<jsp:include page="../common/admin-footer.jsp"/>
