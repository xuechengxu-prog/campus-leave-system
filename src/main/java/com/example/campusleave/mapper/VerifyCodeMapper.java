package com.example.campusleave.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.campusleave.entity.VerifyCode;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface VerifyCodeMapper extends BaseMapper<VerifyCode> {

    /**
     * 仅当窗口期内没有发过码时才插入，由数据库保证重发间隔的原子性。
     *
     * @return 1 表示插入成功，0 表示窗口期内已存在记录
     */
    @Insert("INSERT INTO verify_code (target, scene, code, expire_time, used, create_time) "
            + "SELECT #{record.target}, #{record.scene}, #{record.code}, #{record.expireTime}, "
            + "#{record.used}, #{record.createTime} FROM DUAL "
            + "WHERE NOT EXISTS (SELECT 1 FROM verify_code "
            + "WHERE target = #{record.target} AND scene = #{record.scene} AND create_time > #{windowStart})")
    int insertIfNoRecent(@Param("record") VerifyCode record, @Param("windowStart") LocalDateTime windowStart);

    /**
     * 原子地标记验证码已使用，避免并发请求重复消费同一个码。
     *
     * @return 1 表示标记成功，0 表示已被使用或已过期
     */
    @Update("UPDATE verify_code SET used = 1 WHERE id = #{id} AND used = 0 AND expire_time > NOW()")
    int markUsed(@Param("id") Long id);
}
