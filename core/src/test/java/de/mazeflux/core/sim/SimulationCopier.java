package de.mazeflux.core.sim;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import de.mazeflux.core.level.GridPosition;
import de.mazeflux.core.level.TileMap;
import de.mazeflux.core.level.TileType;

/**
 * Test helper: deep copy of a running {@link GameSimulation}, so a
 * test player can try out moves on copies without touching the real
 * game. Mutable state (actors, item sets, the shared enemy random
 * source) is copied, immutable state (map, settings, positions) is
 * shared. Objects are created through their regular constructors and
 * then have all fields overwritten.
 */
final class SimulationCopier {

    private static final Map<Class<?>, Field[]> FIELDS = new ConcurrentHashMap<>();
    private static final TileMap DUMMY_MAP = new TileMap(new TileType[][] {{TileType.FLOOR}});
    private static final GridPosition ORIGIN = new GridPosition(0, 0);

    private SimulationCopier() {
    }

    static GameSimulation copy(GameSimulation simulation) {
        return (GameSimulation) copy(simulation, new IdentityHashMap<>());
    }

    private static Object copy(Object original, IdentityHashMap<Object, Object> copies) {
        if (original == null) {
            return null;
        }
        Object done = copies.get(original);
        if (done != null) {
            return done;
        }
        Class<?> type = original.getClass();
        Object result;
        if (original instanceof Random) {
            result = copyRandom((Random) original);
        } else if (type == HashSet.class) {
            result = new HashSet<>((HashSet<?>) original);
        } else if (type == ArrayList.class) {
            List<Object> list = new ArrayList<>();
            copies.put(original, list);
            for (Object element : (List<?>) original) {
                list.add(copy(element, copies));
            }
            return list;
        } else if (type == GameSimulation.class) {
            result = new GameSimulation(DUMMY_MAP, ORIGIN);
        } else if (type == PlayerActor.class) {
            result = new PlayerActor(ORIGIN);
        } else if (type == EnemyActor.class) {
            result = new EnemyActor(EnemyType.HUNTER, ORIGIN, ORIGIN, null, EnemyState.SCATTER);
        } else {
            // Immutable or deliberately shared: map, settings, positions,
            // enums, teleport links, event listener.
            return original;
        }
        copies.put(original, result);
        if (type == GameSimulation.class || type == PlayerActor.class
                || type == EnemyActor.class) {
            copyFields(original, result, copies);
        }
        return result;
    }

    private static void copyFields(Object from, Object to, IdentityHashMap<Object, Object> copies) {
        try {
            for (Field field : fields(from.getClass())) {
                Object value = field.get(from);
                field.set(to, field.getType().isPrimitive() ? value : copy(value, copies));
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Field[] fields(Class<?> type) {
        return FIELDS.computeIfAbsent(type, key -> {
            List<Field> result = new ArrayList<>();
            for (Field field : key.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    result.add(field);
                }
            }
            return result.toArray(new Field[0]);
        });
    }

    /** java.util.Random keeps its state private; serialization copies it exactly. */
    private static Random copyRandom(Random random) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
                out.writeObject(random);
            }
            try (ObjectInputStream in = new ObjectInputStream(
                    new ByteArrayInputStream(bytes.toByteArray()))) {
                return (Random) in.readObject();
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }
}
