"""NIRMAN local spatial API and optional rule retrieval.
Use only trusted, licensed data in a private MySQL database.
See docs/SETUP.md for the supported setup path.
"""
import argparse
import csv
import datetime
import hashlib
import json
import logging
import os
import re
import sys
import zipfile
from pathlib import Path
from typing import Optional

import pymysql
import pymysql.cursors
from flask import Flask, jsonify, request

try:
    from dotenv import load_dotenv
    # Loads a .env file sitting next to this script into os.environ
    # before CONFIGURATION below reads anything. Safe to skip silently
    # if python-dotenv isn't installed or no .env file exists — normal
    # exported env vars still work exactly the same either way.
    load_dotenv(Path(__file__).resolve().parent / ".env")
except ImportError:
    logging.getLogger("nirman").warning(
        "python-dotenv not installed - .env file will be ignored. "
        "Run: pip install python-dotenv (or pip install -r requirements.txt)"
    )

# =====================================================================
# CONFIGURATION
# =====================================================================

NIRMAN_DATA_DIR = os.environ.get("NIRMAN_DATA_DIR", str(Path(__file__).resolve().parent / "runtime"))

# IMPORTANT: this matches the folder name your setup.py run already
# built ("vector_database"), NOT "vector_db". Pointing this anywhere
# else means /explain won't find the index you already embedded.
NIRMAN_VECTOR_DB_DIR = os.environ.get(
    "NIRMAN_VECTOR_DB_DIR", os.path.join(NIRMAN_DATA_DIR, "vector_database")
)

# Informational only — a human-readable snapshot of what's loaded,
# written after a successful setup run. NOT consulted to decide
# whether to skip ingestion; actual MySQL row counts and the presence
# of index.faiss are what get checked, since those stay accurate even
# if this file is deleted.
NIRMAN_SETUP_STATE_FILENAME = "NIRMAN_SETUP_STATE.json"

MYSQL_HOST = os.environ.get("MYSQL_HOST", "localhost")
MYSQL_PORT = int(os.environ.get("MYSQL_PORT", "3306"))
MYSQL_USER = os.environ.get("MYSQL_USER", "nirman")
# No hardcoded default, on purpose — set MYSQL_PASSWORD in .env.
MYSQL_PASSWORD = os.environ.get("MYSQL_PASSWORD", "")
MYSQL_DATABASE = os.environ.get("MYSQL_DATABASE", "nirman")

EMBEDDING_MODEL_NAME = os.environ.get("EMBEDDING_MODEL_NAME", "all-MiniLM-L6-v2")
KNOWLEDGE_CHUNK_MAX_CHARS = int(os.environ.get("KNOWLEDGE_CHUNK_MAX_CHARS", "900"))
KNOWLEDGE_CHUNK_MIN_CHARS = int(os.environ.get("KNOWLEDGE_CHUNK_MIN_CHARS", "120"))
SPATIAL_INSERT_BATCH_SIZE = 500

# Large structured JSON files that are already loaded into their own
# SQL tables (ftl_buffer_rules / building_rule_bands / building_highrise_bands).
# Re-embedding their raw JSON into the vector store would just be noise
# for /explain search, so they're excluded — matching what setup.py
# already excluded when it built the index you have on disk now.
_VECTOR_DB_SKIP_JSON = {
    "rule_engine_eligible_rules.json",
    "building_rule_engine_table.json",
}


def _split_csv_env(name: str, default: str):
    raw = os.environ.get(name, default)
    return [t.strip().lower() for t in raw.split(",") if t.strip()]


class NirmanConfig:
    """Keyword lists used to match spatial_features.source_file to a
    category (water body, drainage, FTL/restricted, land-use, flood,
    landslide, seismic). Override via env vars if your filenames ever
    change without touching code."""

    def __init__(self):
        self.water = _split_csv_env("NIRMAN_CATEGORY_WATER", "water,lake,river,pond,tank,reservoir")
        self.drainage = _split_csv_env("NIRMAN_CATEGORY_DRAINAGE", "nala,nalas,drain,drainage,canal,stream")
        self.ftl = _split_csv_env("NIRMAN_CATEGORY_FTL", "ftl,buffer,restricted,hydra")
        self.landuse = _split_csv_env("NIRMAN_CATEGORY_LANDUSE", "landuse,land_use,zoning,zone")
        self.flood = _split_csv_env("NIRMAN_CATEGORY_FLOOD", "flood,inundation,waterlogging")
        self.landslide = _split_csv_env("NIRMAN_CATEGORY_LANDSLIDE", "landslide")
        self.seismic = _split_csv_env("NIRMAN_CATEGORY_SEISMIC", "seismic,earthquake")


logging.basicConfig(level=logging.INFO, format="%(asctime)s | %(levelname)s | %(message)s")
logger = logging.getLogger("nirman")


def log(msg: str) -> None:
    logger.info(msg)


# =====================================================================
# STEP 0 — extract whatever zip(s) you dropped in NIRMAN_DATA_DIR
# Handles zips-inside-a-zip at any depth, under any name, e.g.
# "files (1).zip" -> 14x NIRMAN_FEATURE_*.zip -> the real data files.
# Skipped entirely if extracted/ already has content.
# =====================================================================

def extract_all_zips(data_dir: Path) -> Path:
    extracted_dir = data_dir / "extracted"

    if extracted_dir.exists() and any(extracted_dir.iterdir()):
        log(f"[EXTRACT] {extracted_dir} already has content — skipping extraction (reusing existing files).")
        return extracted_dir

    extracted_dir.mkdir(parents=True, exist_ok=True)

    top_level_zips = sorted(data_dir.glob("*.zip"))
    if not top_level_zips:
        log(f"No .zip files found directly in {data_dir} — assuming data is already extracted there.")
        return data_dir if any(data_dir.glob("*.geojson")) else extracted_dir

    for zpath in top_level_zips:
        log(f"Extracting {zpath.name} ...")
        with zipfile.ZipFile(zpath) as zf:
            zf.extractall(extracted_dir)

    # Keep extracting nested zips (any name, any depth) until none remain.
    # Capped so a corrupted/self-referential zip can't loop forever.
    for _pass in range(10):
        nested_zips = [
            z for z in extracted_dir.rglob("*.zip")
            if not (z.parent / (z.stem + ".done")).exists()
        ]
        if not nested_zips:
            break
        for zpath in sorted(nested_zips):
            marker = zpath.parent / (zpath.stem + ".done")
            log(f"Extracting nested {zpath.relative_to(extracted_dir)} ...")
            try:
                with zipfile.ZipFile(zpath) as zf:
                    zf.extractall(zpath.parent)
                marker.touch()
            except zipfile.BadZipFile as e:
                logger.warning("[EXTRACT] Skipping corrupted zip %s: %s", zpath.name, e)
                marker.touch()

    log(f"Extraction complete. Data ready at {extracted_dir}")
    return extracted_dir


# =====================================================================
# STEP 1 — MySQL schema
# =====================================================================

