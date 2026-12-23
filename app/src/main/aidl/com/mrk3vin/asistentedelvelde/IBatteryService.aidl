package com.mrk3vin.asistentedelvelde;

interface IBatteryService {
    void destroy() = 16777114;
    String readBatteryStats() = 1;
    void setDataSaver(boolean enabled) = 2;
    String listInstalledApps() = 3;
}
