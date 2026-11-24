package com.garagemanager.service;

import com.garagemanager.model.Part;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PartServiceTest {

    private static Part withCategory(String c) {
        Part p = new Part();
        p.setCategory(c);
        return p;
    }

    @Test void categoriesAreDistinctSortedAndWithoutBlanks() {
        List<Part> parts = List.of(withCategory("Freinage"), withCategory(null), withCategory("filtration"),
                withCategory("Freinage"), withCategory(" "));
        assertEquals(List.of("filtration", "Freinage"), PartService.categoriesOf(parts));
    }
}
