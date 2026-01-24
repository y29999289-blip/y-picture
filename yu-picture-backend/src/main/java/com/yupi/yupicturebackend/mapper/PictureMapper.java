package com.yupi.yupicturebackend.mapper;

import com.yupi.yupicturebackend.model.entity.Picture;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.*;
import java.util.List;

/**
* @author 李鱼皮
* @description 针对表【picture(图片)】的数据库操作Mapper
* @createDate 2024-12-11 20:45:51
* @Entity com.yupi.yupicturebackend.model.entity.Picture
*/
public interface PictureMapper extends BaseMapper<Picture> {

    /**
     * 分页查询回收站图片
     * @param page 分页对象
     * @param spaceId 空间ID
     * @return 分页结果
     */
    Page<Picture> selectRecycleBinPage(Page<Picture> page, @Param("spaceId") Long spaceId);

    /**
     * 恢复图片
     * @param id 图片ID
     * @return 影响行数
     */
    @Update("UPDATE picture SET isDelete = 0, updateTime = NOW() WHERE id = #{id}")
    int restorePicture(@Param("id") Long id);

    /**
     * 物理删除图片
     * @param id 图片ID
     * @return 影响行数
     */
    @Delete("DELETE FROM picture WHERE id = #{id}")
    int physicalDeletePicture(@Param("id") Long id);

    /**
     * 查询单个图片（包含已删除的）
     * @param id 图片ID
     * @return 图片对象
     */
    @Select("SELECT * FROM picture WHERE id = #{id}")
    Picture selectDeletedPicture(@Param("id") Long id);

    /**
     * 查询回收站中超过指定天数的图片
     * @param days 天数
     * @return 图片列表
     */
    @Select("SELECT * FROM picture WHERE isDelete = 1 AND updateTime < DATE_SUB(NOW(), INTERVAL #{days} DAY)")
    List<Picture> selectRecycledPicturesOlderThanDays(@Param("days") int days);

}




