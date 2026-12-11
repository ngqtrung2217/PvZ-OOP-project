package com.pvz.builder;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.pvz.model.plant.PlantFactory;
import com.pvz.model.plant.PlantSpec;
import com.pvz.model.plant.PlantType;

/**
 * Plant IDs as maps store them: the {@link PlantType} names, which are also the keys in
 * plants_spec.json and the {@code allowedPlants} entries in map files.
 * <p>
 * Maps keep plain strings so a map file with an unknown plant is rejected by the builder
 * with a clear message instead of failing inside {@code PlantType.valueOf}.
 */
public final class PlantIds {
    // ★ Nhận xét: ID dạng String giúp file map lạ bị báo lỗi rõ ràng thay vì nổ
    // IllegalArgumentException sâu bên trong — chi tiết phòng lỗi rất chu đáo.
    private PlantIds() {
    }

    /** Every plant the game has, in {@link PlantType} order. */
    public static List<String> all() {
        List<String> ids = new ArrayList<>();
        for (PlantType type : PlantType.values()) {
            ids.add(type.name());
        }
        return List.copyOf(ids);
    }

    /**
     * Plants that damage zombies, read from their specs, so a new attack plant only needs
     * a damage value in plants_spec.json.
     */
    public static Set<String> attackers(PlantFactory factory) {
        Set<String> ids = new LinkedHashSet<>();
        for (PlantType type : PlantType.values()) {
            PlantSpec spec = factory.getSpec(type);
            if (spec.getDamage() > 0) {
                ids.add(type.name());
            }
        }
        return Set.copyOf(ids);
    }

    /** The plant type for a stored ID; the builder has already checked that it exists. */
    public static PlantType toType(String id) {
        return PlantType.valueOf(id);
    }
}
