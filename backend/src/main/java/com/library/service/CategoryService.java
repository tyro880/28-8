package com.library.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.library.common.Result;
import com.library.entity.Category;

import java.util.List;

public interface CategoryService extends IService<Category> {

    Result<List<Category>> getAllCategories();

    Result<Category> getCategoryById(Long id);

    Result<Category> addCategory(Category category);

    Result<Category> updateCategory(Category category);

    Result<Boolean> deleteCategory(Long id);

    Result<List<Category>> getCategoryTree();
}
