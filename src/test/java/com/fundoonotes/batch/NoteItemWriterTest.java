package com.fundoonotes.batch;

import com.fundoonotes.entity.Note;
import com.fundoonotes.repository.NoteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.batch.infrastructure.item.Chunk;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Excel Item Writer - Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the batch writer that persists processed notes.
 * Verifies chunk persistence, single save invocation, exact item forwarding,
 * empty chunk handling, and propagation of repository failures.
 */

@ExtendWith(MockitoExtension.class)
class NoteItemWriterTest {

    // Mock repository used by the writer.
    @Mock
    private NoteRepository noteRepository;

    // Writer under test.
    private NoteItemWriter writer;

    // Creates the writer with the mocked repository.
    @BeforeEach
    void setUp() {

        writer = new NoteItemWriter(noteRepository);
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

    // Tests that an empty chunk results in a single empty save call.
    @Test
    void handlesEmptyChunk() {

        writer.write(new Chunk<>(List.of()));

        verify(noteRepository).saveAll(List.of());
    }

    // Tests that repository failures propagate to the batch framework.
    @Test
    void propagatesRepositoryFailure() {

        when(noteRepository.saveAll(anyList()))
                .thenThrow(new IllegalStateException("database down"));

        assertThrows(IllegalStateException.class,
                () -> writer.write(chunk(note("Failing"))));
    }
}
