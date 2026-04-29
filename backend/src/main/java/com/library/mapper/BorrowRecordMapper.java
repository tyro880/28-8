package com.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.library.entity.BorrowRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BorrowRecordMapper extends BaseMapper<BorrowRecord> {

    @Select("<script>" +
            "SELECT br.*, u.username, u.name as user_name, b.title as book_title, b.author as book_author " +
            "FROM borrow_record br " +
            "LEFT JOIN user u ON br.user_id = u.id " +
            "LEFT JOIN book b ON br.book_id = b.id " +
            "WHERE 1=1 " +
            "<if test='userId != null'>" +
            "   AND br.user_id = #{userId}" +
            "</if>" +
            "<if test='bookId != null'>" +
            "   AND br.book_id = #{bookId}" +
            "</if>" +
            "<if test='status != null and status != \"\"'>" +
            "   AND br.status = #{status}" +
            "</if>" +
            "ORDER BY br.create_time DESC" +
            "</script>")
    List<BorrowRecord> selectRecordsWithDetails(@Param("userId") Long userId,
                                                   @Param("bookId") Long bookId,
                                                   @Param("status") String status);

    @Select("SELECT br.*, u.username, u.name as user_name, b.title as book_title, b.author as book_author " +
            "FROM borrow_record br " +
            "LEFT JOIN user u ON br.user_id = u.id " +
            "LEFT JOIN book b ON br.book_id = b.id " +
            "WHERE br.id = #{id}")
    BorrowRecord selectByIdWithDetails(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM borrow_record " +
            "WHERE user_id = #{userId} AND book_id = #{bookId} AND status = 'borrowed'")
    int countActiveBorrowByUserAndBook(@Param("userId") Long userId, @Param("bookId") Long bookId);

    @Select("SELECT COUNT(*) FROM borrow_record " +
            "WHERE user_id = #{userId} AND status = 'borrowed'")
    int countActiveBorrowByUser(@Param("userId") Long userId);

    @Select("SELECT * FROM borrow_record " +
            "WHERE status = 'borrowed' AND due_date < CURDATE()")
    List<BorrowRecord> selectOverdueRecords();

    @Select("SELECT * FROM borrow_record " +
            "WHERE status = 'available' AND notify_time < DATE_SUB(NOW(), INTERVAL #{expireHours} HOUR)")
    List<BorrowRecord> selectExpiredAvailableReservations(@Param("expireHours") int expireHours);

    @Select("SELECT * FROM borrow_record WHERE id = #{id} FOR UPDATE")
    BorrowRecord selectByIdWithLock(@Param("id") Long id);

    @Select("SELECT * FROM borrow_record " +
            "WHERE book_id = #{bookId} AND status = 'reserved' " +
            "ORDER BY create_time ASC LIMIT 1")
    BorrowRecord selectFirstReservedByBookId(@Param("bookId") Long bookId);
}
