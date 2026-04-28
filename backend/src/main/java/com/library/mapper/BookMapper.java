package com.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.library.entity.Book;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface BookMapper extends BaseMapper<Book> {

    @Select("SELECT b.*, c.name as category_name FROM book b " +
            "LEFT JOIN category c ON b.category_id = c.id " +
            "WHERE b.id = #{id}")
    Book selectBookWithCategoryById(@Param("id") Long id);

    @Select("SELECT b.*, c.name as category_name FROM book b " +
            "LEFT JOIN category c ON b.category_id = c.id " +
            "WHERE b.status = 1")
    List<Book> selectAllAvailableBooksWithCategory();

    @Select("<script>" +
            "SELECT b.*, c.name as category_name FROM book b " +
            "LEFT JOIN category c ON b.category_id = c.id " +
            "WHERE 1=1 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            "   AND (b.title LIKE CONCAT('%', #{keyword}, '%') OR b.author LIKE CONCAT('%', #{keyword}, '%'))" +
            "</if>" +
            "<if test='categoryId != null'>" +
            "   AND b.category_id = #{categoryId}" +
            "</if>" +
            "<if test='status != null'>" +
            "   AND b.status = #{status}" +
            "</if>" +
            "ORDER BY b.create_time DESC" +
            "</script>")
    List<Book> searchBooks(@Param("keyword") String keyword,
                            @Param("categoryId") Long categoryId,
                            @Param("status") Integer status);

    @Select("SELECT * FROM book WHERE id = #{id} FOR UPDATE")
    Book selectByIdWithLock(@Param("id") Long id);

    @Update("UPDATE book SET available_quantity = available_quantity - 1 " +
            "WHERE id = #{id} AND available_quantity > 0")
    int decreaseStock(@Param("id") Long id);

    @Update("UPDATE book SET available_quantity = available_quantity + 1 " +
            "WHERE id = #{id}")
    int increaseStock(@Param("id") Long id);
}
