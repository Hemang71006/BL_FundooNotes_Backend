package com.fundoonotes.batch;

import com.fundoonotes.entity.Note;
import com.fundoonotes.repository.NoteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Spring Batch - Note Item Writer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the batch writer that persists imported notes.
 * Verifies empty chunk handling, repository persistence, and eviction of all
 * note-related caches without an active transaction.
 */

@ExtendWith(MockitoExtension.class)
class NoteItemWriterTest {

    // Mock repository used by the writer.
    @Mock
    private NoteRepository noteRepository;

    // Mock cache manager used for eviction.
    @Mock
    private CacheManager cacheManager;

    // Mock cache returned for each cache name.
    @Mock
    private Cache cache;

    // Writer under test.
    private NoteItemWriter writer;

    // Creates the writer with mocked dependencies.
    @BeforeEach
    void setUp() {

        writer = new NoteItemWriter(noteRepository, cacheManager);
    }

    // Builds a chunk containing the supplied notes.
    private Chunk<Note> chunk(Note... notes) {

        return new Chunk<>(List.of(notes));
    }

    // Tests that an empty chunk skips persistence and cache work.
    @Test
    void writeSkipsEmptyChunk() {

        writer.write(new Chunk<>(List.of()));

        verifyNoInteractions(noteRepository, cacheManager);
    }

    // Tests that a null chunk is ignored.
    @Test
    void writeSkipsNullChunk() {

        writer.write(null);

        verifyNoInteractions(noteRepository, cacheManager);
    }

    // Tests that all notes in a chunk are saved.
    @Test
    void writeSavesChunkItems() {

        Note note = new Note();
        note.setTitle("Imported");

        writer.write(chunk(note));

        verify(noteRepository).saveAll(anyList());
    }

    // Tests that all note caches are cleared after a write.
    @Test
    void writeClearsNoteCaches() {

        when(cacheManager.getCache(anyString())).thenReturn(cache);

        writer.write(chunk(new Note()));

        verify(cacheManager).getCache("activeNotes");
        verify(cacheManager).getCache("archivedNotes");
        verify(cacheManager).getCache("trashedNotes");
        verify(cacheManager).getCache("noteById");
        verify(cache, times(4)).clear();
    }

    // Tests that missing caches are safely skipped.
    @Test
    void writeIgnoresMissingCaches() {

        when(cacheManager.getCache(anyString())).thenReturn(null);

        writer.write(chunk(new Note()));

        verify(noteRepository).saveAll(anyList());
    }

    // Tests that a chunk with multiple notes is saved once.
    @Test
    void writeSavesMultipleNotesOnce() {

        writer.write(chunk(new Note(), new Note(), new Note()));

        verify(noteRepository, times(1)).saveAll(anyList());
    }
}
