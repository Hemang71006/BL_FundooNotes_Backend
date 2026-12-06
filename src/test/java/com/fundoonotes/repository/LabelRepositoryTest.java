package com.fundoonotes.repository;

import com.fundoonotes.entity.Label;
import com.fundoonotes.entity.User;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Label Management - Repository Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests database operations provided by LabelRepository.
 * Covers label persistence, owner-scoped lookup, case-insensitive duplicate
 * detection, name ordering, and deletion.
 */

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class LabelRepositoryTest {

    // Injects the repository under test.
    @Autowired
    private LabelRepository labelRepository;

    // Injects the user repository to create the owning user for labels.
    @Autowired
    private UserRepository userRepository;

    // Creates and persists a user that can own labels.
    private User createUser(String email) {

        User user = new User();
        user.setFirstName("Hemang");
        user.setLastName("Shah");
        user.setEmail(email);
        user.setPassword("encoded-password");
        return userRepository.save(user);
    }

    // Creates and persists a label owned by the given user.
    private Label createLabel(User user, String name) {

        Label label = new Label();
        label.setName(name);
        label.setColor("#ff0000");
        label.setUser(user);
        return labelRepository.save(label);
    }

    // Tests that a label is persisted with an id and its fields.
    @Test
    void saveLabelPersistsIdAndFields() {

        User user = createUser("owner1@example.com");

        Label saved = createLabel(user, "Work");

        assertNotNull(saved.getId());
        assertEquals("Work", saved.getName());
        assertEquals("#ff0000", saved.getColor());
        assertEquals(user.getId(), saved.getUser().getId());
    }

    // Tests that labels are returned in ascending name order.
    @Test
    void findByUser_IdOrderByNameAscReturnsSortedLabels() {

        User user = createUser("owner2@example.com");
        createLabel(user, "Zeta");
        createLabel(user, "Alpha");
        createLabel(user, "Mango");

        List<Label> labels = labelRepository.findByUser_IdOrderByNameAsc(user.getId());

        assertEquals(3, labels.size());
        assertEquals("Alpha", labels.get(0).getName());
        assertEquals("Mango", labels.get(1).getName());
        assertEquals("Zeta", labels.get(2).getName());
    }

    // Tests that a label can be found by id and owner id.
    @Test
    void findByIdAndUser_IdReturnsLabelForOwner() {

        User user = createUser("owner3@example.com");
        Label saved = createLabel(user, "Work");

        Optional<Label> found = labelRepository.findByIdAndUser_Id(saved.getId(), user.getId());

        assertTrue(found.isPresent());
        assertEquals(saved.getId(), found.get().getId());
    }

    // Tests that a label is not found for a different owner.
    @Test
    void findByIdAndUser_IdReturnsEmptyForNonOwner() {

        User owner = createUser("owner4@example.com");
        User other = createUser("other4@example.com");
        Label saved = createLabel(owner, "Work");

        Optional<Label> found = labelRepository.findByIdAndUser_Id(saved.getId(), other.getId());

        assertTrue(found.isEmpty());
    }

    // Tests that duplicate name checks ignore letter case.
    @Test
    void existsByUser_IdAndNameIgnoreCaseIsCaseInsensitive() {

        User user = createUser("owner5@example.com");
        createLabel(user, "Work");

        assertTrue(labelRepository.existsByUser_IdAndNameIgnoreCase(user.getId(), "work"));
        assertFalse(labelRepository.existsByUser_IdAndNameIgnoreCase(user.getId(), "Personal"));
    }

    // Tests that update duplicate checks exclude the label being updated.
    @Test
    void existsByUser_IdAndNameIgnoreCaseAndIdNotExcludesSameLabel() {

        User user = createUser("owner6@example.com");
        Label saved = createLabel(user, "Work");

        assertFalse(labelRepository.existsByUser_IdAndNameIgnoreCaseAndIdNot(
                user.getId(), "work", saved.getId()));

        assertTrue(labelRepository.existsByUser_IdAndNameIgnoreCaseAndIdNot(
                user.getId(), "work", saved.getId() + 999L));
    }

    // Tests that ownership checks are scoped to the given user.
    @Test
    void existsByIdAndUser_IdIsScopedToOwner() {

        User owner = createUser("owner7@example.com");
        User other = createUser("other7@example.com");
        Label saved = createLabel(owner, "Work");

        assertTrue(labelRepository.existsByIdAndUser_Id(saved.getId(), owner.getId()));
        assertFalse(labelRepository.existsByIdAndUser_Id(saved.getId(), other.getId()));
    }

    // Tests that deleting a label removes it from the repository.
    @Test
    void deleteLabelRemovesIt() {

        User user = createUser("owner8@example.com");
        Label saved = createLabel(user, "Work");

        labelRepository.delete(saved);

        assertFalse(labelRepository.existsById(saved.getId()));
    }
}
