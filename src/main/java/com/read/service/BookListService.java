package com.read.service;

import com.read.dao.BookListDao;
import com.read.entity.BookList;
import com.read.exception.BizException;

/**
 * 书单业务层：集中承载“书单”相关的业务规则，Action 只做参数接收与页面跳转。
 *
 * 本类中的 4 条业务规则（实验五核心业务闭环）：
 *  R1 同一用户下书单名称不可重复（新增、编辑都校验，编辑时排除自身）
 *  R2 新建书单一律为私有；只有书单内已通过审核的书籍≥1 本时，才允许由私有改为公开
 *  R3 每次修改必须记录最后修改人（取自登录会话）与修改时间，修改人不接受表单传值
 *  R4 只有创建者可以修改/删除自己的书单，非创建者一律拒绝
 */
public class BookListService {

    private static final int NAME_MAX_LEN = 100;
    private static final int INTRO_MAX_LEN = 500;

    private final BookListDao bookListDao = new BookListDao();

    /**
     * 新建书单。
     * 按 R2，新建的书单强制为私有，忽略前端传来的 is_public。
     *
     * @param operatorId 当前登录用户id（来自 Session）
     */
    public void create(int operatorId, String name, String intro) {
        String finalName = normalizeName(name);
        String finalIntro = normalizeIntro(intro);

        // R1：同一用户下不能重名
        if (bookListDao.existsName(operatorId, finalName, null)) {
            throw new BizException("你已有一个名为《" + finalName + "》的书单，请换一个名称");
        }

        BookList bl = new BookList();
        bl.setUserId(operatorId);
        bl.setName(finalName);
        bl.setIntro(finalIntro);
        bl.setIsPublic(0);   // R2：新书单默认私有
        bookListDao.insert(bl);
    }

    /**
     * 保存书单修改（核心业务闭环的最后一步）。
     *
     * @param listId     书单id
     * @param operatorId 当前登录用户id（来自 Session，绝不从表单取）
     * @param name       新名称
     * @param intro      新简介
     * @param wantPublic 期望的可见性：1 公开 / 0 私有
     */
    public void update(int listId, int operatorId, String name, String intro, int wantPublic) {
        BookList db = bookListDao.findById(listId);
        if (db == null) {
            throw new BizException("书单不存在或已被删除");
        }
        // R4：越权校验
        if (!db.getUserId().equals(operatorId)) {
            throw new BizException("只能修改自己创建的书单");
        }

        String finalName = normalizeName(name);
        String finalIntro = normalizeIntro(intro);

        // R1：重名校验（排除自身）
        if (bookListDao.existsName(operatorId, finalName, listId)) {
            throw new BizException("你已有一个名为《" + finalName + "》的书单，请换一个名称");
        }

        int target = wantPublic == 1 ? 1 : 0;
        // R2：私有 -> 公开 的状态流转前置条件
        if (db.getIsPublic() == 0 && target == 1) {
            int approved = bookListDao.countApprovedBooks(listId);
            if (approved < 1) {
                throw new BizException("该书单还没有已通过审核的书籍，不能设为公开；请先添加至少一本书");
            }
        }

        BookList upd = new BookList();
        upd.setId(listId);
        upd.setName(finalName);
        upd.setIntro(finalIntro);
        upd.setIsPublic(target);
        // R3：modify_by 由 DAO 用 operatorId 写入，modify_time 由数据库 NOW() 写入
        int rows = bookListDao.update(upd, operatorId);
        if (rows != 1) {
            throw new BizException("书单保存失败，可能已被其他人修改，请刷新后重试");
        }
    }

    /** 删除书单：只有创建者可以删除（R4） */
    public void delete(int listId, int operatorId) {
        BookList db = bookListDao.findById(listId);
        if (db == null) {
            throw new BizException("书单不存在或已被删除");
        }
        if (!db.getUserId().equals(operatorId)) {
            throw new BizException("只能删除自己创建的书单");
        }
        bookListDao.delete(listId);
    }

    /**
     * 从书单移除一本书，并维护 R2 的不变式：
     * 公开书单移除书籍后若已没有“已通过审核”的书籍，自动降级为私有。
     *
     * @return true 表示本次操作触发了“自动转为私有”
     */
    public boolean removeBook(int listId, int operatorId, int bookId) {
        BookList db = bookListDao.findById(listId);
        if (db == null) {
            throw new BizException("书单不存在或已被删除");
        }
        if (!db.getUserId().equals(operatorId)) {
            throw new BizException("只能修改自己创建的书单");
        }
        bookListDao.removeBook(listId, bookId);

        if (db.getIsPublic() == 1 && bookListDao.countApprovedBooks(listId) == 0) {
            BookList upd = new BookList();
            upd.setId(listId);
            upd.setName(db.getName());
            upd.setIntro(db.getIntro());
            upd.setIsPublic(0);
            bookListDao.update(upd, operatorId);
            return true;
        }
        return false;
    }

    /** 校验并返回当前用户能否查看该书单（私有书单仅创建者可见） */
    public boolean canView(BookList bl, Integer loginUserId) {
        if (bl == null) {
            return false;
        }
        if (bl.getIsPublic() == 1) {
            return true;
        }
        return loginUserId != null && loginUserId.equals(bl.getUserId());
    }

    /** 名称归一化：去首尾空格 + 长度校验 */
    private String normalizeName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new BizException("书单名称不能为空");
        }
        String n = name.trim();
        if (n.length() > NAME_MAX_LEN) {
            throw new BizException("书单名称不能超过 " + NAME_MAX_LEN + " 个字符");
        }
        return n;
    }

    /** 简介归一化：null 转空串 + 长度校验 */
    private String normalizeIntro(String intro) {
        String i = intro == null ? "" : intro.trim();
        if (i.length() > INTRO_MAX_LEN) {
            throw new BizException("书单简介不能超过 " + INTRO_MAX_LEN + " 个字符");
        }
        return i;
    }
}
