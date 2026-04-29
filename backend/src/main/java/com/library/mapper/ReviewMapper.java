package com.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.library.entity.Review;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ReviewMapper extends BaseMapper<Review> {

    @Select("SELECT r.*, u.username, u.name as user_name, b.title as book_title, b.author as book_author " +
            "FROM review r " +
            "LEFT JOIN user u ON r.user_id = u.id " +
            "LEFT JOIN book b ON r.book_id = b.id " +
            "WHERE r.id = #{id}")
    Review selectByIdWithDetails(@Param("id") Long id);

    @Select("<script>" +
            "SELECT r.*, u.username, u.name as user_name, b.title as book_title, b.author as book_author " +
            "FROM review r " +
            "LEFT JOIN user u ON r.user_id = u.id " +
            "LEFT JOIN book b ON r.book_id = b.id " +
            "WHERE 1=1 " +
            "<if test='bookId != null'>" +
            "   AND r.book_id = #{bookId}" +
            "</if>" +
            "<if test='userId != null'>" +
            "   AND r.user_id = #{userId}" +
            "</if>" +
            "<if test='status != null and status != \"\"'>" +
            "   AND r.status = #{status}" +
            "</if>" +
            "ORDER BY " +
            "<if test='sortBy == null or sortBy == \"createTime\"'>" +
            "   r.create_time DESC" +
            "</if>" +
            "<if test='sortBy == \"rating\"'>" +
            "   r.rating DESC, r.create_time DESC" +
            "</if>" +
            "</script>")
    List<Review> selectReviewsWithDetails(@Param("bookId") Long bookId,
                                            @Param("userId") Long userId,
                                            @Param("status") String status,
                                            @Param("sortBy") String sortBy);

    @Select("SELECT r.*, u.username, u.name as user_name, b.title as book_title, b.author as book_author " +
            "FROM review r " +
            "LEFT JOIN user u ON r.user_id = u.id " +
            "LEFT JOIN book b ON r.book_id = b.id " +
            "WHERE r.book_id = #{bookId} AND r.status = 'approved' " +
            "ORDER BY r.create_time DESC")
    List<Review> selectApprovedReviewsByBookId(@Param("bookId") Long bookId);

    @Select("SELECT AVG(rating) FROM review WHERE book_id = #{bookId} AND status = 'approved'")
    Double selectAverageRatingByBookId(@Param("bookId") Long bookId);

    @Select("SELECT COUNT(*) FROM review WHERE book_id = #{bookId} AND status = 'approved'")
    Integer selectReviewCountByBookId(@Param("bookId") Long bookId);

    @Select("SELECT r.*, u.username, u.name as user_name, b.title as book_title, b.author as book_author " +
            "FROM review r " +
            "LEFT JOIN user u ON r.user_id = u.id " +
            "LEFT JOIN book b ON r.book_id = b.id " +
            "WHERE r.user_id = #{userId} AND r.book_id = #{bookId} " +
            "ORDER BY r.create_time DESC LIMIT 1")
    Review selectLatestByUserAndBook(@Param("userId") Long userId, @Param("bookId") Long bookId);
}
