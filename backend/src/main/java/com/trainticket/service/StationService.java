package com.trainticket.service;

import com.trainticket.common.BusinessException;
import com.trainticket.common.PageResult;
import com.trainticket.dto.StationRequest;
import com.trainticket.entity.Station;
import com.trainticket.mapper.StationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * 车站查询与后台维护。
 */
@Service
@RequiredArgsConstructor
public class StationService {

    private final StationMapper stationMapper;

    public List<Station> listEnabled() {
        return stationMapper.findEnabled();
    }

    public PageResult<Station> search(String keyword, Integer status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = stationMapper.countSearch(kw, status);
        int offset = (safePage - 1) * safeSize;
        List<Station> records = total == 0 ? List.of() : stationMapper.search(kw, status, offset, safeSize);
        return PageResult.of(records, total, safePage, safeSize);
    }

    @Transactional(rollbackFor = Exception.class)
    public Station create(StationRequest request) {
        String code = request.getCode().trim().toUpperCase(Locale.ROOT);
        String name = request.getName().trim();
        if (stationMapper.findByCode(code) != null) {
            throw BusinessException.conflict("车站代码已存在");
        }
        if (stationMapper.findByName(name) != null) {
            throw BusinessException.conflict("车站名称已存在");
        }
        Station station = new Station();
        station.setCode(code);
        station.setName(name);
        station.setCity(request.getCity().trim());
        station.setProvince(request.getProvince().trim());
        station.setStatus(request.getStatus());
        stationMapper.insert(station);
        return stationMapper.findById(station.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public Station update(Long id, StationRequest request) {
        Station existing = stationMapper.findById(id);
        if (existing == null) {
            throw BusinessException.notFound("车站不存在");
        }
        String code = request.getCode().trim().toUpperCase(Locale.ROOT);
        String name = request.getName().trim();
        Station sameCode = stationMapper.findByCode(code);
        if (sameCode != null && !sameCode.getId().equals(id)) {
            throw BusinessException.conflict("车站代码已存在");
        }
        Station sameName = stationMapper.findByName(name);
        if (sameName != null && !sameName.getId().equals(id)) {
            throw BusinessException.conflict("车站名称已存在");
        }
        existing.setCode(code);
        existing.setName(name);
        existing.setCity(request.getCity().trim());
        existing.setProvince(request.getProvince().trim());
        existing.setStatus(request.getStatus());
        stationMapper.update(existing);
        return stationMapper.findById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Station existing = stationMapper.findById(id);
        if (existing == null) {
            throw BusinessException.notFound("车站不存在");
        }
        if (stationMapper.countReferences(id) > 0) {
            throw BusinessException.conflict("该车站已被列车或发车计划引用，无法删除，可改为停用");
        }
        stationMapper.deleteById(id);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
