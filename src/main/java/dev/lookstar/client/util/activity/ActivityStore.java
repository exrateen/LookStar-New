package dev.lookstar.client.util.activity;

import java.util.Map;

public interface ActivityStore {

    Map<String, DailyActivityLog> load();

    void save(Map<String, DailyActivityLog> data);

    default String describe() {
        return getClass().getSimpleName();
    }
}
