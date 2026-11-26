<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<jsp:include page="../common/header.jsp">
    <jsp:param name="title" value="创建书单"/>
</jsp:include>

<div class="row">
    <div class="col-sm-6 col-sm-offset-3">
        <div class="panel panel-default">
            <div class="panel-heading"><strong>创建书单</strong></div>
            <div class="panel-body">
                <c:if test="${not empty errMsg}">
                    <div class="alert alert-danger">${errMsg}</div>
                </c:if>
                <form action="booklist_add.action" method="post" onsubmit="return checkName()">
                    <div class="form-group">
                        <label>书单名称</label>
                        <input type="text" name="name" id="name" class="form-control"
                               maxlength="100" value="<c:out value='${formName}'/>">
                        <p class="help-block">同一账号下书单名称不能重复。</p>
                    </div>
                    <div class="form-group">
                        <label>书单简介</label>
                        <textarea name="intro" class="form-control" rows="3" maxlength="500"><c:out value="${formIntro}"/></textarea>
                    </div>
                    <div class="alert alert-info">
                        新书单一律以<strong>私有</strong>状态创建；向书单添加至少一本已通过审核的书籍后，
                        才能在“编辑书单”中改为公开。
                    </div>
                    <button type="submit" class="btn btn-primary">创建</button>
                    <a href="booklist_my.action" class="btn btn-default">返回</a>
                </form>
            </div>
        </div>
    </div>
</div>

<script>
function checkName() {
    if (!document.getElementById('name').value.trim()) { alert('书单名称不能为空'); return false; }
    return true;
}
</script>

<jsp:include page="../common/footer.jsp"/>