SCHEMA_STATEMENTS = [
    """
    CREATE TABLE IF NOT EXISTS spatial_features (
        id           BIGINT AUTO_INCREMENT PRIMARY KEY,
        module       VARCHAR(64)   NOT NULL,
        source_file  VARCHAR(255)  NOT NULL,
        geom_type    VARCHAR(32)   NOT NULL,
        properties   JSON          NULL,
        geom         GEOMETRY      NOT NULL SRID 4326,
        SPATIAL INDEX idx_geom (geom),
        INDEX idx_source_file (source_file),
        INDEX idx_module (module)
    ) ENGINE=InnoDB
    """,
    """
    CREATE TABLE IF NOT EXISTS ftl_buffer_rules (
        id                        BIGINT AUTO_INCREMENT PRIMARY KEY,
        rule_id                   VARCHAR(64)   NOT NULL,
        rule_category             VARCHAR(64)   NOT NULL,
        applicability_conditions  TEXT,
        numeric_threshold         DOUBLE        NOT NULL,
        units                     VARCHAR(16)   NOT NULL,
        document_name             TEXT,
        go_order_document_number  VARCHAR(64),
        verification_status       VARCHAR(64),
        usable_by_rule_engine     BOOLEAN       DEFAULT TRUE,
        INDEX idx_rule_category (rule_category)
    ) ENGINE=InnoDB
    """,
    """
    CREATE TABLE IF NOT EXISTS building_rule_bands (
        id                              BIGINT AUTO_INCREMENT PRIMARY KEY,
        band_id                         VARCHAR(16),
        plot_area_min_sqm               DOUBLE NOT NULL,
        plot_area_max_sqm               DOUBLE NOT NULL,
        permissible_height_m            DOUBLE,
        parking_provision_required      VARCHAR(32),
        road_width_min_for_height_m     DOUBLE NULL,
        front_setback_road_up_to_12m    DOUBLE,
        front_setback_road_12_18m       DOUBLE,
        front_setback_road_18_24m       DOUBLE,
        front_setback_road_24_30m       DOUBLE,
        front_setback_road_above_30m    DOUBLE,
        side_rear_setback_m             DOUBLE,
        notes                           TEXT,
        INDEX idx_plot_area (plot_area_min_sqm, plot_area_max_sqm)
    ) ENGINE=InnoDB
    """,
    """
    CREATE TABLE IF NOT EXISTS building_highrise_bands (
        id                          BIGINT AUTO_INCREMENT PRIMARY KEY,
        height_band_label           VARCHAR(64),
        height_min_m                DOUBLE,
        height_max_m                DOUBLE,
        min_road_width_m            DOUBLE,
        min_all_round_open_space_m  DOUBLE,
        notes                       TEXT
    ) ENGINE=InnoDB
    """,
    """
    CREATE TABLE IF NOT EXISTS groundwater_district (
        id                              BIGINT AUTO_INCREMENT PRIMARY KEY,
        district_name                   VARCHAR(128) NOT NULL,
        total_annual_recharge           DOUBLE,
        total_natural_discharge         DOUBLE,
        annual_extractable_gw_resource  DOUBLE,
        total_annual_extraction         DOUBLE,
        net_gw_availability_future      DOUBLE,
        stage_of_gw_extraction_pct      DOUBLE,
        UNIQUE INDEX idx_district (district_name)
    ) ENGINE=InnoDB
    """,
    """
    CREATE TABLE IF NOT EXISTS rainfall_daily (
        id           BIGINT AUTO_INCREMENT PRIMARY KEY,
        rain_date    DATE NOT NULL,
        rainfall_mm  DOUBLE NOT NULL,
        source_type  VARCHAR(32) NOT NULL,
        warning      TEXT,
        UNIQUE INDEX idx_rain_date (rain_date)
    ) ENGINE=InnoDB
    """,
]

RESETTABLE_TABLES = [
    "spatial_features", "ftl_buffer_rules", "building_rule_bands",
    "building_highrise_bands", "groundwater_district", "rainfall_daily",
]


def server_conn():
    return pymysql.connect(
        host=MYSQL_HOST, port=MYSQL_PORT, user=MYSQL_USER, password=MYSQL_PASSWORD,
        cursorclass=pymysql.cursors.DictCursor, autocommit=True, connect_timeout=10,
    )


def db_conn():
    return pymysql.connect(
        host=MYSQL_HOST, port=MYSQL_PORT, user=MYSQL_USER, password=MYSQL_PASSWORD,
        database=MYSQL_DATABASE, cursorclass=pymysql.cursors.DictCursor,
        autocommit=False, charset="utf8mb4", connect_timeout=10,
    )


def ensure_schema():
    conn = server_conn()
    with conn.cursor() as cur:
        cur.execute(
            f"CREATE DATABASE IF NOT EXISTS `{MYSQL_DATABASE}` "
            "CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
        )
    conn.close()

    conn = db_conn()
    cur = conn.cursor()
    for stmt in SCHEMA_STATEMENTS:
        cur.execute(stmt)
    conn.commit()
    cur.close()
    conn.close()
    log(f"[SCHEMA] Database `{MYSQL_DATABASE}` and all tables ready.")


def reset_tables():
    conn = db_conn()
    cur = conn.cursor()
    cur.execute("SET FOREIGN_KEY_CHECKS=0")
    for t in RESETTABLE_TABLES:
        cur.execute(f"TRUNCATE TABLE `{t}`")
    cur.execute("SET FOREIGN_KEY_CHECKS=1")
    conn.commit()
    cur.close()
    conn.close()
    log("[RESET] All NIRMAN data tables truncated.")


def _table_row_count(conn, table: str) -> int:
    """0 if the table doesn't exist or the count can't be read, instead
    of raising — used only to decide whether ingestion can be skipped."""
    try:
        with conn.cursor() as cur:
            cur.execute(
                "SELECT COUNT(*) AS c FROM information_schema.tables "
                "WHERE table_schema = DATABASE() AND table_name = %s",
                (table,),
            )
            if not cur.fetchone()["c"]:
                return 0
        with conn.cursor() as cur:
            cur.execute(f"SELECT COUNT(*) AS c FROM `{table}`")
            return cur.fetchone()["c"]
    except Exception:
        return 0


# =====================================================================
# STEP 2 — spatial ingestion (GeoJSON / KML -> spatial_features)
# =====================================================================

def geojson_features(path: Path):
    from shapely.geometry import shape
    from shapely.errors import ShapelyError

    with open(path, "r", encoding="utf-8") as f:
        data = json.load(f)

    if data.get("type") == "FeatureCollection":
        features = data.get("features", [])
    elif data.get("type") == "Feature":
        features = [data]
    else:
        features = [{"type": "Feature", "geometry": data, "properties": {}}]

    for feat in features:
        geom = feat.get("geometry")
        if not geom:
            continue
        try:
            shp = shape(geom)
        except (ShapelyError, ValueError) as e:
            logger.warning("  [skip] bad geometry in %s: %s", path.name, e)
            continue
        if shp.is_empty:
            continue
        yield shp.geom_type, feat.get("properties") or {}, shp


def _iter_kml_features(container):
    feats = container.features
    if callable(feats):
        feats = feats()
    return list(feats)


def kml_features(path: Path):
    try:
        from fastkml import kml as fastkml_kml
    except ImportError:
        logger.warning("  [skip] fastkml not installed, cannot parse %s", path.name)
        return
    from shapely.geometry import shape

    with open(path, "rb") as f:
        raw = f.read()
    k = fastkml_kml.KML.from_string(raw)

    def walk(features):
        for feat in features:
            if hasattr(feat, "features"):
                yield from walk(_iter_kml_features(feat))
            else:
                yield feat

    for placemark in walk(_iter_kml_features(k)):
        raw_geom = getattr(placemark, "geometry", None)
        if raw_geom is None:
            continue
        geom = shape(raw_geom)
        if geom.is_empty:
            continue
        props = {
            "name": getattr(placemark, "name", None),
            "description": getattr(placemark, "description", None),
        }
        yield geom.geom_type, props, geom


