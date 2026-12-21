package com.campuslostfound.mapper;

import com.campuslostfound.dto.HotLocationView;
import com.campuslostfound.dto.LocationView;
import com.campuslostfound.entity.CampusLocation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface LocationMapper {

    List<LocationView> findEnabledViews();

    List<HotLocationView> findHotLocations(@Param("limit") int limit);

    LocationView findViewById(Long id);

    CampusLocation findById(Long id);

    CampusLocation findByName(String name);

    List<LocationView> search(@Param("keyword") String keyword, @Param("status") Integer status,
                              @Param("offset") int offset, @Param("size") int size);

    long countSearch(@Param("keyword") String keyword, @Param("status") Integer status);

    int insert(CampusLocation location);

    int update(CampusLocation location);

    int deleteById(Long id);

    long countPosts(Long locationId);
}
