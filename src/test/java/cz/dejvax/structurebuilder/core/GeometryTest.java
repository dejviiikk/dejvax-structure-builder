package cz.dejvax.structurebuilder.core;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class GeometryTest {
    @Test void allRotationsAreBijectionsInsideRotatedBounds() {
        var size = new Geometry.Size(3, 2, 5);
        for (int turns = -4; turns <= 7; turns++) {
            Set<Geometry.Point> result = new HashSet<>();
            for (int x = 0; x < size.x(); x++) for (int y = 0; y < size.y(); y++) for (int z = 0; z < size.z(); z++) {
                var original = new Geometry.Point(x, y, z);
                var rotated = Geometry.rotate(original, size, turns);
                assertTrue(size.rotated(turns).contains(rotated));
                assertTrue(result.add(rotated));
                assertEquals(original, Geometry.rotate(rotated, size.rotated(turns), -turns));
            }
            assertEquals(size.volume(), result.size());
        }
    }
    @Test void clockwiseRotationMatchesMinecraftAxes() {
        assertEquals(new Geometry.Point(4, 1, 0), Geometry.rotate(new Geometry.Point(0, 1, 0), new Geometry.Size(3, 2, 5), 1));
        assertEquals(new Geometry.Point(0, 1, 2), Geometry.rotate(new Geometry.Point(2, 1, 4), new Geometry.Size(3, 2, 5), 1));
    }
    @Test void rejectsOversizeZeroAndOutOfBoundsStructures() {
        assertThrows(IllegalArgumentException.class, () -> new Geometry.Size(0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Geometry.Size(129, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Geometry.Size(128, 128, 128));
        assertThrows(IllegalArgumentException.class, () -> Geometry.rotate(new Geometry.Point(-1, 0, 0), new Geometry.Size(1, 1, 1), 0));
        assertEquals(32768, new Geometry.Size(32, 32, 32).volume());
    }
    @Test void identifiersCannotEscapeCatalogDirectory() {
        for (String id : List.of("../secret", "a/b", "a\\b", "..", "A", "", "x".repeat(65), "foo.nbt")) assertThrows(IllegalArgumentException.class, () -> Geometry.validId(id));
        assertEquals("village_house-01", Geometry.validId("village_house-01"));
    }
    @Test void offsetOverflowIsDetected() {
        assertThrows(ArithmeticException.class, () -> new Geometry.Point(Integer.MAX_VALUE, 0, 0).add(new Geometry.Point(1, 0, 0)));
    }
}
