package com.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.library.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    @Select("SELECT * FROM category WHERE parent_id = #{parentId} ORDER BY sort_order")
    List<Category> selectByParentId(@Param("parentId") Long parentId);

    @Select("SELECT c.*, COUNT(b.id) as book_count FROM category c " +
            "LEFT JOIN book b ON c.id = b.category_id AND b.status = 1 " +
            "GROUP BY c.id ORDER BY c.sort_order")
    List<Category> selectAllWithBookCount();
}
