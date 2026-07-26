package ru.practicum.compilation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import ru.practicum.compilation.dto.CompilationDto;
import ru.practicum.compilation.dto.NewCompilationDto;
import ru.practicum.compilation.model.Compilation;
import ru.practicum.event.EventMapper;

import java.util.Map;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class CompilationMapper {
    public static Compilation toEntity(NewCompilationDto dto) {
        Compilation compilation = new Compilation();
        compilation.setTitle(dto.getTitle());
        compilation.setPinned(dto.getPinned() != null && dto.getPinned());
        return compilation;
    }

    public static CompilationDto toDto(Compilation compilation,
                                       Map<Long, Long> views,
                                       Map<Long, Long> commentsCount) {
        CompilationDto dto = new CompilationDto();
        dto.setId(compilation.getId());
        dto.setTitle(compilation.getTitle());
        dto.setPinned(compilation.getPinned());
        dto.setEvents(compilation.getEvents()
                .stream()
                .map(event -> EventMapper.toShortDto(
                        event,
                        views.getOrDefault(event.getId(), 0L),
                        commentsCount.getOrDefault(event.getId(), 0L)
                ))
                .toList());
        return dto;
    }
}
