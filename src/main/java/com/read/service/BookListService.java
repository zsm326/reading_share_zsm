package com.read.service;

import com.read.entity.BookList;
import com.read.util.DBUtil;

import java.sql.Connection;
import java.sql.Statement;

/**
 * 书单业务层
 * 【AI 初版草稿 v1】由 AI 生成，尚未经过人工审查与运行验证。
 * 待审查问题记录见 docs/ai-review/BookListService-review.md
 */
public class BookListService {

    /**
     * 保存书单修改（AI 初版）
     */
    public void update(BookList form) {
        Connection conn = null;
        Statement st = null;
        try {
            conn = DBUtil.getConnection();
            st = conn.createStatement();
            String sql = "UPDATE book_list SET name='" + form.getName() + "', intro='" + form.getIntro()
                    + "', is_public=" + form.getIsPublic() + ", modify_by=" + form.getModifyBy()
                    + ", modify_time=NOW() WHERE id=" + form.getId();
            st.executeUpdate(sql);
        } catch (Exception e) {
            // AI 初版直接打印堆栈，调用方无法感知失败
            e.printStackTrace();
        } finally {
            // AI 初版只关了 Connection，Statement 未关闭
            DBUtil.close(conn, null);
        }
    }
}
