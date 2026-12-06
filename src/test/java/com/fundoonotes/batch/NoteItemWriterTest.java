package com.fundoonotes.batch;

import com.fundoonotes.entity.Note;
import com.fundoonotes.repository.NoteRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Excel Item Writer - Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the batch writer that persists processed notes and invalidates the
 * note caches. Verifies chunk persistence, empty chunk handling, cache
 * eviction timing after commit, and propagation of repository failures.
 */

@ExtendWith(MockitoExtension.class)
class NoteItemWriterTest {

    // Mock repository used by the writer.
    @Mock
    private NoteRepository noteRepository;

    // Mock cache manager used to invalidate note caches.
    @Mock
    private CacheManager cacheManager;

    // Mock caches cleared after a successful write.
    @Mock
    private Cache activeNotes;

    @Mock
    private Cache archivedNotes;

    @Mock
    private Cache trashedNotes;

    @Mock
    private Cache noteById;

    // Writer under test.
    private NoteItemWriter writer;

    // Creates the writer with the mocked dependencies.
    @BeforeEach
    void setUp() {

        writer = new NoteItemWriter(noteRepository, cacheManager);
    }

    // Clears any manually managed transaction synchronization state.
    @AfterEach
    void tearDown() {

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }

        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    // Builds a note with the supplied title.
    private Note note(String title) {

        Note note = new Note();
        note.setTitle(title);
        return note;
    }

    // Builds a chunk from the supplied notes.
    private Chunk<Note> chunk(Note... notes) {

        return new Chunk<>(List.of(notes));
    }

    // Stubs the cache manager so every note cache is resolvable.
    private void stubAllCaches() {

        when(cacheManager.getCache("activeNotes")).thenReturn(activeNotes);
        when(cacheManager.getCache("archivedNotes")).thenReturn(archivedNotes);
        when(cacheManager.getCache("trashedNotes")).thenReturn(trashedNotes);
        when(cacheManager.getCache("noteById")).thenReturn(noteById);
    }

    // Tests that a single note is persisted through saveAll.
    @Test
    void savesSingleNote() {

        writer.write(chunk(note("Imported")));

        verify(noteRepository).saveAll(anyList());
    }

    // Tests that the repository is invoked exactly once per chunk.
    @Test
    void savesChunkOnce() {

        writer.write(chunk(note("One"), note("Two"), note("Three")));

        verify(noteRepository, times(1)).saveAll(anyList());
    }

    // Tests that all chunk items are forwarded to the repository.
    @Test
    void forwardsAllChunkItems() {

        Note first = note("First");
        Note second = note("Second");

        writer.write(chunk(first, second));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Note>> captor = ArgumentCaptor.forClass(List.class);

        verify(noteRepository).saveAll(captor.capture());

        assertEquals(2, captor.getValue().size());
        assertEquals("First", captor.getValue().get(0).getTitle());
        assertEquals("Second", captor.getValue().get(1).getTitle());
    }

    // Tests that an empty chunk is ignored without saving or evicting.
    @Test
    void emptyChunkSkipsSaveAndCacheWork() {

        writer.write(new Chunk<>(List.of()));

        verifyNoInteractions(noteRepository, cacheManager);
    }

    // Tests that repository failures propagate to the batch framework.
    @Test
    void propagatesRepositoryFailure() {

        when(noteRepository.saveAll(anyList()))
                .thenThrow(new IllegalStateException("database down"));

        assertThrows(IllegalStateException.class,
                () -> writer.write(chunk(note("Failing"))));

        // Caches must not be cleared when the database write fails.
        verifyNoInteractions(cacheManager);
    }

    // Tests that every note cache is cleared when no transaction is active.
    @Test
    void clearsAllCachesWhenNoTransactionIsActive() {

        stubAllCaches();

        writer.write(chunk(note("Imported")));

        verify(activeNotes).clear();
        verify(archivedNotes).clear();
        verify(trashedNotes).clear();
        verify(noteById).clear();
        verify(noteRepository).saveAll(anyList());
    }

    // Tests that caches are cleared only after an active transaction commits.
    @Test
    void evictsCachesAfterCommitWhenTransactionIsActive() {

        stubAllCaches();

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);

        writer.write(chunk(note("Imported")));

        // The cache must remain untouched until the transaction commits.
        verify(cacheManager, never()).getCache(anyString());

        for (TransactionSynchronization synchronization :
                TransactionSynchronizationManager.getSynchronizations()) {
            synchronization.afterCommit();
        }

        verify(activeNotes).clear();
        verify(archivedNotes).clear();
        verify(trashedNotes).clear();
        verify(noteById).clear();
    }

    // Tests that a missing cache bean is ignored instead of failing.
    @Test
    void skipsCachesThatAreNotConfigured() {

        when(cacheManager.getCache("activeNotes")).thenReturn(activeNotes);

        writer.write(chunk(note("Imported")));

        verify(activeNotes).clear();
        verify(noteRepository).saveAll(anyList());
    }
}
