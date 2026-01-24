package com.yupi.yupicturebackend.mapper;

import com.yupi.yupicturebackend.model.entity.Space;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
* @author 李鱼皮
* @description 针对表【space(空间)】的数据库操作Mapper
* @createDate 2024-12-18 19:53:34
* @Entity com.yupi.yupicturebackend.model.entity.Space
*/
public interface SpaceMapper extends BaseMapper<Space> {

    /**
     * 根据ID查询空间，不考虑删除状态
     * @param id 空间ID
     * @return 空间信息
     */
    Space selectByIdIgnoreDelete(@Param("id") Long id);

}




