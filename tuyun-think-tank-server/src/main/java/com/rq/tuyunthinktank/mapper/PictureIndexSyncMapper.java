package com.rq.tuyunthinktank.mapper;

import com.rq.tuyunthinktank.model.entity.PictureIndexSync;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 图片索引同步任务 Mapper。
 */
public interface PictureIndexSyncMapper extends BaseMapper<PictureIndexSync> {

    @Insert("INSERT INTO picture_index_sync " +
            "(picture_id, target_type, desired_revision, status, update_time, create_time) " +
            "VALUES (#{pictureId}, #{targetType}, #{revision}, 'PENDING', NOW(3), NOW(3)) " +
            "ON DUPLICATE KEY UPDATE " +
            "desired_revision = GREATEST(desired_revision, VALUES(desired_revision)), " +
            "status = CASE " +
            "WHEN status = 'PROCESSING' THEN 'PROCESSING' " +
            "WHEN COALESCE(processed_revision, -1) >= GREATEST(desired_revision, VALUES(desired_revision)) THEN 'SUCCESS' " +
            "ELSE 'PENDING' END, " +
            "error_message = NULL, update_time = NOW(3)")
    int upsertPending(@Param("pictureId") Long pictureId,
                      @Param("targetType") String targetType,
                      @Param("revision") Integer revision);

    @Update("UPDATE picture_index_sync SET status = 'PROCESSING', error_message = NULL, update_time = NOW(3) " +
            "WHERE id = #{id} AND desired_revision = #{revision} AND status IN ('PENDING', 'FAILED')")
    int markProcessing(@Param("id") Long id, @Param("revision") Integer revision);

    @Update("UPDATE picture_index_sync SET status = 'SUCCESS', processed_revision = #{revision}, " +
            "error_message = NULL, update_time = NOW(3) " +
            "WHERE id = #{id} AND status = 'PROCESSING' AND desired_revision = #{revision}")
    int markSuccess(@Param("id") Long id, @Param("revision") Integer revision);

    @Update("UPDATE picture_index_sync SET status = 'FAILED', error_message = #{errorMessage}, " +
            "update_time = NOW(3) " +
            "WHERE id = #{id} AND status = 'PROCESSING' AND desired_revision = #{revision}")
    int markFailure(@Param("id") Long id,
                    @Param("revision") Integer revision,
                    @Param("errorMessage") String errorMessage);

    @Update("UPDATE picture_index_sync SET status = 'PENDING', error_message = NULL, update_time = NOW(3) " +
            "WHERE id = #{id} AND status = 'PROCESSING' AND desired_revision > #{revision}")
    int releaseStaleProcessing(@Param("id") Long id, @Param("revision") Integer revision);
}
