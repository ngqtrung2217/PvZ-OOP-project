package com.pvz.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.pvz.model.plant.PlantFactory;
import com.pvz.model.plant.PlantType;

class PlantIdsTest {

    @Test
    void allListsEveryPlantTypeName() {
        assertEquals(PlantType.values().length, PlantIds.all().size());
        assertTrue(PlantIds.all().containsAll(LevelDirector.PLANTS_USED),
                "Built-in levels may only use plants the game has");
    }

    @Test
    void attackersAreThePlantsWithDamage() {
        assertEquals(Set.of("PEASHOOTER", "SNOW_PEA", "CHERRY_BOMB"),
                PlantIds.attackers(new PlantFactory()));
    }

    @Test
    void toTypeMapsAStoredIdBackToItsType() {
        assertEquals(PlantType.LILY_PAD, PlantIds.toType("LILY_PAD"));
    }
}
