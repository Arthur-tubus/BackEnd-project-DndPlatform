package com.yourteam.dnd.scheduling;

import org.quartz.JobDataMap;

/** Явне читання параметрів із JobDataMap: відсутній або хибний ключ дає зрозумілу помилку, а не тихе значення. */
final class JobParams {

    private JobParams() {
    }

    static String requireString(JobDataMap data, String key) {
        Object value = data.get(key);
        if (value == null) {
            throw new IllegalArgumentException("відсутній параметр '" + key + "'");
        }
        return value.toString();
    }

    static int requireInt(JobDataMap data, String key) {
        Object value = data.get(key);
        if (value == null) {
            throw new IllegalArgumentException("відсутній параметр '" + key + "'");
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(value.toString().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("параметр '" + key + "' має бути цілим числом, а не '" + value + "'");
        }
    }

    static boolean requireBoolean(JobDataMap data, String key) {
        Object value = data.get(key);
        if (value == null) {
            throw new IllegalArgumentException("відсутній параметр '" + key + "'");
        }
        if (value instanceof Boolean flag) {
            return flag;
        }
        String text = value.toString().trim();
        if (text.equalsIgnoreCase("true")) {
            return true;
        }
        if (text.equalsIgnoreCase("false")) {
            return false;
        }
        throw new IllegalArgumentException("параметр '" + key + "' має бути true або false, а не '" + value + "'");
    }
}