def ingest_spatial(conn, extracted_dir: Path) -> int:
    from shapely import force_2d

    cur = conn.cursor()
    spatial_files = sorted(extracted_dir.rglob("*.geojson")) + sorted(extracted_dir.rglob("*.kml"))
    log(f"[SPATIAL] Found {len(spatial_files)} spatial files under {extracted_dir}")

    total = 0
    insert_sql = (
        "INSERT INTO spatial_features (module, source_file, geom_type, properties, geom) "
        "VALUES (%s, %s, %s, %s, ST_GeomFromText(%s, 4326))"
    )
    for path in spatial_files:
        module = path.parent.name
        file_size_mb = path.stat().st_size / (1024 * 1024)
        log(f"  Parsing {path.name} ({file_size_mb:.1f} MB)...")
        source_iter = geojson_features(path) if path.suffix == ".geojson" else kml_features(path)
        batch = []
        count_this_file = 0
        for geom_type, props, shp in source_iter:
            shp_2d = force_2d(shp)
            batch.append((module, path.name, geom_type, json.dumps(props, default=str), shp_2d.wkt))
            count_this_file += 1
            if len(batch) >= SPATIAL_INSERT_BATCH_SIZE:
                cur.executemany(insert_sql, batch)
                conn.commit()
                total += len(batch)
                batch = []
                if count_this_file % 20000 < SPATIAL_INSERT_BATCH_SIZE:
                    log(f"    ...{count_this_file} features inserted so far from {path.name}")
        if batch:
            cur.executemany(insert_sql, batch)
            conn.commit()
            total += len(batch)
        log(f"  -> {count_this_file} features from {path.name} ({module})")

    cur.close()
    log(f"[SPATIAL] Done. Inserted {total} spatial features total.")
    return total


# =====================================================================
# STEP 3 — structured rule tables (FTL buffers, setbacks, groundwater, rain)
# Found by filename anywhere under extracted_dir, at any depth — not a
# hardcoded path — since the package's folder layout nests one level
# deeper than flat (e.g. 02_ftl_buffer/real_rule_sources/rule_engine_
# eligible_rules.json).
# =====================================================================

def _find_file_by_name(extracted_dir: Path, filename: str) -> Optional[Path]:
    matches = sorted(extracted_dir.rglob(filename))
    if not matches:
        return None
    if len(matches) > 1:
        logger.warning(
            "[FILE SEARCH] Found %d copies of '%s' — using the first one: %s",
            len(matches), filename, matches[0],
        )
    return matches[0]


def ingest_ftl_rules(conn, extracted_dir: Path) -> int:
    path = _find_file_by_name(extracted_dir, "rule_engine_eligible_rules.json")
    if path is None:
        logger.warning("[FTL RULES] 'rule_engine_eligible_rules.json' not found anywhere under %s", extracted_dir)
        return 0
    data = json.loads(path.read_text(encoding="utf-8"))
    rows = [
        (
            r.get("rule_id"), r.get("rule_category"), r.get("applicability_conditions"),
            r.get("numeric_threshold"), r.get("units"), r.get("document_name"),
            r.get("go_order_document_number"), r.get("verification_status"),
            bool(r.get("usable_by_rule_engine", True)),
        )
        for r in data.get("rules", [])
    ]
    cur = conn.cursor()
    cur.executemany(
        "INSERT INTO ftl_buffer_rules "
        "(rule_id, rule_category, applicability_conditions, numeric_threshold, units, "
        " document_name, go_order_document_number, verification_status, usable_by_rule_engine) "
        "VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s)",
        rows,
    )
    conn.commit()
    cur.close()
    log(f"[FTL RULES] Loaded {len(rows)} rows from {path}.")
    return len(rows)


def _num(v):
    try:
        return float(v)
    except (TypeError, ValueError):
        return None


def ingest_building_rules(conn, extracted_dir: Path):
    path = _find_file_by_name(extracted_dir, "building_rule_engine_table.json")
    if path is None:
        logger.warning("[BUILDING RULES] 'building_rule_engine_table.json' not found anywhere under %s", extracted_dir)
        return 0, 0
    data = json.loads(path.read_text(encoding="utf-8"))
    cur = conn.cursor()

    bands = data.get("table_III_setback_and_height_nonhighrise", [])
    rows = []
    for band in bands:
        fs = band.get("front_setback_by_road_width_m", {}) or {}
        plot_range = band.get("plot_area_sqm_range") or [None, None]
        rows.append((
            band.get("band_id"), plot_range[0], plot_range[1],
            _num(band.get("permissible_height_m")), band.get("parking_provision_required"),
            _num(band.get("road_width_min_for_this_height_m")),
            _num(fs.get("road_up_to_12m")), _num(fs.get("road_12_18m")),
            _num(fs.get("road_18_24m")), _num(fs.get("road_24_30m")), _num(fs.get("road_above_30m")),
            _num(band.get("side_rear_setback_remaining_sides_m")), band.get("notes"),
        ))
    if rows:
        cur.executemany(
            "INSERT INTO building_rule_bands "
            "(band_id, plot_area_min_sqm, plot_area_max_sqm, permissible_height_m, "
            " parking_provision_required, road_width_min_for_height_m, "
            " front_setback_road_up_to_12m, front_setback_road_12_18m, "
            " front_setback_road_18_24m, front_setback_road_24_30m, "
            " front_setback_road_above_30m, side_rear_setback_m, notes) "
            "VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)",
            rows,
        )

    highrise = data.get("table_IV_highrise_setback_by_height_band", [])
    hr_rows = []
    for hb in highrise:
        h_min, h_max = hb.get("height_above_m"), hb.get("height_upto_m")
        label = f"{h_min}m-{h_max}m" if h_min is not None else None
        hr_rows.append((
            label, _num(h_min), _num(h_max),
            _num(hb.get("min_abutting_road_width_m")), _num(hb.get("min_all_round_open_space_m")),
            json.dumps(hb, default=str),
        ))
    if hr_rows:
        cur.executemany(
            "INSERT INTO building_highrise_bands "
            "(height_band_label, height_min_m, height_max_m, min_road_width_m, "
            " min_all_round_open_space_m, notes) VALUES (%s,%s,%s,%s,%s,%s)",
            hr_rows,
        )
    conn.commit()
    cur.close()
    log(f"[BUILDING RULES] Loaded {len(rows)} setback bands, {len(hr_rows)} high-rise bands.")
    return len(rows), len(hr_rows)


def ingest_groundwater(conn, extracted_dir: Path) -> int:
    path = _find_file_by_name(extracted_dir, "telangana_district_dynamic_groundwater_resources_2024.csv")
    if path is None:
        logger.warning("[GROUNDWATER] groundwater CSV not found anywhere under %s", extracted_dir)
        return 0
    rows = []
    with open(path, newline="", encoding="utf-8") as f:
        for r in csv.DictReader(f):
            def g(key):
                try:
                    return float(r.get(key, "") or 0)
                except ValueError:
                    return None
            rows.append((
                r.get("Name of District"), g("Total annual groundwater recharge"),
                g("Total Natural Discharges"), g("Annual Extractable Groundwater Resource"),
                g("Total Annual Extraction"), g("Net GW availability for future"),
                g("Stage of GW extraction (%)"),
            ))
    cur = conn.cursor()
    cur.executemany(
        "INSERT INTO groundwater_district "
        "(district_name, total_annual_recharge, total_natural_discharge, "
        " annual_extractable_gw_resource, total_annual_extraction, "
        " net_gw_availability_future, stage_of_gw_extraction_pct) "
        "VALUES (%s,%s,%s,%s,%s,%s,%s) "
        "ON DUPLICATE KEY UPDATE stage_of_gw_extraction_pct = VALUES(stage_of_gw_extraction_pct)",
        rows,
    )
    conn.commit()
    cur.close()
    log(f"[GROUNDWATER] Loaded {len(rows)} district rows.")
    return len(rows)


