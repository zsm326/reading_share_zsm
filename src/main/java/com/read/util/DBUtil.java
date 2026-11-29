package com.read.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 数据库连接工具类（原生JDBC）
 * 使用完务必调用 close() 释放资源
 */
public class DBUtil {

    // 数据库连接信息：环境变量 > classpath db.properties > 以下默认值（仅教学演示）
    private static String URL =
            "jdbc:mysql://localhost:3306/reading_share?useUnicode=true&characterEncoding=utf8&useSSL=false";
    private static String USER = "root";
    private static String PASSWORD = "123456";

    static {
        // 加载 db.properties 中的数据库配置
        InputStream in = null;
        try {
            in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties");
            if (in != null) {
                Properties props = new Properties();
                props.load(in);
                URL = props.getProperty("jdbc.url", URL);
                USER = props.getProperty("jdbc.username", USER);
                PASSWORD = props.getProperty("jdbc.password", PASSWORD);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) {}
            }
        }

        // 实验七部署加固：环境变量优先级最高，便于不同部署环境外置配置，
        // 不再要求重新打包 WAR 才能改数据库地址/账号/密码。
        URL = env("READING_DB_URL", URL);
        USER = env("READING_DB_USER", USER);
        PASSWORD = env("READING_DB_PASSWORD", PASSWORD);

        try {
            Class.forName("com.mysql.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("MySQL驱动加载失败", e);
        }
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.trim().isEmpty()) ? fallback : value;
    }

    /** 获取数据库连接 */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /** 关闭资源（查询用） */
    public static void close(Connection conn, PreparedStatement ps, ResultSet rs) {
        if (rs != null) {
            try { rs.close(); } catch (SQLException ignored) {}
        }
        close(conn, ps);
    }

    /** 关闭资源（增删改用） */
    public static void close(Connection conn, PreparedStatement ps) {
        if (ps != null) {
            try { ps.close(); } catch (SQLException ignored) {}
        }
        if (conn != null) {
            try { conn.close(); } catch (SQLException ignored) {}
        }
    }
}
