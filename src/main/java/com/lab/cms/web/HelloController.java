package com.lab.cms.web;

import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * 联调自检接口：验证容器、JSON 序列化与数据库连接。
 */
@RestController
@RequestMapping("/api")
public class HelloController {

    private final DataSource dataSource;

    public HelloController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/hello")
    public Result<String> hello() {
        return Result.ok("cms-mis running");
    }

    @GetMapping("/ping/db")
    public Result<String> pingDb() {
        try (Connection connection = dataSource.getConnection()) {
            return Result.ok("db ok: " + connection.getMetaData().getDatabaseProductName()
                    + " " + connection.getMetaData().getDatabaseProductVersion());
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "数据库连接失败：" + ex.getMessage());
        }
    }
}