def ingest_rainfall(conn, extracted_dir: Path) -> int:
    path = _find_file_by_name(extracted_dir, "synthetic_daily_rainfall_MOCK_DEMO.csv")
    if path is None:
        logger.warning("[RAINFALL] rainfall CSV not found anywhere under %s", extracted_dir)
        return 0
    rows = []
    with open(path, newline="", encoding="utf-8") as f:
        for r in csv.DictReader(f):
            rows.append((
                r.get("date"), float(r.get("rainfall_mm", 0) or 0),
                r.get("source_type", "MOCK_DEMO"), r.get("warning", ""),
            ))
    cur = conn.cursor()
    cur.executemany(
        "INSERT INTO rainfall_daily (rain_date, rainfall_mm, source_type, warning) "
        "VALUES (%s,%s,%s,%s) ON DUPLICATE KEY UPDATE rainfall_mm = VALUES(rainfall_mm)",
        rows,
    )
    conn.commit()
    cur.close()
    log(f"[RAINFALL] Loaded {len(rows)} rows (SYNTHETIC/MOCK_DEMO — do not present as real IMD data).")
    return len(rows)


# =====================================================================
# STEP 4 — FAISS vector store, used directly by /explain (no server needed)
# Embeds every .md file and every .json file found anywhere in the
# extracted data (excluding the two large structured files already in
# their own SQL tables — see _VECTOR_DB_SKIP_JSON above). This matches
# exactly what your existing vector_database/ index was built from, so
# rebuilding (--rebuild-vector-db) reproduces the same coverage.
# =====================================================================

def _chunk_text(text: str) -> list:
    paragraphs = [p.strip() for p in re.split(r"\n\s*\n", text) if p.strip()]
    chunks, current = [], ""
    for para in paragraphs:
        candidate = f"{current}\n\n{para}" if current else para
        if len(candidate) > KNOWLEDGE_CHUNK_MAX_CHARS and current:
            chunks.append(current.strip())
            current = para
        else:
            current = candidate
    if current.strip():
        chunks.append(current.strip())
    if len(chunks) > 1 and len(chunks[-1]) < KNOWLEDGE_CHUNK_MIN_CHARS:
        chunks[-2] = f"{chunks[-2]}\n\n{chunks[-1]}"
        chunks.pop()
    return chunks


def collect_rag_documents(extracted_dir: Path):
    seen_hashes = set()

    for md_path in sorted(extracted_dir.rglob("*.md")):
        text = md_path.read_text(encoding="utf-8", errors="ignore")
        if not text.strip():
            continue
        h = hashlib.sha256(text.strip().encode("utf-8")).hexdigest()
        if h in seen_hashes:
            continue
        seen_hashes.add(h)
        for chunk in _chunk_text(text):
            yield {"text": chunk, "source_file": md_path.name, "module": md_path.parent.name}

    for json_path in sorted(extracted_dir.rglob("*.json")):
        if json_path.name in _VECTOR_DB_SKIP_JSON:
            continue
        try:
            data = json.loads(json_path.read_text(encoding="utf-8"))
        except json.JSONDecodeError:
            continue
        text = json.dumps(data, indent=2)
        h = hashlib.sha256(text.strip().encode("utf-8")).hexdigest()
        if h in seen_hashes:
            continue
        seen_hashes.add(h)
        for chunk in _chunk_text(text):
            yield {"text": chunk, "source_file": json_path.name, "module": json_path.parent.name}


def build_vector_db(extracted_dir: Path, output_dir: Path, model_name: str = EMBEDDING_MODEL_NAME) -> int:
    from sentence_transformers import SentenceTransformer
    import faiss

    all_chunks = list(collect_rag_documents(extracted_dir))
    if not all_chunks:
        logger.warning("[VECTOR DB] No documents found under %s — nothing to embed.", extracted_dir)
        return 0

    log(f"[VECTOR DB] Embedding {len(all_chunks)} chunks with '{model_name}' "
        f"(from {len(set(c['source_file'] for c in all_chunks))} source files)...")
    embed_model = SentenceTransformer(model_name)
    texts = [c["text"] for c in all_chunks]
    embeddings = embed_model.encode(texts, normalize_embeddings=True, show_progress_bar=True).astype("float32")

    dimension = embeddings.shape[1]
    index = faiss.IndexFlatIP(dimension)
    index.add(embeddings)

    output_dir.mkdir(parents=True, exist_ok=True)
    faiss.write_index(index, str(output_dir / "index.faiss"))
    with open(output_dir / "metadata.json", "w", encoding="utf-8") as f:
        json.dump(all_chunks, f, ensure_ascii=False)
    with open(output_dir / "config.json", "w") as f:
        json.dump({
            "model_name": model_name, "chunk_count": len(all_chunks),
            "source_dir": str(extracted_dir),
            "built_at": datetime.datetime.now(datetime.timezone.utc).isoformat().replace("+00:00", "Z"),
        }, f, indent=2)

    log(f"[VECTOR DB] Wrote {len(all_chunks)} chunks to {output_dir}")
    return len(all_chunks)


class RagEngine:
    """Loaded lazily on first /explain call so `serve` starts instantly
    even before sentence-transformers/faiss finish importing."""

    def __init__(self, vector_db_dir: Path):
        self.vector_db_dir = vector_db_dir
        self._model = None
        self._index = None
        self._metadata = None
        self._config = None

    @property
    def available(self) -> bool:
        return (self.vector_db_dir / "index.faiss").exists()

    def _load(self):
        if self._index is not None:
            return
        from sentence_transformers import SentenceTransformer
        import faiss

        with open(self.vector_db_dir / "config.json") as f:
            self._config = json.load(f)
        self._model = SentenceTransformer(self._config["model_name"])
        self._index = faiss.read_index(str(self.vector_db_dir / "index.faiss"))
        with open(self.vector_db_dir / "metadata.json", "r", encoding="utf-8") as f:
            self._metadata = json.load(f)

    def search(self, query: str, top_k: int = 3):
        self._load()
        q_emb = self._model.encode([query], normalize_embeddings=True).astype("float32")
        scores, indices = self._index.search(q_emb, top_k)
        results = []
        for score, idx in zip(scores[0], indices[0]):
            if idx == -1:
                continue
            doc = self._metadata[idx]
            results.append({
                "text": doc["text"],
                "source": doc["source_file"],
                "module": doc["module"],
                "score": round(float(score), 4),
            })
        return results


# =====================================================================
# Repository — read-only helpers used by the analysis service
# =====================================================================

