package com.campuslostfound.service;

import com.campuslostfound.common.BusinessException;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.HotLocationView;
import com.campuslostfound.dto.LocationRequest;
import com.campuslostfound.dto.LocationView;
import com.campuslostfound.entity.CampusLocation;
import com.campuslostfound.mapper.LocationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 校园地点查询、热门地点与后台维护。
 */
@Service
@RequiredArgsConstructor
public class LocationService {

    private final LocationMapper locationMapper;

    public List<LocationView> listEnabled() {
        return locationMapper.findEnabledViews();
    }

    public List<HotLocationView> hotLocations(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 12);
        return locationMapper.findHotLocations(safeLimit);
    }

    public PageResult<LocationView> search(String keyword, Integer status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = locationMapper.countSearch(kw, status);
        int offset = (safePage - 1) * safeSize;
        List<LocationView> records = total == 0 ? List.of() : locationMapper.search(kw, status, offset, safeSize);
        return PageResult.of(records, total, safePage, safeSize);
    }

    @Transactional(rollbackFor = Exception.class)
    public LocationView create(LocationRequest request) {
        String name = request.getName().trim();
        if (locationMapper.findByName(name) != null) {
            throw BusinessException.conflict("地点名称已存在");
        }
        CampusLocation location = new CampusLocation();
        location.setName(name);
        location.setArea(request.getArea().trim());
        location.setSortOrder(request.getSortOrder());
        location.setStatus(request.getStatus());
        locationMapper.insert(location);
        return locationMapper.findViewById(location.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public LocationView update(Long id, LocationRequest request) {
        CampusLocation existing = requireLocation(id);
        String name = request.getName().trim();
        CampusLocation sameName = locationMapper.findByName(name);
        if (sameName != null && !sameName.getId().equals(id)) {
            throw BusinessException.conflict("地点名称已存在");
        }
        existing.setName(name);
        existing.setArea(request.getArea().trim());
        existing.setSortOrder(request.getSortOrder());
        existing.setStatus(request.getStatus());
        locationMapper.update(existing);
        return locationMapper.findViewById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireLocation(id);
        if (locationMapper.countPosts(id) > 0) {
            throw BusinessException.conflict("该地点下存在失物/招领信息，无法删除，可改为停用");
        }
        locationMapper.deleteById(id);
    }

    public CampusLocation requireEnabled(Long id) {
        CampusLocation location = requireLocation(id);
        if (!Integer.valueOf(1).equals(location.getStatus())) {
            throw BusinessException.badRequest("所选校园地点已停用");
        }
        return location;
    }

    private CampusLocation requireLocation(Long id) {
        CampusLocation location = locationMapper.findById(id);
        if (location == null) {
            throw BusinessException.notFound("校园地点不存在");
        }
        return location;
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
