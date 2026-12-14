package com.nirman.app.utils;

/**
 * The NIRMAN backend (final.py / NirmanAnalysisService) always expects plotArea in square
 * meters and roadWidth in meters — it does NOT read the "plotUnit" field to convert
 * anything server-side (see AnalyzeRequest's javadoc). So conversion has to happen here,
 * on the Android side, before the request is sent, using whatever unit the user picked in
 * the Plot Details screen's spinners (@array/area_units, @array/road_width_units).
 */
public final class UnitConversionUtils {
    private UnitConversionUtils() { }

    private static final double SQFT_TO_SQM = 0.09290304;
    private static final double SQYARD_TO_SQM = 0.83612736;
    private static final double ACRE_TO_SQM = 4046.8564224;
    private static final double FOOT_TO_METER = 0.3048;

    /** areaUnit is one of the literal strings in @array/area_units. */
    public static double areaToSquareMeters(double value, String areaUnit) {
        if (areaUnit == null) return value;
        switch (areaUnit.trim()) {
            case "Sq. Ft":
                return value * SQFT_TO_SQM;
            case "Sq. Yards":
                return value * SQYARD_TO_SQM;
            case "Acres":
                return value * ACRE_TO_SQM;
            case "Sq. Meters":
            default:
                return value;
        }
    }

    /** widthUnit is one of the literal strings in @array/road_width_units. */
    public static double widthToMeters(double value, String widthUnit) {
        if (widthUnit == null) return value;
        switch (widthUnit.trim()) {
            case "Feet":
                return value * FOOT_TO_METER;
            case "Meters":
            default:
                return value;
        }
    }
}
