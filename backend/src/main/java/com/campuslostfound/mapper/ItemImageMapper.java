package com.campuslostfound.mapper;

import com.campuslostfound.entity.ItemImage;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ItemImageMapper {

    List<ItemImage> findByPostId(Long postId);

    List<ItemImage> findByPostIds(@Param("postIds") List<Long> postIds);

    int insertBatch(@Param("images") List<ItemImage> images);

    int deleteByPostId(Long postId);
}
