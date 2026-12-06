package com.fundoonotes.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Label Management - Entity Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the Label entity fields and relationships.
 * Verifies that getters and setters work for the id, name, color, and the
 * owning user association.
 */

class LabelTest {

    // Tests that the label id can be assigned and retrieved.
    @Test
    void labelIdCanBeSetAndRetrieved() {

        Label label = new Label();
        label.setId(10L);

        assertEquals(10L, label.getId());
    }

    // Tests that the label name can be assigned and retrieved.
    @Test
    void labelNameCanBeSetAndRetrieved() {

        Label label = new Label();
        label.setName("Work");

        assertEquals("Work", label.getName());
    }

    // Tests that the label color can be assigned and retrieved.
    @Test
    void labelColorCanBeSetAndRetrieved() {

        Label label = new Label();
        label.setColor("#ff0000");

        assertEquals("#ff0000", label.getColor());
    }

    // Tests that the owning user can be assigned and retrieved.
    @Test
    void labelUserCanBeSetAndRetrieved() {

        User user = new User();
        user.setEmail("hemang@example.com");

        Label label = new Label();
        label.setUser(user);

        assertSame(user, label.getUser());
        assertEquals("hemang@example.com", label.getUser().getEmail());
    }

    // Tests that a new label starts with null id, name, and color values.
    @Test
    void newLabelHasNullDefaults() {

        Label label = new Label();

        assertNull(label.getId());
        assertNull(label.getName());
        assertNull(label.getColor());
        assertNull(label.getUser());
    }
}