class NirmanRepository:
    def __init__(self, conn):
        self.conn = conn

    def is_reachable(self) -> bool:
        try:
            with self.conn.cursor() as cur:
                cur.execute("SELECT 1")
                cur.fetchone()
            return True
        except Exception:
            return False

    def table_exists(self, table_name: str) -> bool:
        with self.conn.cursor() as cur:
            cur.execute(
                "SELECT COUNT(*) AS c FROM information_schema.tables "
                "WHERE table_schema = DATABASE() AND table_name = %s",
                (table_name,),
            )
            row = cur.fetchone()
            return bool(row and row["c"] > 0)

    def list_tables(self):
        with self.conn.cursor() as cur:
            cur.execute(
                "SELECT table_name FROM information_schema.tables "
                "WHERE table_schema = DATABASE() ORDER BY table_name"
            )
            names = [r["table_name"] for r in cur.fetchall()]
        out = []
        for t in names:
            row = {"table": t}
            try:
                with self.conn.cursor() as cur:
                    cur.execute(f"SELECT COUNT(*) AS c FROM `{t}`")
                    row["rowCount"] = cur.fetchone()["c"]
            except Exception:
                row["rowCount"] = "unavailable"
            out.append(row)
        return out

    def nearest_by_category(self, keywords, lon, lat):
        """
        Distance from the query point to the nearest feature whose
        source_file matches one of `keywords`.

        FIX: ST_Distance_Sphere() only ever implements Point-to-Point
        distance. Passing it a Polygon or LineString operand fails
        with error 3618 ("...not been implemented for geographic
        spatial reference systems") or 3704 ("...not been implemented
        for Cartesian spatial reference systems") depending on the
        SRID used - reinterpreting the SRID does NOT fix this, since
        the missing implementation is keyed on geometry type, not SRS
        type. The fix is to always give it two Points: the query
        point, and the centroid of the candidate feature's geometry.
        Both operands then share SRID 4326 (geographic/lon-lat
        degrees), which is the one combination ST_Distance_Sphere
        fully supports, and it returns the true great-circle distance
        in meters.

        Trade-off: for a Polygon/LineString feature this is distance
        to its CENTROID, not its true nearest edge/point. For roughly
        convex, moderately sized features (most lakes, ponds, drains)
        this is a good approximation; for a very large or oddly
        shaped polygon it can meaningfully overstate or understate
        true proximity. If you need exact nearest-edge distance,
        the correct MySQL approach is ST_Distance() over geometry
        transformed (ST_Transform) into a local projected/planar SRID
        in meters - not attempted here since the schema stores
        everything under SRID 4326 (degrees) with no configured
        projected SRID for this region. Distance stored in
        `dist_m` remains meters either way, via the ST_Distance_Sphere
        great-circle calculation.
        """
        if not keywords or not self.table_exists("spatial_features"):
            return None
        where = " OR ".join(["LOWER(source_file) LIKE %s"] * len(keywords))
        args = [f"%{k}%" for k in keywords]
        sql = (
            "SELECT id, source_file, geom_type, properties, "
            "ST_Distance_Sphere(ST_Centroid(geom), ST_SRID(POINT(%s, %s), 4326)) AS dist_m "
            f"FROM spatial_features WHERE ({where}) "
            "ORDER BY dist_m ASC LIMIT 1"
        )
        full_args = [lon, lat] + args
        with self.conn.cursor() as cur:
            cur.execute(sql, full_args)
            row = cur.fetchone()
        return row

    def containing_by_category(self, keywords, lon, lat):
        if not keywords or not self.table_exists("spatial_features"):
            return []
        where = " OR ".join(["LOWER(source_file) LIKE %s"] * len(keywords))
        args = [f"%{k}%" for k in keywords]
        sql = (
            "SELECT id, source_file, geom_type, properties FROM spatial_features "
            f"WHERE geom_type IN ('Polygon') AND ({where}) "
            "AND ST_Contains(geom, ST_SRID(POINT(%s, %s), 4326))"
        )
        full_args = args + [lon, lat]
        with self.conn.cursor() as cur:
            cur.execute(sql, full_args)
            return cur.fetchall()

    def has_any_layer(self, keywords) -> bool:
        if not keywords or not self.table_exists("spatial_features"):
            return False
        where = " OR ".join(["LOWER(source_file) LIKE %s"] * len(keywords))
        args = [f"%{k}%" for k in keywords]
        with self.conn.cursor() as cur:
            cur.execute(f"SELECT COUNT(*) AS c FROM spatial_features WHERE ({where})", args)
            return cur.fetchone()["c"] > 0

    def find_buffer_meters(self, category_keyword: str):
        """Best-effort discovery of a buffer/distance rule table — never guesses a value."""
        with self.conn.cursor() as cur:
            cur.execute(
                "SELECT table_name, column_name FROM information_schema.columns "
                "WHERE table_schema = DATABASE() AND "
                "(LOWER(column_name) LIKE '%buffer%' OR LOWER(column_name) LIKE '%distance%')"
            )
            candidate_cols = cur.fetchall()

        for col in candidate_cols:
            table = col["table_name"]
            buffer_col = col["column_name"]
            with self.conn.cursor() as cur:
                cur.execute(
                    "SELECT column_name FROM information_schema.columns "
                    "WHERE table_schema = DATABASE() AND table_name = %s AND "
                    "(LOWER(column_name) LIKE '%type%' OR LOWER(column_name) LIKE '%category%' "
                    "OR LOWER(column_name) LIKE '%name%')",
                    (table,),
                )
                label_cols = [r["column_name"] for r in cur.fetchall()]
            for label_col in label_cols:
                try:
                    with self.conn.cursor() as cur:
                        cur.execute(
                            f"SELECT `{buffer_col}` AS v FROM `{table}` "
                            f"WHERE LOWER(`{label_col}`) LIKE %s LIMIT 1",
                            (f"%{category_keyword}%",),
                        )
                        row = cur.fetchone()
                    if row and row["v"] is not None:
                        try:
                            digits = re.sub(r"[^0-9.]", "", str(row["v"]))
                            if digits:
                                return float(digits)
                        except ValueError:
                            pass
                except Exception:
                    continue
        return None

    def find_building_rule(self, plot_area: float, road_width: float, building_type):
        """Best-effort discovery of a building-rules table — never fabricates values."""
        result = {}
        with self.conn.cursor() as cur:
            cur.execute(
                "SELECT DISTINCT table_name FROM information_schema.columns "
                "WHERE table_schema = DATABASE() AND "
                "(LOWER(column_name) LIKE '%setback%' OR LOWER(column_name) LIKE '%far%' "
                "OR LOWER(column_name) LIKE '%fsi%' OR LOWER(column_name) LIKE '%height%' "
                "OR LOWER(column_name) LIKE '%floor%')"
            )
            rule_tables = [r["table_name"] for r in cur.fetchall()]

        for table in rule_tables:
            with self.conn.cursor() as cur:
                cur.execute(
                    "SELECT column_name FROM information_schema.columns "
                    "WHERE table_schema = DATABASE() AND table_name = %s",
                    (table,),
                )
                cols = [r["column_name"] for r in cur.fetchall()]

            road_col = _find_column_like(cols, "road_width", "roadwidth", "road")
            area_col = _find_column_like(cols, "plot_area", "plotarea", "area")
            setback_col = _find_column_like(cols, "setback")
            far_col = _find_column_like(cols, "far", "fsi")
            height_col = _find_column_like(cols, "height")
            floor_col = _find_column_like(cols, "floor")

            if road_col is None and area_col is None:
                continue

            try:
                sql = f"SELECT * FROM `{table}` WHERE 1=1"
                args = []
                if road_col:
                    sql += f" AND CAST(`{road_col}` AS DECIMAL(10,2)) <= %s"
                    args.append(road_width)
                with self.conn.cursor() as cur:
                    cur.execute(sql, args)
                    rows = cur.fetchall()
                if rows:
                    row = rows[-1]  # closest match under the road-width ceiling
                    if setback_col:
                        result["setback"] = str(row.get(setback_col))
                    if far_col:
                        result["farFsi"] = str(row.get(far_col))
                    if height_col:
                        result["maximumHeight"] = str(row.get(height_col))
                    if floor_col:
                        result["floorLimit"] = str(row.get(floor_col))
                    result["sourceTable"] = table
                    if result:
                        return result
            except Exception:
                continue
        return result


def _find_column_like(cols, *patterns):
    for c in cols:
        for p in patterns:
            if p in c.lower():
                return c
    return None


# =====================================================================
# Analysis service — decides SAFE/CAUTION/HIGH RISK/VERIFICATION
# REQUIRED for a point, with the reasons and warnings behind it. Never
# invents a rule value it can't find in the database — missing data is
# always surfaced as "verification required" / a warning, never guessed.
# =====================================================================

