package campaignreporter;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import arc.struct.Seq;
import mindustry.core.World;
import mindustry.gen.Building;
import mindustry.io.SaveIO;
import mindustry.io.SaveVersion;
import mindustry.type.Sector;
import mindustry.world.Tile;
import mindustry.Vars;

public final class ScanPlanet {
    // class that avoids World lifecycle events; purely for inspecting saved sector state
    private static final class IsolatedWorld extends World {
        @Override
        public void beginMapLoad() {
            setGenerating(true);
        }

        @Override
        public void endMapLoad() {
            setGenerating(false);
        }
    }

    private static final IsolatedWorld isolatedWorld = new IsolatedWorld();

    private static void skipRegion(DataInputStream stream) throws IOException {
        int remaining = stream.readInt();
        byte[] buffer = new byte[8192];

        while (remaining > 0) {
            int read = stream.read(buffer, 0, Math.min(buffer.length, remaining));
            if (read < 0) { throw new IOException("Unexpected end of save file"); }

            remaining -= read;
        }
    }

    public static void forEachTile(Sector targetSector, BiConsumer<Tile, Sector> consumer) {
        Objects.requireNonNull(consumer);

        var currentSector = Vars.state.getSector();

        if (targetSector == null || targetSector == currentSector) {
            Vars.world.tiles.eachTile(tile -> {
                if (!tile.isCenter() || tile.build == null) return;

                consumer.accept(tile, currentSector);
            });
        }

        if (targetSector == null || targetSector != currentSector) {
            var savedSectors = targetSector == null ? currentSector.planet.sectors : Seq.with(targetSector);

            savedSectors.each(s -> {
                if (s == currentSector) return;
                if (!s.hasBase() || s.save == null) return;

                var realWorld = Vars.world;
                Vars.world = isolatedWorld;
                var context = isolatedWorld.makeSectorContext(s);

                try (var stream = SaveIO.getStream(s.save.file)) {
                    SaveIO.readHeader(stream);

                    int version = stream.readInt();
                    SaveVersion saveVersion = SaveIO.versions.get(version);

                    if (saveVersion == null) { throw new IOException("Unknown save version: " + version); }

                    // Skip meta region.
                    skipRegion(stream);

                    // Save versions >= 12 have a data-patches region.
                    if (version >= 12) { skipRegion(stream); }

                    // Read the content mapping.
                    int contentLength = stream.readInt();
                    byte[] contentData = new byte[contentLength];
                    stream.readFully(contentData);

                    saveVersion.readContentHeader(new DataInputStream(new ByteArrayInputStream(contentData)));

                    // Read the map region into memory, then let SaveVersion deserialize it.
                    int mapLength = stream.readInt();
                    byte[] mapData = new byte[mapLength];
                    stream.readFully(mapData);

                    saveVersion.readMap(new DataInputStream(new ByteArrayInputStream(mapData)), context);

                    isolatedWorld.tiles.eachTile(tile -> {
                        if (!tile.isCenter()) return;

                        consumer.accept(tile, s);
                    });

                } catch (IOException e) {
                    throw new RuntimeException("Failed to inspect sector save: " + s, e);
                } finally { Vars.world = realWorld; }
            });
        }
    }

    public static <A> Seq<A> scanTiles(Sector targetSector, BiFunction<Tile, Sector, A> scanner) {
        Objects.requireNonNull(scanner);
        var result = new Seq<A>();
        forEachTile(targetSector, (tile, parentSector) -> {
            var data = scanner.apply(tile, parentSector);
            if (data != null) { result.add(data); }
        });
        return result;
    }

    public static void forEachBuilding(Sector targetSector, BiConsumer<Building, Sector> consumer) {
        Objects.requireNonNull(consumer);
        // TODO iterate over buldings directly, not via tiles
        forEachTile(targetSector, (tile, parentSector) -> {
            if (!tile.isCenter() || tile.build == null) return;
            consumer.accept(tile.build, parentSector);
        });
    }

    public static <A> Seq<A> scanBuildings(BiFunction<Building, Sector, A> scanner) {
        return scanBuildings(null, scanner);
    }

    public static <A> Seq<A> scanBuildings(Sector targetSector, BiFunction<Building, Sector, A> scanner) {
        Objects.requireNonNull(scanner);
        var result = new Seq<A>();
        forEachBuilding(targetSector, (build, parentSector) -> {
            var data = scanner.apply(build, targetSector);
            if (data != null) { result.add(data); }
        });
        return result;
    }
}
