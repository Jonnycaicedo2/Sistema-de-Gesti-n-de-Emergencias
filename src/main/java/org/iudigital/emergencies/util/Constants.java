package org.iudigital.emergencies.util;


public class Constants {
    public static final int NUM_OPERATORS = 3;
    public static final int NUM_DISPATCHERS = 2;
    public static final int NUM_AMBULANCES = 5;
    public static final int NUM_MEDICAL_TEAMS = 7;
    public static final int MONITORING_INTERVAL_SECONDS = 5;
    public static final int SIMULATION_MIN_INTERVAL_MS = 3000;
    public static final int SIMULATION_MAX_INTERVAL_MS = 15000;

    // Tiempos de simulación (milisegundos)
    public static final int OPERATOR_PROCESSING_MIN = 1000;
    public static final int OPERATOR_PROCESSING_MAX = 3000;
    public static final int TRAVEL_TIME_MIN = 2000;
    public static final int TRAVEL_TIME_MAX = 5000;

    private Constants() {
        // Utility class
    }
}