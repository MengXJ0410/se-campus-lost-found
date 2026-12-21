package com.campuslostfound.service;

import com.campuslostfound.common.BusinessException;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.CategoryRequest;
import com.campuslostfound.dto.CategoryView;
import com.campuslostfound.entity.Category;
import com.campuslostfound.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 物品分类查询与后台维护。
 */
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryMapper categoryMapper;

    public List<CategoryView> listEnabled() {
        return categoryMapper.findEnabledViews();
    }

    public PageResult<CategoryView> search(String keyword, Integer status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = categoryMapper.countSearch(kw, status);
        int offset = (safePage - 1) * safeSize;
        List<CategoryView> records = total == 0 ? List.of() : categoryMapper.search(kw, status, offset, safeSize);
        return PageResult.of(records, total, safePage, safeSize);
    }

    @Transactional(rollbackFor = Exception.class)
    public CategoryView create(CategoryRequest request) {
        String name = request.getName().trim();
        if (categoryMapper.findByName(name) != null) {
            throw BusinessException.conflict("分类名称已存在");
        }
        Category category = new Category();
        category.setName(name);
        category.setSortOrder(request.getSortOrder());
        category.setStatus(request.getStatus());
        categoryMapper.insert(category);
        return categoryMapper.findViewById(category.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public CategoryView update(Long id, CategoryRequest request) {
        Category existing = requireCategory(id);
        String name = request.getName().trim();
        Category sameName = categoryMapper.findByName(name);
        if (sameName != null && !sameName.getId().equals(id)) {
            throw BusinessException.conflict("分类名称已存在");
        }
        existing.setName(name);
        existing.setSortOrder(request.getSortOrder());
        existing.setStatus(request.getStatus());
        categoryMapper.update(existing);
        return categoryMapper.findViewById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireCategory(id);
        if (categoryMapper.countPosts(id) > 0) {
            throw BusinessException.conflict("该分类下存在失物/招领信息，无法删除，可改为停用");
        }
        categoryMapper.deleteById(id);
    }

    public Category requireEnabled(Long id) {
        Category category = requireCategory(id);
        if (!Integer.valueOf(1).equals(category.getStatus())) {
            throw BusinessException.badRequest("所选物品分类已停用");
        }
        return category;
    }

    private Category requireCategory(Long id) {
        Category category = categoryMapper.findById(id);
        if (category == null) {
            throw BusinessException.notFound("分类不存在");
        }
        return category;
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
