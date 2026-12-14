package com.nirman.app.utils;

import org.osmdroid.tileprovider.tilesource.ITileSource;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.MapTileIndex;

/**
 * Free, no-API-key tile sources for osmdroid, mirroring what the Flutter sibling app gets for
 * free out of the box from flutter_map + OpenStreetMap. Google Maps' setMapType() cycle
 * (NORMAL / SATELLITE / TERRAIN) is reproduced here using three different free tile providers
 * instead of three modes of one paid SDK - no Cloud billing, no API key, no SHA-1 registration.
 */
public final class MapTileSources {
    private MapTileSources() { }

    /** Standard street map - OpenStreetMap "Mapnik" tiles (same source flutter_map uses by default). */
    public static final ITileSource STANDARD = TileSourceFactory.MAPNIK;

    /** Terrain/topographic tiles - OpenTopoMap (free, no key). */
    public static final ITileSource TERRAIN = new XYTileSource(
            "OpenTopoMap",
            0, 17, 256, ".png",
            new String[]{
                    "https://a.tile.opentopomap.org/",
                    "https://b.tile.opentopomap.org/",
                    "https://c.tile.opentopomap.org/"
            });

    /** Satellite imagery - Esri World Imagery (free for reasonable use, no key). Esri's REST
     *  tile endpoint uses z/y/x order, unlike the z/x/y order XYTileSource assumes, so this
     *  needs a small custom subclass rather than plain XYTileSource. */
    public static final ITileSource SATELLITE = new OnlineTileSourceBase(
            "EsriWorldImagery", 0, 19, 256, ".jpg",
            new String[]{"https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"}) {
        @Override
        public String getTileURLString(long pMapTileIndex) {
            return getBaseUrl()
                    + MapTileIndex.getZoom(pMapTileIndex) + "/"
                    + MapTileIndex.getY(pMapTileIndex) + "/"
                    + MapTileIndex.getX(pMapTileIndex);
        }
    };

    /** The cycle order used by the map-type FAB: Standard -> Satellite -> Terrain -> back. */
    public static final ITileSource[] CYCLE = {STANDARD, SATELLITE, TERRAIN};
}
