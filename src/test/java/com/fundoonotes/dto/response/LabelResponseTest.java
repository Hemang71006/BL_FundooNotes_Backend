package com.fundoonotes.dto.response;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Label Management - Response DTO Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the LabelResponse DTO returned by the labels API.
 * Verifies that the all-args constructor sets all fields and that each
 * getter returns the correct value.
 */

class LabelResponseTest {

    // Tests that the all-args constructor sets all fields correctly.
    @Test
    void constructorSetsAllFields() {

        LabelResponse response = new LabelResponse(1L, "Work", "#ff0000");

        assertEquals(1L, response.getId());
        assertEquals("Work", response.getName());
        assertEquals("#ff0000", response.getColor());
    }

    // Tests that the id getter returns the assigned value.
    @Test
    void getIdReturnsAssignedValue() {

        LabelResponse response = new LabelResponse(42L, "Work", "#ff0000");

        assertEquals(42L, response.getId());
    }

    // Tests that the name getter returns the assigned value.
    @Test
    void getNameReturnsAssignedValue() {

        LabelResponse response = new LabelResponse(1L, "Personal", null);

        assertEquals("Personal", response.getName());
    }

    // Tests that the color getter returns the assigned value.
    @Test
    void getColorReturnsAssignedValue() {

        LabelResponse response = new LabelResponse(1L, "Work", "#00ff00");

        assertEquals("#00ff00", response.getColor());
    }

    // Tests that a null color is returned as null.
    @Test
    void nullColorIsReturnedAsNull() {

        LabelResponse response = new LabelResponse(1L, "Work", null);

        assertNull(response.getColor());
    }
}
