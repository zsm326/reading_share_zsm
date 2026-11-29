<%@ page contentType="application/json;charset=UTF-8" language="java" %>
<%@ page import="com.read.util.DBUtil" %>
<%@ page import="java.sql.Connection" %>
<%@ page import="java.sql.PreparedStatement" %>
<%@ page import="java.sql.ResultSet" %>
<%
    // 部署后健康检查：不经过 LoginFilter（过滤器只映射 *.action），
    // 直接验证 Tomcat 可用且 DBUtil 能连上 MySQL。
    String db = "ok";
    String status = "ok";
    try (Connection conn = DBUtil.getConnection();
         PreparedStatement ps = conn.prepareStatement("SELECT 1");
         ResultSet rs = ps.executeQuery()) {
        if (!rs.next()) {
            db = "empty-result";
            status = "error";
            response.setStatus(500);
        }
    } catch (Exception e) {
        db = "fail: " + String.valueOf(e.getMessage()).replace("\"", "'");
        status = "error";
        response.setStatus(500);
    }
    String time = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    out.print("{\"status\":\"" + status + "\",\"db\":\"" + db + "\",\"time\":\"" + time + "\"}");
%>
