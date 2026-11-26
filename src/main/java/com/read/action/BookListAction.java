package com.read.action;

import com.opensymphony.xwork2.ActionSupport;
import com.read.dao.BookDao;
import com.read.dao.BookListDao;
import com.read.dao.CollectDao;
import com.read.entity.Book;
import com.read.entity.BookList;
import com.read.entity.User;
import com.read.exception.BizException;
import com.read.service.BookListService;
import com.read.util.CoverUtil;
import org.apache.struts2.ServletActionContext;

import java.util.List;

/**
 * 书单模块Action：创建/编辑/删除书单，书单书籍管理，公开书单浏览
 */
public class BookListAction extends ActionSupport {

    private final BookListDao bookListDao = new BookListDao();
    private final BookListService bookListService = new BookListService();
    private final BookDao bookDao = new BookDao();
    private final CollectDao collectDao = new CollectDao();

    // ===== 表单参数 =====
    private Integer id;          // 书单id
    private Integer bookId;      // 添加/移除的书籍id
    private String name;
    private String intro;
    private Integer isPublic;    // 1公开 0私有
    private String keyword;      // 书单详情页搜索可添加书籍

    // ===== 页面数据 =====
    private List<BookList> bookLists;
    private BookList bookList;
    private List<Book> books;        // 书单内书籍
    private List<Book> searchBooks;  // 可添加的搜索结果
    private boolean collected;       // 当前用户是否已收藏
    private int collectCount;        // 被收藏次数

    private User getLoginUser() {
        return (User) ServletActionContext.getRequest().getSession().getAttribute("loginUser");
    }

    /** 公开书单广场（所有人可见） */
    public String publicList() {
        bookLists = bookListDao.findPublic();
        return SUCCESS;
    }

    /** 我的书单 */
    public String my() {
        bookLists = bookListDao.findByUserId(getLoginUser().getId());
        return SUCCESS;
    }

    /** 书单详情：私有书单仅创建者可见 */
    public String detail() {
        if (id == null) {
            return NONE;
        }
        bookList = bookListDao.findById(id);
        if (bookList == null) {
            return NONE;
        }
        User loginUser = getLoginUser();
        // 私有书单且不是创建者 -> 无权查看
        if (bookList.getIsPublic() == 0
                && (loginUser == null || !loginUser.getId().equals(bookList.getUserId()))) {
            return NONE;
        }
        books = bookListDao.findBooksByListId(id);
        // 未通过审核的封面按规则遮蔽（pending 仅本人/管理员，reject 所有人）
        for (Book book : books) {
            CoverUtil.mask(book, loginUser);
        }
        collectCount = collectDao.countByTarget(1, id);
        if (loginUser != null) {
            collected = collectDao.exists(loginUser.getId(), 1, id);
        }
        // 创建者可在详情页搜索书籍加入书单
        if (loginUser != null && loginUser.getId().equals(bookList.getUserId()) && keyword != null) {
            searchBooks = bookDao.search(keyword);
            for (Book book : searchBooks) {
                CoverUtil.mask(book, loginUser);
            }
        }
        return SUCCESS;
    }

    /** 创建书单：交给 Service 校验（重名、长度、强制私有），失败回到表单并提示 */
    public String add() {
        User loginUser = getLoginUser();
        if (loginUser == null) {
            return NONE;
        }
        try {
            bookListService.create(loginUser.getId(), name, intro);
            return SUCCESS;
        } catch (BizException e) {
            ServletActionContext.getRequest().setAttribute("errMsg", e.getMessage());
            ServletActionContext.getRequest().setAttribute("formName", name);
            ServletActionContext.getRequest().setAttribute("formIntro", intro);
            return INPUT;
        }
    }

    /** 编辑页面：仅创建者 */
    public String editPage() {
        if (id == null) {
            return NONE;
        }
        BookList db = bookListDao.findById(id);
        if (!isOwner(db)) {
            return NONE;
        }
        bookList = db;
        return SUCCESS;
    }

    /**
     * 保存修改（实验五核心业务闭环）：归属校验、重名校验、公开前置规则、审计字段
     * 全部在 Service 层完成，Action 只负责取登录用户、转提示。
     */
    public String update() {
        User loginUser = getLoginUser();
        if (loginUser == null || id == null) {
            return NONE;
        }
        try {
            bookListService.update(id, loginUser.getId(), name, intro,
                    isPublic == null ? 0 : isPublic);
            return SUCCESS;
        } catch (BizException e) {
            // 回显用户刚才输入的内容，同时给出业务规则提示
            BookList form = new BookList();
            form.setId(id);
            form.setName(name);
            form.setIntro(intro);
            form.setIsPublic(isPublic == null ? 0 : isPublic);
            bookList = form;
            ServletActionContext.getRequest().setAttribute("errMsg", e.getMessage());
            return INPUT;
        }
    }

    /** 删除书单：仅创建者 */
    public String delete() {
        User loginUser = getLoginUser();
        if (loginUser == null || id == null) {
            return NONE;
        }
        try {
            bookListService.delete(id, loginUser.getId());
        } catch (BizException e) {
            ServletActionContext.getRequest().getSession().setAttribute("flashError", e.getMessage());
        }
        return SUCCESS;
    }

    /** 向书单添加书籍：仅创建者 */
    public String addBook() {
        BookList db = bookListDao.findById(id);
        if (!isOwner(db) || bookId == null) {
            return NONE;
        }
        bookListDao.addBook(id, bookId);
        return SUCCESS;
    }

    /** 从书单移除书籍：仅创建者；若公开书单因此没有已审核书籍，Service 会自动转为私有 */
    public String removeBook() {
        User loginUser = getLoginUser();
        if (loginUser == null || id == null || bookId == null) {
            return NONE;
        }
        try {
            boolean autoPrivate = bookListService.removeBook(id, loginUser.getId(), bookId);
            if (autoPrivate) {
                ServletActionContext.getRequest().getSession()
                        .setAttribute("flashInfo", "已移除该书；书单内已没有已通过审核的书籍，已自动转为私有");
            }
        } catch (BizException e) {
            ServletActionContext.getRequest().getSession().setAttribute("flashError", e.getMessage());
        }
        return SUCCESS;
    }

    /** 校验当前用户是否为书单创建者 */
    private boolean isOwner(BookList bl) {
        User loginUser = getLoginUser();
        return bl != null && loginUser != null && loginUser.getId().equals(bl.getUserId());
    }

    // ===== getter/setter =====
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getBookId() { return bookId; }
    public void setBookId(Integer bookId) { this.bookId = bookId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIntro() { return intro; }
    public void setIntro(String intro) { this.intro = intro; }

    public Integer getIsPublic() { return isPublic; }
    public void setIsPublic(Integer isPublic) { this.isPublic = isPublic; }

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    public List<BookList> getBookLists() { return bookLists; }
    public BookList getBookList() { return bookList; }
    public List<Book> getBooks() { return books; }
    public List<Book> getSearchBooks() { return searchBooks; }
    public boolean isCollected() { return collected; }
    public int getCollectCount() { return collectCount; }
}
