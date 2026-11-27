package com.lab.cms.content.controller;

import com.lab.cms.auth.aspect.RequirePermission;
import com.lab.cms.auth.login.PermConstants;
import com.lab.cms.common.Result;
import com.lab.cms.log.annotation.OperLog;
import com.lab.cms.content.dto.CategorySaveDTO;
import com.lab.cms.content.dto.CategoryTreeVO;
import com.lab.cms.content.service.CategoryService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 分类接口。
 * <p>查询接口（GET）面向所有已登录用户——编辑写文章时要选分类；
 * 写操作（增删改）要求 {@code category:manage} 权限，故注解放方法上而非类上。</p>
 */
@RestController
@RequestMapping("/api/content/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * 分类树。
     *
     * @param onlyEnabled 为 true 时只返回启用分类，供前端选分类下拉使用
     */
    @GetMapping("/tree")
    public Result<List<CategoryTreeVO>> tree(
            @RequestParam(value = "onlyEnabled", required = false, defaultValue = "false") boolean onlyEnabled) {
        return Result.ok(categoryService.tree(onlyEnabled));
    }

    /** 分类详情 */
    @GetMapping("/{id}")
    public Result<CategoryTreeVO> detail(@PathVariable Long id) {
        return Result.ok(categoryService.get(id));
    }

    /** 新增分类 */
    @PostMapping
    @OperLog(module = "分类管理", operation = "新增分类")
    @RequirePermission(PermConstants.CATEGORY_MANAGE)
    public Result<Long> create(@Valid @RequestBody CategorySaveDTO dto) {
        dto.setId(null);
        return Result.ok(categoryService.create(dto));
    }

    /** 更新分类 */
    @PutMapping("/{id}")
    @OperLog(module = "分类管理", operation = "编辑分类")
    @RequirePermission(PermConstants.CATEGORY_MANAGE)
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody CategorySaveDTO dto) {
        dto.setId(id);
        categoryService.update(dto);
        return Result.ok();
    }

    /** 删除分类；有子分类或分类下有文章时返回 409 */
    @DeleteMapping("/{id}")
    @OperLog(module = "分类管理", operation = "删除分类")
    @RequirePermission(PermConstants.CATEGORY_MANAGE)
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok();
    }
}
