package com.q50intouch.gauges.core;

/**
 * Vehicle signals the InTouch head unit exposes as Android sensors (vendor "Ygomi",
 * names VS_ID_*). Type numbers and scalings come from community measurements on V37
 * Q50/Q60 cars (bugjosh/appgarage-dash on a VR30DDTT, czpeanut/q50-app on a VQ35HR):
 * verify them against your own gauges.
 */
public final class Sig {
    private Sig() { }

    public static final int TORQUE = 12;          // Nm (VR30); signed motor torque on hybrids
    public static final int RPM = 13;
    public static final int COOLANT = 14;         // deg C
    public static final int OIL_TEMP = 15;        // deg C
    public static final int OIL_PRESSURE = 16;    // MPa on VR30
    public static final int SPEED = 17;           // km/h
    public static final int RANGE = 18;           // distance to empty
    public static final int FUEL_FINE = 19;
    public static final int LAT_G = 20;           // g
    public static final int LONG_G = 21;          // g
    public static final int GEAR = 22;            // P=1 R=2 N=3 D=4, M1..M7 = 16..22
    public static final int ACCEL_PEDAL = 23;     // percent
    public static final int BRAKE_PEDAL = 24;     // 0..90
    public static final int STEERING = 25;        // degrees, right positive
    public static final int REGEN = 26;
    public static final int ILLUMI = 27;          // day / night illumination
    public static final int ECO_MODE = 28;
    public static final int FUEL_HISTORY = 29;
    public static final int FUEL_AVERAGE = 30;
    public static final int FUEL_MOMENT = 31;
    public static final int POWER = 32;           // rpm x Nm on VR30
    public static final int DISPLAY_STYLE = 33;
    public static final int FLAT_TIRE = 34;       // bit field
    public static final int LOW_TIRE = 35;        // bit field
    public static final int TIRE_FR = 36;         // psi, 0.25 steps
    public static final int TIRE_FL = 37;
    public static final int TIRE_RR = 38;
    public static final int TIRE_RL = 39;
    public static final int TPMS_STATUS = 40;
    public static final int TIRE_SET_FRONT = 41;
    public static final int TIRE_SET_REAR = 42;
    public static final int ODOMETER = 43;
    public static final int FUEL_LOW = 44;
    public static final int HAND_BRAKE = 45;
    public static final int MARKET = 49;
    public static final int DOOR_SW = 50;         // bit field, 0 = all closed (VQ37 Q50)
    public static final int FLASH_INDICATOR = 51; // turn signals, 0 = off (VQ37 Q50)
    public static final int IOP_ILL = 52;

    /** Signals worth subscribing to at game rate. */
    public static final int[] FAST = {TORQUE, RPM, SPEED, LAT_G, LONG_G, GEAR, ACCEL_PEDAL, BRAKE_PEDAL, STEERING, POWER};

    public static boolean isFast(int type) {
        for (int f : FAST) if (f == type) return true;
        return false;
    }

    private static final String[] NAMES = new String[64];
    static {
        String[] n = {
            "EFFECTIVE_TORQUE", "ENGINE_RPM", "ENGINE_COOLANT_TEMPERATURE", "ENGINE_OIL_TEMPERATURE",
            "ENGINE_OIL_PRESSURE", "VEHICLE_SPEED", "DISTANCE_TO_EMPTY", "FUEL_CONSUMPTION_FINE",
            "TRANSVERSAL_ACCELERATION", "LONGITUDINAL_ACCELERATION", "GEAR_POSITION",
            "ACCELERATOR_PEDAL_POSITION", "BRAKE_PEDAL_POSITION", "STEERING_ANGLE", "REGENERATION",
            "ILLUMI", "ECO_MODE", "FUEL_CONSUMPTION_HISTORY", "AVERAGE_OF_FUEL_CONSUMPTION",
            "MOMENT_FUEL_CONSUMPTION", "ENGINE_POWER", "DISPLAY_STYLE", "FLAT_TIRE", "LOW_TIRE_PRESSURE",
            "TIRE_PRESSURE_DATA_FR", "TIRE_PRESSURE_DATA_FL", "TIRE_PRESSURE_DATA_RR", "TIRE_PRESSURE_DATA_RL",
            "TRANSMITTER_STATUS", "SETTING_PRESSURE_FRONT", "SETTING_PRESSURE_REAR", "DISTANCETOTALIZER",
            "FUEL_LOW", "HAND_BRAKE", "SELECT_PRESSURE_SUPPORT", "RESET_TPMS", "ICCExistance", "MARKET", "DOOR_SW",
            "FLASH_INDICATOR", "IOP_ILL"
        };
        for (int i = 0; i < n.length; i++) NAMES[12 + i] = n[i];
    }

    /** Known name for a type, without the VS_ID_ prefix, or null. */
    public static String name(int type) {
        return type >= 0 && type < NAMES.length ? NAMES[type] : null;
    }

    /** A short readable label for lists, e.g. "Engine oil temperature". */
    public static String pretty(String raw) {
        if (raw == null) return "Unknown";
        String s = raw.startsWith("VS_ID_") ? raw.substring(6) : raw;
        s = s.replace('_', ' ').toLowerCase();
        return s.length() == 0 ? "Unknown" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Gear enum to label: P R N D, or 1..7 in manual. */
    public static String gearLabel(float raw) {
        int g = Math.round(raw);
        switch (g) {
            case 1: return "P";
            case 2: return "R";
            case 3: return "N";
            case 4: return "D";
            default:
                if (g >= 16 && g <= 22) return String.valueOf(g - 15);
                return "–";
        }
    }

    public static boolean isManual(float raw) {
        int g = Math.round(raw);
        return g >= 16 && g <= 22;
    }
}
