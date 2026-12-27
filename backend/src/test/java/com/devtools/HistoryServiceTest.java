package com.devtools;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.devtools.history.HistoryEntry;
import com.devtools.history.HistoryRepository;
import com.devtools.history.HistoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

class HistoryServiceTest {
    private HistoryRepository repository;
    private HistoryService service;

    @BeforeEach
    void setUp() {
        repository = mock(HistoryRepository.class);
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        org.mockito.Mockito.when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        service = new HistoryService(repository, txManager);
    }

    @Test
    void recordSavesEntryAndTrimsOldRows() {
        service.record("base64", "hi", "aGk=");

        ArgumentCaptor<HistoryEntry> saved = ArgumentCaptor.forClass(HistoryEntry.class);
        verify(repository).save(saved.capture());
        assertEquals("base64", saved.getValue().getTool());
        assertEquals("hi", saved.getValue().getInput());
        verify(repository).deleteOldEntries();
    }

    @Test
    void recordClipsVeryLongText() {
        service.record("json", "x".repeat(6000), "ok");

        ArgumentCaptor<HistoryEntry> saved = ArgumentCaptor.forClass(HistoryEntry.class);
        verify(repository).save(saved.capture());
        assertEquals(5001, saved.getValue().getInput().length());
        assertEquals('…', saved.getValue().getInput().charAt(5000));
    }

    @Test
    void recordNeverThrowsWhenDatabaseFails() {
        doThrow(new RuntimeException("db down")).when(repository).save(any());
        assertDoesNotThrow(() -> service.record("json", "{}", "{}"));
    }
}
