package ru.practicum.compilation.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.comment.service.CommentCountService;
import ru.practicum.common.OffsetPageRequest;
import ru.practicum.compilation.CompilationMapper;
import ru.practicum.compilation.dto.CompilationDto;
import ru.practicum.compilation.dto.NewCompilationDto;
import ru.practicum.compilation.dto.UpdateCompilationRequest;
import ru.practicum.compilation.model.Compilation;
import ru.practicum.compilation.repository.CompilationRepository;
import ru.practicum.event.model.Event;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.exception.NotFoundException;
import ru.practicum.stats.MainStatsClient;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CompilationServiceImpl implements CompilationService {
    private final CompilationRepository compilationRepository;
    private final EventRepository eventRepository;
    private final MainStatsClient statsClient;
    private final CommentCountService commentCountService;

    @Override
    @Transactional
    public CompilationDto addCompilation(NewCompilationDto newCompilationDto) {
        Compilation compilation = CompilationMapper.toEntity(newCompilationDto);
        compilation.setEvents(getEventsByIds(newCompilationDto.getEvents()));
        Compilation savedCompilation = compilationRepository.save(compilation);
        log.info("Подборка создана: id={}", savedCompilation.getId());
        return CompilationMapper.toDto(
                savedCompilation,
                getViews(savedCompilation),
                getCommentsCount(savedCompilation)
        );
    }

    @Override
    @Transactional
    public void deleteCompilation(Long compId) {
        if (!compilationRepository.existsById(compId)) {
            throw new NotFoundException("Подборка с id=" + compId + " не найдена");
        }
        compilationRepository.deleteById(compId);
        log.info("Подборка удалена: id={}", compId);
    }

    @Override
    @Transactional
    public CompilationDto updateCompilation(Long compId, UpdateCompilationRequest request) {
        Compilation compilation = getCompilationEntity(compId);
        if (request.getTitle() != null) {
            compilation.setTitle(request.getTitle());
        }
        if (request.getPinned() != null) {
            compilation.setPinned(request.getPinned());
        }
        if (request.getEvents() != null) {
            compilation.setEvents(getEventsByIds(request.getEvents()));
        }
        log.info("Подборка обновлена: id={}", compId);
        return CompilationMapper.toDto(compilation, getViews(compilation), getCommentsCount(compilation));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompilationDto> getCompilations(Boolean pinned, int from, int size) {
        OffsetPageRequest page = new OffsetPageRequest(from, size, Sort.by("id").ascending());
        List<Compilation> compilations = pinned == null
                ? compilationRepository.findAll(page).getContent()
                : compilationRepository.findAllByPinned(pinned, page);
        Map<Long, Long> views = getViews(compilations);
        Map<Long, Long> commentsCount = getCommentsCount(compilations);
        return compilations.stream()
                .map(compilation -> CompilationMapper.toDto(compilation, views, commentsCount))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CompilationDto getCompilation(Long compId) {
        Compilation compilation = getCompilationEntity(compId);
        return CompilationMapper.toDto(compilation, getViews(compilation), getCommentsCount(compilation));
    }

    private Compilation getCompilationEntity(Long compId) {
        return compilationRepository.findById(compId)
                .orElseThrow(() -> new NotFoundException("Подборка с id=" + compId + " не найдена"));
    }

    private Set<Event> getEventsByIds(Set<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<Event> events = eventRepository.findAllByIdIn(eventIds);
        if (events.size() != eventIds.size()) {
            throw new NotFoundException("Одно или несколько событий для подборки не найдены");
        }
        return new LinkedHashSet<>(events);
    }

    private Map<Long, Long> getViews(Compilation compilation) {
        return statsClient.getViewsByEventIds(compilation.getEvents()
                .stream()
                .map(Event::getId)
                .toList());
    }

    private Map<Long, Long> getViews(List<Compilation> compilations) {
        return statsClient.getViewsByEventIds(compilations.stream()
                .flatMap(compilation -> compilation.getEvents().stream())
                .map(Event::getId)
                .toList());
    }

    private Map<Long, Long> getCommentsCount(Compilation compilation) {
        return commentCountService.getPublishedCommentsCount(compilation.getEvents()
                .stream()
                .map(Event::getId)
                .toList());
    }

    private Map<Long, Long> getCommentsCount(List<Compilation> compilations) {
        return commentCountService.getPublishedCommentsCount(compilations.stream()
                .flatMap(compilation -> compilation.getEvents().stream())
                .map(Event::getId)
                .toList());
    }
}
