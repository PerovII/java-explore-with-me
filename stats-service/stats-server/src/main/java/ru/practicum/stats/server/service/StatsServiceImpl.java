package ru.practicum.stats.server.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.stats.dto.EndpointHitDto;
import ru.practicum.stats.dto.ViewStatsDto;
import ru.practicum.stats.server.exception.InvalidDateRangeException;
import ru.practicum.stats.server.mapper.HitMapper;
import ru.practicum.stats.server.repository.HitRepository;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {
    private final HitRepository hitRepository;

    @Override
    @Transactional
    public void saveHit(EndpointHitDto hit) {
        hitRepository.save(HitMapper.toEntity(hit));
        log.info("Обращение сохранено: app={}, uri={}, ip={}", hit.getApp(), hit.getUri(), hit.getIp());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ViewStatsDto> getStats(LocalDateTime start, LocalDateTime end, List<String> uris, boolean unique) {
        if (start.isAfter(end)) {
            throw new InvalidDateRangeException("Дата начала не может быть позже даты окончания");
        }

        boolean filterByUris = uris != null && !uris.isEmpty();

        if (unique && filterByUris) {
            return hitRepository.findUniqueStatsByUris(start, end, uris);
        }
        if (unique) {
            return hitRepository.findUniqueStats(start, end);
        }
        if (filterByUris) {
            return hitRepository.findStatsByUris(start, end, uris);
        }
        return hitRepository.findStats(start, end);
    }
}
