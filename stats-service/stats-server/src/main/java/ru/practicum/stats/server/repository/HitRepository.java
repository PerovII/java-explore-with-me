package ru.practicum.stats.server.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.stats.dto.ViewStatsDto;
import ru.practicum.stats.server.model.Hit;

import java.time.LocalDateTime;
import java.util.List;

public interface HitRepository extends JpaRepository<Hit, Long> {
    @Query("""
            select new ru.practicum.stats.dto.ViewStatsDto(h.app, h.uri, count(h.ip))
            from Hit h
            where h.timestamp >= :start and h.timestamp <= :end
            group by h.app, h.uri
            order by count(h.ip) desc
            """)
    List<ViewStatsDto> findStats(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            select new ru.practicum.stats.dto.ViewStatsDto(h.app, h.uri, count(distinct h.ip))
            from Hit h
            where h.timestamp >= :start and h.timestamp <= :end
            group by h.app, h.uri
            order by count(distinct h.ip) desc
            """)
    List<ViewStatsDto> findUniqueStats(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            select new ru.practicum.stats.dto.ViewStatsDto(h.app, h.uri, count(h.ip))
            from Hit h
            where h.timestamp >= :start and h.timestamp <= :end and h.uri in :uris
            group by h.app, h.uri
            order by count(h.ip) desc
            """)
    List<ViewStatsDto> findStatsByUris(@Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end,
                                        @Param("uris") List<String> uris);

    @Query("""
            select new ru.practicum.stats.dto.ViewStatsDto(h.app, h.uri, count(distinct h.ip))
            from Hit h
            where h.timestamp >= :start and h.timestamp <= :end and h.uri in :uris
            group by h.app, h.uri
            order by count(distinct h.ip) desc
            """)
    List<ViewStatsDto> findUniqueStatsByUris(@Param("start") LocalDateTime start,
                                              @Param("end") LocalDateTime end,
                                              @Param("uris") List<String> uris);
}
