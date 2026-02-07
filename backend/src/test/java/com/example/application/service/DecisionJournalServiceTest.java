package com.example.application.service;

import com.example.api.dto.DecisionEntryDTO;
import com.example.api.dto.DecisionNoteDTO;
import com.example.domain.entity.DecisionEntry;
import com.example.domain.entity.DecisionNote;
import com.example.domain.repository.DecisionAttributionRepository;
import com.example.domain.repository.DecisionEntryRepository;
import com.example.domain.repository.DecisionNoteRepository;
import com.example.domain.repository.DecisionReplayScenarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DecisionJournalService Tests")
class DecisionJournalServiceTest {

    private DecisionJournalService decisionJournalService;

    @Mock
    private DecisionEntryRepository decisionEntryRepository;
    @Mock
    private DecisionNoteRepository decisionNoteRepository;
    @Mock
    private DecisionAttributionRepository decisionAttributionRepository;
    @Mock
    private DecisionReplayScenarioRepository decisionReplayScenarioRepository;

    @BeforeEach
    void setUp() {
        decisionJournalService = new DecisionJournalService(
            decisionEntryRepository,
            decisionNoteRepository,
            decisionAttributionRepository,
            decisionReplayScenarioRepository);
    }

    @Test
    @DisplayName("Should create decision entry with lock")
    void testCreateEntry() {
        DecisionEntry saved = DecisionEntry.builder()
            .id(1L)
            .timestamp(LocalDateTime.now())
            .locked(true)
            .build();
        when(decisionEntryRepository.save(any(DecisionEntry.class))).thenReturn(saved);

        DecisionEntryDTO response = decisionJournalService.createEntry(DecisionEntryDTO.builder().build());

        assertTrue(response.isLocked());
        verify(decisionEntryRepository, times(1)).save(any(DecisionEntry.class));
    }

    @Test
    @DisplayName("Should add note to decision entry")
    void testAddNote() {
        DecisionEntry entry = DecisionEntry.builder().id(2L).build();
        when(decisionEntryRepository.findById(2L)).thenReturn(java.util.Optional.of(entry));
        when(decisionNoteRepository.save(any(DecisionNote.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DecisionNoteDTO request = DecisionNoteDTO.builder().note("Test note").build();
        DecisionNoteDTO response = decisionJournalService.addNote(2L, request);

        assertEquals("Test note", response.getNote());
        verify(decisionNoteRepository, times(1)).save(any(DecisionNote.class));
    }
}
