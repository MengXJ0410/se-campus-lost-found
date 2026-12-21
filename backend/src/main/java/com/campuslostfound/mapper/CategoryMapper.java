package com.campuslostfound.mapper;

import com.campuslostfound.dto.CategoryView;
import com.campuslostfound.entity.Category;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CategoryMapper {

    List<CategoryView> findEnabledViews();

    CategoryView findViewById(Long id);

    Category findById(Long id);

    Category findByName(String name);

    List<CategoryView> search(@Param("keyword") String keyword, @Param("status") Integer status,
                              @Param("offset") int offset, @Param("size") int size);

    long countSearch(@Param("keyword") String keyword, @Param("status") Integer status);

    int insert(Category category);

    int update(Category category);

    int deleteById(Long id);

    long countPosts(Long categoryId);
}
