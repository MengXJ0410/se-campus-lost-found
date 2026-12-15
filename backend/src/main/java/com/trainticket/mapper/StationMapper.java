package com.trainticket.mapper;

import com.trainticket.entity.Station;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface StationMapper {

    List<Station> findEnabled();

    Station findById(Long id);

    Station findByCode(String code);

    Station findByName(String name);

    int insert(Station station);

    int update(Station station);

    int deleteById(Long id);

    List<Station> search(@Param("keyword") String keyword, @Param("status") Integer status,
                         @Param("offset") int offset, @Param("size") int size);

    long countSearch(@Param("keyword") String keyword, @Param("status") Integer status);

    long countReferences(Long id);
}
