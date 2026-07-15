package com.lex3d.ultimatezootaming.zones;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Detection AUTOMATIQUE d'un enclos physique, quelle que soit sa forme ET quel
 * que soit le MATERIAU des murs (terre, gres, pierre, cloture, muret...).
 *
 * Principe : flood fill horizontal (BFS) sur les cases OU L'ON PEUT SE TENIR
 * DEBOUT (sol solide + 2 blocs d'air au-dessus). La propagation s'arrete
 * naturellement partout ou l'on ne peut pas marcher :
 *   - un mur (peu importe la matiere : des que c'est haut/plein, pas d'air pour
 *     les pieds -> barriere)
 *   - une cloture / un portillon / un muret (hitbox haute -> pas traversable)
 *   - un denivele de plus d'1 bloc (falaise ou fosse)
 *   - le vide / l'eau profonde
 *
 * On suit les pentes douces (+-1 bloc) comme le pathfinding des mobs, donc un
 * enclos avec un sol vallonne marche aussi.
 *
 * Si l'enclos fuit (trou dans le mur), le fill s'echappe et depasse la limite
 * de securite -> echec explicite = detecteur de fuites.
 */
public class EnclosureScanner {

    public static final int MAX_COLUMNS = 4096;

    public static Optional<Set<Long>> scan(ServerLevel level, BlockPos clickedFloor) {
        // Point de depart : la case marchable au niveau (ou juste au-dessus) du clic
        BlockPos start = findStandable(level, clickedFloor.above());
        if (start == null) {
            // clic sur un mur/bloc plein : essaie la case juste au-dessus
            start = findStandable(level, clickedFloor.above(2));
            if (start == null) return Optional.empty();
        }

        Set<Long> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(start.asLong());
        queue.add(start);

        while (!queue.isEmpty()) {
            if (visited.size() > MAX_COLUMNS) return Optional.empty(); // enclos ouvert / trop grand
            BlockPos standable = queue.poll();

            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos neighborColumn = standable.relative(dir);
                // On teste la case voisine au meme niveau, puis +1 (monter) puis -1 (descendre)
                BlockPos neighbor = findStandableNear(level, neighborColumn, standable.getY());
                if (neighbor == null) continue; // mur / cloture / falaise : barriere naturelle

                if (visited.add(neighbor.asLong())) {
                    queue.add(neighbor);
                }
            }
        }
        // On stocke la position du SOL (une case sous les pieds) pour ZooZone
        Set<Long> floor = new HashSet<>();
        for (long packed : visited) {
            floor.add(BlockPos.of(packed).below().asLong());
        }
        return Optional.of(floor);
    }

    /**
     * Peut-on se tenir debout ici ? (pieds = feet, sol = feet.below()).
     * Sol solide au-dessus duquel il y a 2 blocs traversables (air).
     */
    private static BlockPos findStandable(ServerLevel level, BlockPos feet) {
        BlockPos floor = feet.below();
        BlockState floorState = level.getBlockState(floor);
        if (!floorState.isFaceSturdy(level, floor, Direction.UP)) return null;
        if (!isWalkThrough(level, feet) || !isWalkThrough(level, feet.above())) return null;
        return feet;
    }

    /**
     * Cherche une case ou se tenir dans la colonne voisine, en tolerant une marche
     * de +-1 bloc (comme un mob). Renvoie la position des pieds, ou null si bloque.
     */
    private static BlockPos findStandableNear(ServerLevel level, BlockPos column, int refY) {
        for (int dy : new int[]{0, 1, -1}) {
            BlockPos feet = new BlockPos(column.getX(), refY + dy, column.getZ());
            BlockPos res = findStandable(level, feet);
            if (res != null) return res;
        }
        return null;
    }

    /** Traversable a pied : pas de collision ET pas une barriere basse (cloture/muret). */
    private static boolean isWalkThrough(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(BlockTags.FENCES) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.WALLS)) {
            return false; // hitbox haute : infranchissable meme si techniquement "non plein"
        }
        return state.getCollisionShape(level, pos).isEmpty();
    }
}
