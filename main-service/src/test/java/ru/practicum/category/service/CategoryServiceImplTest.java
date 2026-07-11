package ru.practicum.category.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.category.dto.CategoryDto;
import ru.practicum.category.dto.NewCategoryDto;
import ru.practicum.category.model.Category;
import ru.practicum.category.repository.CategoryRepository;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.exception.ConflictException;
import ru.practicum.exception.NotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {
    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private EventRepository eventRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    void addCategoryShouldThrowWhenNameAlreadyExists() {
        NewCategoryDto dto = new NewCategoryDto("Concerts");

        when(categoryRepository.existsByName("Concerts")).thenReturn(true);

        assertThrows(ConflictException.class, () -> categoryService.addCategory(dto));
    }

    @Test
    void updateCategoryShouldChangeName() {
        Category category = new Category(1L, "Old");
        CategoryDto dto = new CategoryDto(null, "New");

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByNameAndIdNot("New", 1L)).thenReturn(false);

        CategoryDto actual = categoryService.updateCategory(1L, dto);

        assertEquals("New", actual.getName());
        assertEquals("New", category.getName());
    }

    @Test
    void deleteCategoryShouldThrowWhenCategoryIsUsedByEvent() {
        when(categoryRepository.existsById(1L)).thenReturn(true);
        when(eventRepository.existsByCategoryId(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> categoryService.deleteCategory(1L));
    }

    @Test
    void getCategoryShouldThrowWhenCategoryNotFound() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> categoryService.getCategory(1L));
    }

    @Test
    void deleteCategoryShouldDeleteWhenCategoryIsFree() {
        when(categoryRepository.existsById(1L)).thenReturn(true);
        when(eventRepository.existsByCategoryId(1L)).thenReturn(false);

        categoryService.deleteCategory(1L);

        verify(categoryRepository).deleteById(1L);
    }
}
