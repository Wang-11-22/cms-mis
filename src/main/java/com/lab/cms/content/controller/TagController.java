package com.lab.cms.content.controller;

import com.lab.cms.auth.aspect.RequirePermission;
import com.lab.cms.auth.login.PermConstants;
import com.lab.cms.common.Result;
import com.lab.cms.log.annotation.OperLog;
import com.lab.cms.content.dto.TagSaveDTO;
import com.lab.cms.content.entity.CmsTag;
import com.lab.cms.content.service.TagService;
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
 * 标签接口。
 * <p>标签属于内容域，写操作沿用 {@code category:manage}（数据字典类权限）：
 * 标签与分类同属「内容元数据」，单独加权限点需要改 data.sql 与库表，
 * 而 AGENTS.md 规定表结构由组长维护，故复用现有权限点并在群内说明。</p>
 */
@RestController
@RequestMapping("/api/content/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    /**
     * 标签列表，按引用次数降序。
     *
     * @param onlyEnabled 只返回启用标签
     */
    @GetMapping
    public Result<List<CmsTag>> list(
            @RequestParam(value = "onlyEnabled", required = false, defaultValue = "false") boolean onlyEnabled) {
        return Result.ok(tagService.list(onlyEnabled));
    }

    /** 新增标签 */
    @PostMapping
    @OperLog(module = "标签管理", operation = "新增标签")
    @RequirePermission(PermConstants.CATEGORY_MANAGE)
    public Result<Long> create(@Valid @RequestBody TagSaveDTO dto) {
        dto.setId(null);
        return Result.ok(tagService.create(dto));
    }

    /** 更新标签 */
    @PutMapping("/{id}")
    @OperLog(module = "标签管理", operation = "编辑标签")
    @RequirePermission(PermConstants.CATEGORY_MANAGE)
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody TagSaveDTO dto) {
        dto.setId(id);
        tagService.update(dto);
        return Result.ok();
    }

    /** 删除标签；仍被文章引用时返回 409 */
    @DeleteMapping("/{id}")
    @OperLog(module = "标签管理", operation = "删除标签")
    @RequirePermission(PermConstants.CATEGORY_MANAGE)
    public Result<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return Result.ok();
    }

    /** 某文章已绑定的标签 */
    @GetMapping("/article/{articleId}")
    public Result<List<CmsTag>> tagsOfArticle(@PathVariable Long articleId) {
        return Result.ok(tagService.tagsOfArticle(articleId));
    }
}
