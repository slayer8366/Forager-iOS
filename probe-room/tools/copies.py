#!/usr/bin/env python3
"""Probe B (dispatch 2026-12-02-step1-probes; RECORD -253): the copies of Forager's database files, made or checked.

    copies.py make  <forager-root> <probe-root>   writes the copies into the probe
    copies.py check <forager-root> <probe-root>   refuses unless every committed copy is exactly the transform of Forager's file

<forager-root> holds Forager's files at d4475197b (pre-main), at least app/schemas/... and app/src/main/java/.../data/local.
The transforms are the only differences, and each is named here:

- Entities: byte for byte, except CachedSearchEntity.kt, which loses its two domain imports and the top-level
  cachedSearchKey function with its KDoc (not part of the schema; it needs Forager's domain types).
- Migrations.kt and MigrationRouteTrips.kt: the import of SupportSQLiteDatabase becomes SQLiteConnection plus the execSQL
  extension, and each `override fun migrate(db: SupportSQLiteDatabase)` becomes `override fun migrate(db: SQLiteConnection)`.
  Nothing else changes, so every SQL statement is unchanged character for character.
- The 21 schema files: byte for byte.
- Room 3.0 (probe B2, dispatch 2026-12-02-room3-probe; RECORD -259), two transforms more: every `import androidx.room.`
  line in every copied .kt file becomes `import androidx.room3.` (Room 3's package), and each migrate signature is
  `override suspend fun migrate(db: SQLiteConnection)` (Room 3's Migration.migrate is a suspend function).
- ForagerDatabase.kt is not a copy: it is written by hand in the probe (no Context, no BuildConfig, no DAOs, @ConstructedBy).
"""
import pathlib
import sys

LOCAL = "app/src/main/java/com/zynergylabs/forager/app/data/local"
SCHEMAS = "app/schemas/com.zynergylabs.forager.app.data.local.ForagerDatabase"
PROBE_SRC = "src/commonMain/kotlin/com/zynergylabs/forager/app/data/local"
PROBE_SCHEMAS = "android-schemas/com.zynergylabs.forager.app.data.local.ForagerDatabase"

ENTITY_FILES = [
    "PlannedTripEntity.kt", "CachedSearchEntity.kt", "MushroomLogEntryEntity.kt", "LogPhotoEntity.kt",
    "TrackEntity.kt", "TrackPointEntity.kt", "WaypointEntity.kt", "OfflineRegionEntity.kt",
    "CartographyEntryEntity.kt", "PlannedTripRouteEntities.kt",
]
MIGRATION_FILES = ["Migrations.kt", "MigrationRouteTrips.kt"]

OLD_IMPORT = "import androidx.sqlite.db.SupportSQLiteDatabase\n"
NEW_IMPORT = "import androidx.sqlite.SQLiteConnection\nimport androidx.sqlite.execSQL\n"
OLD_SIG = "override fun migrate(db: SupportSQLiteDatabase)"
NEW_SIG = "override suspend fun migrate(db: SQLiteConnection)"


def fail(msg):
    print(f"REFUSED: {msg}")
    sys.exit(1)


def room3_imports(name, text):
    """Room 3's package: `import androidx.room.X` becomes `import androidx.room3.X`, and nothing else changes."""
    lines = text.split("\n")
    out = [("import androidx.room3." + l[len("import androidx.room."):]) if l.startswith("import androidx.room.") else l
           for l in lines]
    if out == lines:
        fail(f"{name}: no `import androidx.room.` line")
    return "\n".join(out)


def transform_entity(name, text):
    text = room3_imports(name, text)
    if name != "CachedSearchEntity.kt":
        return text
    for imp in ("import com.zynergylabs.forager.app.domain.model.Region\n",
                "import com.zynergylabs.forager.app.domain.model.TaxonFilter\n"):
        if text.count(imp) != 1:
            fail(f"{name}: expected one '{imp.strip()}'")
        text = text.replace(imp, "")
    marker = "\n/**\n * The lookup key for a search"
    if text.count(marker) != 1:
        fail(f"{name}: the cachedSearchKey KDoc was not found exactly once")
    return text[: text.index(marker) + 1]


def transform_migration(name, text):
    if text.count(OLD_IMPORT) != 1:
        fail(f"{name}: expected one SupportSQLiteDatabase import")
    n = text.count(OLD_SIG)
    if n == 0:
        fail(f"{name}: no migrate(db: SupportSQLiteDatabase)")
    if text.count("SupportSQLiteDatabase") != n + 1:
        fail(f"{name}: SupportSQLiteDatabase appears outside the import and the {n} signatures")
    return room3_imports(name, text.replace(OLD_IMPORT, NEW_IMPORT).replace(OLD_SIG, NEW_SIG)), n


def pairs(forager, probe):
    """(source path, probe path, expected bytes) for every copy."""
    out = []
    for name in ENTITY_FILES:
        src = forager / LOCAL / name
        out.append((src, probe / PROBE_SRC / name, transform_entity(name, src.read_text(encoding="utf-8")).encode()))
    sigs = 0
    for name in MIGRATION_FILES:
        src = forager / LOCAL / name
        text, n = transform_migration(name, src.read_text(encoding="utf-8"))
        sigs += n
        out.append((src, probe / PROBE_SRC / name, text.encode()))
    if sigs != 21:
        fail(f"{sigs} migrate signatures across {MIGRATION_FILES}, expected 21")
    schema_files = sorted((forager / SCHEMAS).glob("*.json"), key=lambda p: int(p.stem))
    if [int(p.stem) for p in schema_files] != list(range(4, 25)):
        fail(f"schema files {[p.name for p in schema_files]} are not 4.json to 24.json")
    for src in schema_files:
        out.append((src, probe / PROBE_SCHEMAS / src.name, src.read_bytes()))
    return out


def main():
    if len(sys.argv) != 4 or sys.argv[1] not in ("make", "check"):
        print(__doc__)
        sys.exit(2)
    mode, forager, probe = sys.argv[1], pathlib.Path(sys.argv[2]), pathlib.Path(sys.argv[3])
    items = pairs(forager, probe)
    if mode == "make":
        for _, dst, data in items:
            dst.parent.mkdir(parents=True, exist_ok=True)
            dst.write_bytes(data)
        print(f"OK: wrote {len(items)} copies")
        return
    bad = [str(dst) for _, dst, data in items if not dst.is_file() or dst.read_bytes() != data]
    if bad:
        fail(f"{len(bad)} copies differ from Forager's files under the named transforms: {', '.join(bad)}")
    # Every execSQL argument line is unchanged: the transforms touch only import and signature lines, checked here
    # by counting the lines that differ between each migration file and its copy.
    for name in MIGRATION_FILES:
        a = (forager / LOCAL / name).read_text(encoding="utf-8").splitlines()
        b = (probe / PROBE_SRC / name).read_text(encoding="utf-8").splitlines()
        changed = sorted(set(a) - set(b)), sorted(set(b) - set(a))
        print(f"{name}: lines only in Forager's {changed[0]}; lines only in the copy {changed[1]}")
    extra = sorted(p.name for p in (probe / PROBE_SRC).glob("*.kt"))
    print(f"probe commonMain files: {extra}")
    print(f"OK: {len(items)} copies equal Forager's files under the named transforms (21 migrate signatures, 21 schema files)")


if __name__ == "__main__":
    main()
