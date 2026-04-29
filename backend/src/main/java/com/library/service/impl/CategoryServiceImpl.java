package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.library.common.ErrorCode;
import com.library.common.Result;
import com.library.entity.Book;
import com.library.entity.Category;
import com.library.mapper.BookMapper;
import com.library.mapper.CategoryMapper;
import com.library.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final BookMapper bookMapper;

    @Override
    public Result<List<Category>> getAllCategories() {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(Category::getSortOrder).orderByDesc(Category::getCreateTime);
        List<Category> categories = categoryMapper.selectList(wrapper);
        return Result.success(categories);
    }

    @Override
    public Result<Category> getCategoryById(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            return Result.error(ErrorCode.CATEGORY_NOT_FOUND.getCode(), ErrorCode.CATEGORY_NOT_FOUND.getMessage());
        }
        return Result.success(category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Category> addCategory(Category category) {
        if (category.getParentId() == null) {
            category.setParentId(0L);
        }
        if (category.getSortOrder() == null) {
            category.setSortOrder(0);
        }
        category.setCreateTime(LocalDateTime.now());
        category.setUpdateTime(LocalDateTime.now());

        categoryMapper.insert(category);
        log.info("新增分类: {}", category.getName());

        return Result.success("添加成功", category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Category> updateCategory(Category category) {
        Category existCategory = categoryMapper.selectById(category.getId());
        if (existCategory == null) {
            return Result.error(ErrorCode.CATEGORY_NOT_FOUND.getCode(), ErrorCode.CATEGORY_NOT_FOUND.getMessage());
        }

        category.setUpdateTime(LocalDateTime.now());
        categoryMapper.updateById(category);
        log.info("更新分类: {}", category.getName());

        return Result.success("更新成功", category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> deleteCategory(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            return Result.error(ErrorCode.CATEGORY_NOT_FOUND.getCode(), ErrorCode.CATEGORY_NOT_FOUND.getMessage());
        }

        LambdaQueryWrapper<Book> bookWrapper = new LambdaQueryWrapper<>();
        bookWrapper.eq(Book::getCategoryId, id);
        Long bookCount = bookMapper.selectCount(bookWrapper);

        if (bookCount > 0) {
            return Result.error(ErrorCode.CATEGORY_HAS_BOOKS.getCode(),
                    String.format("分类下还有 %d 本图书，无法删除", bookCount));
        }

        LambdaQueryWrapper<Category> childWrapper = new LambdaQueryWrapper<>();
        childWrapper.eq(Category::getParentId, id);
        Long childCount = categoryMapper.selectCount(childWrapper);

        if (childCount > 0) {
            return Result.error(ErrorCode.CATEGORY_HAS_BOOKS.getCode(),
                    String.format("分类下还有 %d 个子分类，无法删除", childCount));
        }

        categoryMapper.deleteById(id);
        log.info("删除分类: {}", category.getName());

        return Result.success(true);
    }

    @Override
    public Result<List<Category>> getCategoryTree() {
        List<Category> allCategories = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSortOrder)
        );

        Map<Long, List<Category>> parentMap = allCategories.stream()
                .collect(Collectors.groupingBy(c -> c.getParentId() == null ? 0L : c.getParentId()));

        List<Category> rootCategories = parentMap.getOrDefault(0L, new ArrayList<>());
        buildCategoryTree(rootCategories, parentMap);

        return Result.success(rootCategories);
    }

    private void buildCategoryTree(List<Category> categories, Map<Long, List<Category>> parentMap) {
        for (Category category : categories) {
            List<Category> children = parentMap.getOrDefault(category.getId(), new ArrayList<>());
            if (!children.isEmpty()) {
                category.setChildren(children);
                buildCategoryTree(children, parentMap);
            }
        }
    }
}
