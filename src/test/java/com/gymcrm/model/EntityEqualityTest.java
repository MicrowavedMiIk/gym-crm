package com.gymcrm.model;

import com.gymcrm.TestData;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityEqualityTest {

    @Test
    void entitiesWithTheSameIdAreEqual() {
        Trainer a = TestData.trainer(1L, "A.One", "Yoga");
        Trainer b = TestData.trainer(1L, "B.Two", "Zumba");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, TestData.trainer(2L, "A.One", "Yoga"));
        assertEquals(TestData.trainee(5L, "X.Y"), TestData.trainee(5L, "Z.W"));
    }

    @Test
    void unsavedEntitiesAreOnlyEqualToThemselves() {
        Trainer unsaved = new Trainer();
        Trainee other = new Trainee();

        assertEquals(unsaved, unsaved);
        assertNotEquals(unsaved, new Trainer());
        assertNotEquals(other, new Trainee());
        assertNotEquals(new User(), new User());
        assertFalse(unsaved.equals(null));
        assertFalse(other.equals("text"));
    }

    @Test
    void replacingTrainersWorksWithFreshInstancesOfTheSameRows() {
        Trainee trainee = TestData.trainee(1L, "Nino.Beridze");
        trainee.replaceTrainers(List.of(TestData.trainer(1L, "A.One", "Yoga"), TestData.trainer(2L, "B.Two", "Zumba")));

        trainee.replaceTrainers(List.of(TestData.trainer(2L, "B.Two", "Zumba"), TestData.trainer(3L, "C.Three", "Yoga")));

        Set<Long> ids = new HashSet<>();
        trainee.getTrainers().forEach(t -> ids.add(t.getId()));
        assertEquals(Set.of(2L, 3L), ids);
        assertTrue(trainee.getTrainers().contains(TestData.trainer(3L, "any", "Yoga")));
    }
}