class NirmanAnalysisService:
    def __init__(self, repo: NirmanRepository, cfg: NirmanConfig):
        self.repo = repo
        self.cfg = cfg

    def analyze(self, req: dict) -> dict:
        lat = req["latitude"]
        lon = req["longitude"]
        reasons, warnings = [], []
        score = 100
        any_red = False
        any_yellow = False

        response = {"location": {"latitude": lat, "longitude": lon}}

        # ---------------- Water body ----------------
        water_risk = {}
        nearest_water = self.repo.nearest_by_category(self.cfg.water, lon, lat)
        if nearest_water is not None:
            dist = float(nearest_water["dist_m"])
            water_risk["nearestWaterBody"] = nearest_water["source_file"]
            water_risk["distanceMeters"] = round(dist, 1)
            water_risk["source"] = nearest_water["source_file"]
            buffer = self.repo.find_buffer_meters("water")
            if buffer is not None:
                water_risk["applicableBufferMeters"] = buffer
                level = "HIGH" if dist < buffer else ("MODERATE" if dist < buffer * 2 else "LOW")
                water_risk["level"] = level
                if level == "HIGH":
                    reasons.append(f"Plot is within the buffer distance of a water body ({nearest_water['source_file']}).")
                    any_red = True
                    score -= 30
                elif level == "MODERATE":
                    reasons.append("Plot is close to a water body relative to its buffer distance; verify before building.")
                    any_yellow = True
                    score -= 12
            else:
                water_risk["level"] = "UNKNOWN"
                warnings.append("No buffer/setback distance rule found in the database for water bodies - distance is informational only.")
                reasons.append(f"Nearest water body is {round(dist)} m away; no buffer rule on file to assess risk automatically.")
                any_yellow = True
        else:
            water_risk["level"] = "LOW" if self.repo.has_any_layer(self.cfg.water) else "NOT AVAILABLE"
            if not self.repo.has_any_layer(self.cfg.water):
                warnings.append(f"No water-body layer found in spatial_features matching configured keywords {self.cfg.water}.")
        response["waterRisk"] = water_risk

        # ---------------- Drainage / nalas ----------------
        drainage_risk = {}
        nearest_drain = self.repo.nearest_by_category(self.cfg.drainage, lon, lat)
        if nearest_drain is not None:
            dist = float(nearest_drain["dist_m"])
            drainage_risk["nearestDrain"] = nearest_drain["source_file"]
            drainage_risk["nearestDrainMeters"] = round(dist, 1)
            buffer = self.repo.find_buffer_meters("drain")
            if buffer is not None:
                level = "HIGH" if dist < buffer else ("MODERATE" if dist < buffer * 2 else "LOW")
                drainage_risk["level"] = level
                if level == "HIGH":
                    reasons.append("Drainage channel/nala is within the applicable buffer distance.")
                    any_red = True
                    score -= 25
                elif level == "MODERATE":
                    reasons.append("Drainage channel is nearby; verification recommended.")
                    any_yellow = True
                    score -= 10
            else:
                drainage_risk["level"] = "UNKNOWN"
                warnings.append("No buffer distance rule found for drainage channels - distance is informational only.")
                any_yellow = True
        else:
            drainage_risk["level"] = "LOW" if self.repo.has_any_layer(self.cfg.drainage) else "NOT AVAILABLE"
            if not self.repo.has_any_layer(self.cfg.drainage):
                warnings.append(f"No drainage/nala layer found matching configured keywords {self.cfg.drainage}.")
        response["drainageRisk"] = drainage_risk

        # ---------------- FTL / restricted areas ----------------
        restrictions = []
        if self.repo.has_any_layer(self.cfg.ftl):
            hits = self.repo.containing_by_category(self.cfg.ftl, lon, lat)
            if hits:
                for h in hits:
                    restrictions.append({
                        "type": "FTL/RESTRICTED",
                        "insideRestrictedArea": True,
                        "source": h["source_file"],
                        "verificationRequired": True,
                    })
                reasons.append("Location falls inside an FTL/restricted-area polygon on file.")
                any_red = True
                score -= 35
            else:
                restrictions.append({
                    "type": "FTL/RESTRICTED",
                    "insideRestrictedArea": False,
                    "verificationRequired": True,
                    "note": "Not inside any FTL/restricted polygon currently in the database, but boundaries may be incomplete.",
                })
                any_yellow = True
                reasons.append("FTL/restricted-area layer exists but coverage may be partial - verification recommended.")
        else:
            restrictions.append({
                "type": "FTL/RESTRICTED",
                "status": "Data unavailable - verification required",
                "verificationRequired": True,
            })
            warnings.append(f"No FTL/restricted-area GIS layer found matching configured keywords {self.cfg.ftl}.")
            any_yellow = True
        response["restrictions"] = restrictions

        # ---------------- Flood / waterlogging + other hazards ----------------
        flood_risk = {}
        self._evaluate_hazard(self.cfg.flood, lon, lat, flood_risk, reasons, warnings, "flood")
        response["floodRisk"] = flood_risk
        if flood_risk.get("level") == "HIGH":
            any_red = True
            score -= 30
        elif flood_risk.get("level") == "MODERATE":
            any_yellow = True
            score -= 10

        hazards = {"flood": flood_risk.get("level")}
        landslide_risk = {}
        self._evaluate_hazard(self.cfg.landslide, lon, lat, landslide_risk, reasons, warnings, "landslide")
        hazards["landslide"] = landslide_risk.get("level")
        seismic_risk = {}
        self._evaluate_hazard(self.cfg.seismic, lon, lat, seismic_risk, reasons, warnings, "seismic")
        hazards["seismic"] = seismic_risk.get("level")
        response["naturalHazards"] = hazards

        # ---------------- Elevation / slope — not in this ingestion pipeline ----------------
        response["terrain"] = {
            "elevation": "Not available",
            "slope": "Not available",
            "terrainRisk": "Not available",
            "note": (
                "MISSING DATA -> FEATURE AFFECTED: elevation/slope/terrain risk -> "
                "WHAT DATA IS REQUIRED: a DEM/raster elevation source. The ingestion pipeline only loads "
                "CSV, JSON, GeoJSON and KML files; it has no raster loader, so no elevation values exist in this database."
            ),
        }

        # ---------------- Land use / zoning ----------------
        land_use = {}
        if self.repo.has_any_layer(self.cfg.landuse):
            hits = self.repo.containing_by_category(self.cfg.landuse, lon, lat)
            if hits:
                land_use["classification"] = hits[0]["properties"]
                land_use["source"] = hits[0]["source_file"]
                land_use["note"] = (
                    "Raw properties JSON returned as-is; the actual land-use/zone field name inside it is "
                    "unknown to this prototype - inspect the JSON and update the code to extract the specific key you need."
                )
            else:
                land_use["classification"] = "Not found for this point"
        else:
            land_use["classification"] = "Not available"
            warnings.append(f"No land-use/zoning layer found matching configured keywords {self.cfg.landuse}.")
        response["landUse"] = land_use

        # ---------------- Building rules ----------------
        found = self.repo.find_building_rule(
            req.get("plotArea") or 0, req.get("roadWidth") or 0, req.get("buildingType")
        )
        building_rules = {
            "setback": found.get("setback", "Cannot determine from available data."),
            "farFsi": found.get("farFsi", "Cannot determine from available data."),
            "maximumHeight": found.get("maximumHeight", "Cannot determine from available data."),
            "floorLimit": found.get("floorLimit", "Cannot determine from available data."),
        }
        if "sourceTable" in found:
            building_rules["source"] = found["sourceTable"]
        else:
            warnings.append(
                "No building-rules table could be matched to road width / plot area columns. "
                "MISSING DATA -> FEATURE AFFECTED: setback/FAR-FSI/height/floor limits -> "
                "WHAT DATA IS REQUIRED: a structured rules table with clearly named columns "
                "(e.g. road_width, setback_m, far, max_height_m, floor_limit)."
            )
        response["buildingRules"] = building_rules

        # ---------------- Overall risk engine ----------------
        # RED -> HIGH RISK, YELLOW -> CAUTION, GREEN -> SAFE.
        # (VERIFICATION REQUIRED is signalled per-section via warnings /
        # "verificationRequired" flags rather than as a top-level status,
        # matching what AnalyzeResponse.siteStatus already expects: RED/YELLOW/GREEN.)
        status = "RED" if any_red else ("YELLOW" if any_yellow else "GREEN")
        score = max(0, min(100, score))
        response["siteStatus"] = status
        response["overallScore"] = score
        response["reasons"] = reasons
        response["warnings"] = warnings
        response["recommendations"] = self._build_recommendations(status)
        response["disclaimer"] = (
            "NIRMAN is a decision-support and early-risk detection tool. "
            "It does NOT grant, imply, or represent legal construction approval. Flagged items require "
            "verification with the relevant authority before construction."
        )
        return response

    def _evaluate_hazard(self, keywords, lon, lat, out, reasons, warnings, label):
        if not self.repo.has_any_layer(keywords):
            out["level"] = "Not available"
            warnings.append(f"No {label} hazard dataset found matching configured keywords {keywords}.")
            return
        hits = self.repo.containing_by_category(keywords, lon, lat)
        if hits:
            out["level"] = "HIGH"
            out["source"] = hits[0]["source_file"]
            reasons.append(f"Location falls inside a documented {label} hazard area.")
        else:
            out["level"] = "LOW"

    @staticmethod
    def _build_recommendations(status):
        if status == "RED":
            return ["Do not proceed without resolving the flagged high-risk items below."]
        if status == "YELLOW":
            return ["Verify the flagged restrictions/uncertain items with the relevant authority before construction."]
        return ["No significant risk identified in the datasets currently available. Independent verification is still advised, since coverage of underlying datasets is not guaranteed to be complete."]


# =====================================================================
# Flask app — routes match /api/nirman/* exactly, same JSON shapes the
# Android app's Retrofit DTOs (ApiService.java) already expect.
# =====================================================================

app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 512 * 1024
_cfg = NirmanConfig()
_rag = RagEngine(Path(NIRMAN_VECTOR_DB_DIR))


def _mysql_reachable() -> bool:
    try:
        conn = db_conn()
        conn.close()
        return True
    except Exception:
        return False


@app.route("/api/nirman/health", methods=["GET"])
def health():
    db_ok = _mysql_reachable()
    out = {"database": "UP" if db_ok else "DOWN"}
    if db_ok:
        conn = db_conn()
        try:
            repo = NirmanRepository(conn)
            out["spatialFeaturesTable"] = repo.table_exists("spatial_features")
            out["jsonDocumentsTable"] = repo.table_exists("json_documents")
        finally:
            conn.close()
    else:
        out["spatialFeaturesTable"] = False
        out["jsonDocumentsTable"] = False
    out["ragConfigured"] = _rag.available
    out["elevationSupport"] = False
    out["note"] = "elevationSupport is false because the ingestion pipeline has no raster/DEM loader."
    # "status" is a simple overall summary field for clients (like the Android app's
    # HealthResponse DTO) that just want one string rather than parsing every flag.
    out["status"] = "UP" if db_ok else "DOWN"
    return jsonify(out), (200 if db_ok else 503)


@app.route("/api/nirman/datasets", methods=["GET"])
def datasets():
    if not _mysql_reachable():
        return jsonify({"error": "Database unreachable - cannot list datasets"}), 503
    conn = db_conn()
    try:
        repo = NirmanRepository(conn)
        out = {
            "tables": repo.list_tables(),
            "categoryKeywordMap": {
                "water": _cfg.water,
                "drainage": _cfg.drainage,
                "ftl": _cfg.ftl,
                "landuse": _cfg.landuse,
                "floodHazard": _cfg.flood,
                "landslideHazard": _cfg.landslide,
                "seismicHazard": _cfg.seismic,
            },
            "note": "Category keyword map is a filename-matching heuristic configured via NIRMAN_CATEGORY_* env vars, not a column in the database. Edit it to match your real file names.",
        }
        return jsonify(out)
    finally:
        conn.close()


@app.route("/api/nirman/analyze", methods=["POST"])
def analyze():
    body = request.get_json(silent=True) or {}
    if not isinstance(body, dict) or body.get("latitude") is None or body.get("longitude") is None:
        return jsonify({"error": "latitude and longitude are required"}), 400
    for field, limit in (("latitude", 90), ("longitude", 180)):
        value = body[field]
        if type(value) not in (float, int) or not -limit <= value <= limit:
            return jsonify(error=f"Invalid {field}"), 400
    if not _mysql_reachable():
        return jsonify({"error": "Database unreachable - cannot analyze site"}), 503

    conn = db_conn()
    try:
        repo = NirmanRepository(conn)
        service = NirmanAnalysisService(repo, _cfg)
        result = service.analyze(body)
        return jsonify(result)
    finally:
        conn.close()


@app.route("/api/nirman/explain", methods=["POST"])
def explain():
    """
    Shape is fixed to always match the Android app's ExplainResponse DTO
    (network.model.ExplainResponse: `answer: String`, `sources: List<String>`),
    regardless of which branch runs below. Earlier versions of this endpoint
    returned `answer` as a String in one branch and as a JSON array of result
    objects in another - that is NOT safe for a statically-typed Gson model
    and would throw a JsonSyntaxException on the Android side. Never revert
    `answer` to anything but a plain string.
    """
    body = request.get_json(silent=True) or {}
    question = (body.get("question") or "").strip()

    if not question:
        return jsonify({"answer": "Please ask a question.", "sources": []}), 400

    if not _rag.available:
        return jsonify({
            "answer": f"RAG endpoint not connected. No vector index found at {NIRMAN_VECTOR_DB_DIR}. "
                      f"Run `python app.py setup` first to build it.",
            "sources": [],
        })

    try:
        results = _rag.search(question, top_k=3)
        if not results:
            return jsonify({"answer": "No relevant information was found in the loaded documents for that question.", "sources": []})

        # Compose a single plain-text answer from the top matching chunks, and
        # list their filenames separately in `sources` - matching ExplainResponse.
        answer_parts = [r["text"] for r in results]
        answer = "\n\n".join(answer_parts)
        sources = [r["source"] for r in results]
        return jsonify({"answer": answer, "sources": sources})
    except Exception as e:
        return jsonify({"error": "RAG lookup failed", "detail": str(e)}), 502


# =====================================================================
# MAIN
# =====================================================================

def _write_setup_state(data_dir: Path, vector_db_dir: Path, counts: dict, chunk_count) -> None:
    state = {
        "updated_at": datetime.datetime.now(datetime.timezone.utc).isoformat().replace("+00:00", "Z"),
        "mysql_database": MYSQL_DATABASE,
        "table_row_counts": counts,
        "vector_db_dir": str(vector_db_dir),
        "vector_db_chunk_count": chunk_count,
    }
    try:
        (data_dir / NIRMAN_SETUP_STATE_FILENAME).write_text(json.dumps(state, indent=2), encoding="utf-8")
    except OSError as e:
        logger.warning("[STATE] Could not write %s: %s", NIRMAN_SETUP_STATE_FILENAME, e)


def cmd_setup(args):
    if not MYSQL_PASSWORD and not args.allow_empty_password:
        logger.error(
            "MYSQL_PASSWORD is not set. Create a file named .env in this same folder "
            "(next to app.py) containing a line like:\n"
            "    MYSQL_PASSWORD=your_actual_mysql_password\n"
            "Or pass --allow-empty-password if your MySQL root user really has no password."
        )
        return 1

    data_dir = Path(args.data_dir)
    vector_db_dir = Path(args.vector_db_dir)
    if not data_dir.exists():
        logger.error(f"Data dir not found: {data_dir}. Create it and drop your data zip there first.")
        return 1

    print("=" * 70)
    print("  NIRMAN — database + vector store setup")
    print(f"  Data dir:      {data_dir}")
    print(f"  Vector DB dir: {vector_db_dir}")
    print(f"  MySQL:         {MYSQL_USER}@{MYSQL_HOST}:{MYSQL_PORT}/{MYSQL_DATABASE}")
    print("=" * 70)

    log("STEP 0/4 — checking for already-extracted data...")
    extracted_dir = extract_all_zips(data_dir)

    log("STEP 1/4 — ensuring MySQL schema...")
    try:
        ensure_schema()
    except pymysql.err.OperationalError as e:
        if e.args and e.args[0] == 1045:
            logger.error(
                "MySQL rejected your credentials (Access denied for user '%s'@'%s'). "
                "The MYSQL_PASSWORD in your .env does not match your actual MySQL "
                "password. Fix .env and re-run.", MYSQL_USER, MYSQL_HOST,
            )
        else:
            logger.error(f"Could not connect to / set up MySQL: {e}")
        return 1
    except Exception as e:
        logger.error(f"Could not connect to / set up MySQL: {e}")
        return 1

    if args.reset:
        reset_tables()

    conn = db_conn()
    try:
        existing = {
            "spatial_features": _table_row_count(conn, "spatial_features"),
            "ftl_buffer_rules": _table_row_count(conn, "ftl_buffer_rules"),
            "building_rule_bands": _table_row_count(conn, "building_rule_bands"),
            "building_highrise_bands": _table_row_count(conn, "building_highrise_bands"),
            "groundwater_district": _table_row_count(conn, "groundwater_district"),
            "rainfall_daily": _table_row_count(conn, "rainfall_daily"),
        }
        log(f"[REUSE CHECK] Existing row counts: {existing}")

        if args.skip_spatial:
            log("STEP 2/4 — skipped (--skip-spatial).")
        elif not args.reset and existing["spatial_features"] > 0:
            log(f"STEP 2/4 — reusing {existing['spatial_features']} existing spatial_features rows (pass --reset to rebuild).")
        else:
            log("STEP 2/4 — ingesting spatial layers (this can take a few minutes)...")
            ingest_spatial(conn, extracted_dir)

        log("STEP 3/4 — structured rule tables...")
        if not args.reset and existing["ftl_buffer_rules"] > 0:
            log(f"  [FTL RULES] Reusing {existing['ftl_buffer_rules']} existing rows.")
        else:
            ingest_ftl_rules(conn, extracted_dir)

        if not args.reset and existing["building_rule_bands"] > 0:
            log(f"  [BUILDING RULES] Reusing {existing['building_rule_bands']} setback bands, "
                f"{existing['building_highrise_bands']} high-rise bands.")
        else:
            ingest_building_rules(conn, extracted_dir)

        if not args.reset and existing["groundwater_district"] > 0:
            log(f"  [GROUNDWATER] Reusing {existing['groundwater_district']} existing district rows.")
        else:
            ingest_groundwater(conn, extracted_dir)

        if not args.reset and existing["rainfall_daily"] > 0:
            log(f"  [RAINFALL] Reusing {existing['rainfall_daily']} existing rows.")
        else:
            ingest_rainfall(conn, extracted_dir)

        final_counts = {
            "spatial_features": _table_row_count(conn, "spatial_features"),
            "ftl_buffer_rules": _table_row_count(conn, "ftl_buffer_rules"),
            "building_rule_bands": _table_row_count(conn, "building_rule_bands"),
            "building_highrise_bands": _table_row_count(conn, "building_highrise_bands"),
            "groundwater_district": _table_row_count(conn, "groundwater_district"),
            "rainfall_daily": _table_row_count(conn, "rainfall_daily"),
        }
    finally:
        conn.close()

    vector_already_built = (vector_db_dir / "index.faiss").exists()
    if not args.reset and not args.rebuild_vector_db and vector_already_built:
        try:
            existing_cfg = json.loads((vector_db_dir / "config.json").read_text(encoding="utf-8"))
            chunk_count = existing_cfg.get("chunk_count", "unknown")
        except Exception:
            chunk_count = "unknown"
        log(f"STEP 4/4 — reusing existing vector store at {vector_db_dir} ({chunk_count} chunks). "
            f"Pass --reset or --rebuild-vector-db to rebuild.")
    else:
        log("STEP 4/4 — building FAISS vector store (downloads the embedding model on first run)...")
        chunk_count = build_vector_db(extracted_dir, vector_db_dir)

    _write_setup_state(data_dir, vector_db_dir, final_counts, chunk_count)

    print("=" * 70)
    print("  DONE")
    print(f"  MySQL database '{MYSQL_DATABASE}' ready at {MYSQL_HOST}:{MYSQL_PORT}")
    print(f"  Row counts: {final_counts}")
    print(f"  Vector DB ({chunk_count} chunks) at {vector_db_dir}")
    print(f"  State recorded in {data_dir / NIRMAN_SETUP_STATE_FILENAME}")
    print("  Run `python app.py serve` next to start the API.")
    print("=" * 70)

    if args.test_query:
        log(f"Running test query against the vector DB: {args.test_query!r}")
        rag = RagEngine(vector_db_dir)
        for r in rag.search(args.test_query):
            print(f"  [{r['score']}] ({r['source']}) {r['text'][:200]}")

    return 0


def _detect_lan_ip():
    return "127.0.0.1"


def cmd_serve(args):
    print(f"Local health check: http://{args.host}:{args.port}/api/nirman/health")
    app.run(host=args.host, port=args.port, debug=args.debug)
    return 0


def build_arg_parser():
    ap = argparse.ArgumentParser(description="NIRMAN backend — setup and/or serve.")
    sub = ap.add_subparsers(dest="command")

    setup_p = sub.add_parser("setup", help="Extract data, load MySQL, build the FAISS vector store (skips work already done).")
    setup_p.add_argument("--data-dir", default=NIRMAN_DATA_DIR)
    setup_p.add_argument("--vector-db-dir", default=NIRMAN_VECTOR_DB_DIR)
    setup_p.add_argument("--reset", action="store_true", help="Truncate all NIRMAN data tables and force a full rebuild, including the vector store.")
    setup_p.add_argument("--skip-spatial", action="store_true", help="Skip GeoJSON/KML ingestion even if the table is empty.")
    setup_p.add_argument("--rebuild-vector-db", action="store_true", help="Force rebuilding ONLY the FAISS vector store, leaving MySQL data alone.")
    setup_p.add_argument("--test-query", default=None, help="Run a test query against the vector DB after building it.")
    setup_p.add_argument("--allow-empty-password", action="store_true", help="Proceed even if MYSQL_PASSWORD is unset.")
    setup_p.set_defaults(func=cmd_setup)

    serve_p = sub.add_parser("serve", help="Start the Flask API.")
    serve_p.add_argument("--host", default="127.0.0.1")
    serve_p.add_argument("--port", type=int, default=8080)
    serve_p.add_argument("--debug", action="store_true")
    serve_p.set_defaults(func=cmd_serve)

    all_p = sub.add_parser("all", help="Run setup (reusing existing data), then serve.")
    all_p.add_argument("--data-dir", default=NIRMAN_DATA_DIR)
    all_p.add_argument("--vector-db-dir", default=NIRMAN_VECTOR_DB_DIR)
    all_p.add_argument("--reset", action="store_true")
    all_p.add_argument("--skip-spatial", action="store_true")
    all_p.add_argument("--rebuild-vector-db", action="store_true")
    all_p.add_argument("--test-query", default=None)
    all_p.add_argument("--allow-empty-password", action="store_true")
    all_p.add_argument("--host", default="127.0.0.1")
    all_p.add_argument("--port", type=int, default=8080)
    all_p.add_argument("--debug", action="store_true")

    def cmd_all(args):
        rc = cmd_setup(args)
        if rc != 0:
            return rc
        return cmd_serve(args)

    all_p.set_defaults(func=cmd_all)
    return ap


def main() -> int:
    ap = build_arg_parser()
    argv = sys.argv[1:]
    if not argv:
        # No subcommand given -> run the whole thing: setup (reusing
        # whatever's already loaded/embedded), then serve.
        argv = ["all"]
    args = ap.parse_args(argv)
    return args.func(args)


if __name__ == "__main__":
    sys.exit(main())