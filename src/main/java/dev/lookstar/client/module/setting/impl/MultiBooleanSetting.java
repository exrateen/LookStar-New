package dev.lookstar.client.module.setting.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import dev.lookstar.client.module.setting.ModuleSetting;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

public class MultiBooleanSetting extends ModuleSetting {
    private final String[] options;
    private final boolean[] states;
    private String exclusiveOption = null;

    // Конструктор теперь принимает список дефолтных опций (которые будут включены сразу)
    public MultiBooleanSetting(String name, List<String> defaultEnabled, String... options) {
        super(name);
        this.options = options;
        this.states = new boolean[options.length];

        // Включаем опции, которые есть в списке defaultEnabled
        for (int i = 0; i < options.length; i++) {
            if (defaultEnabled.contains(options[i])) {
                states[i] = true;
            }
        }
    }

    // Перегруженный конструктор для удобства (если ничего не нужно включать по дефолту)
    public MultiBooleanSetting(String name, String... options) {
        this(name, List.of(), options);
    }

    public MultiBooleanSetting setExclusive(String exclusiveOption) {
        this.exclusiveOption = exclusiveOption;
        return this;
    }

    public void toggle(int index) {
        if (index < 0 || index >= states.length) return;

        boolean newValue = !states[index];

        if (options[index].equals(exclusiveOption) && newValue) {
            Arrays.fill(states, false);
        } else if (exclusiveOption != null && isEnabled(exclusiveOption) && newValue) {
            for (int i = 0; i < options.length; i++) {
                if (options[i].equals(exclusiveOption)) states[i] = false;
            }
        }

        states[index] = newValue;
        triggerSave();
    }

    public boolean isEnabled(String option) {
        for (int i = 0; i < options.length; i++) {
            if (options[i].equalsIgnoreCase(option)) return states[i];
        }
        return false;
    }

    public String[] getOptions() { return options; }
    public boolean[] getStates() { return states; }

    @Override
    public JsonElement save() {
        JsonArray array = new JsonArray();
        for (boolean state : states) array.add(state);
        return array;
    }

    @Override
    public MultiBooleanSetting setVisible(Supplier<Boolean> visibility) {
        setVisibilitySupplier(visibility);
        return this;
    }

    @Override
    public void load(JsonElement element) {
        if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            for (int i = 0; i < array.size() && i < states.length; i++) {
                states[i] = array.get(i).getAsBoolean();
            }
        }
    }
}

//package dev.lookstar.client.module.setting.impl;
//
//import com.google.gson.JsonArray;
//import com.google.gson.JsonElement;
//import dev.lookstar.client.module.setting.ModuleSetting;
//
//import java.util.function.Supplier;
//
//public class MultiBooleanSetting extends ModuleSetting {
//    private final String[] options;
//    private final boolean[] states;
//    private String exclusiveOption = null;
//
//    public MultiBooleanSetting(String name, String... options) {
//        super(name);
//        this.options = options;
//        this.states = new boolean[options.length];
//    }
//
//    public MultiBooleanSetting setExclusive(String exclusiveOption) {
//        this.exclusiveOption = exclusiveOption;
//        return this;
//    }
//
//    public void toggle(int index) {
//        if (index < 0 || index >= states.length) return;
//
//        boolean newValue = !states[index];
//
//        // Логика эксклюзивности: если включаем эксклюзив, выключаем остальные
//        if (exclusiveOption != null && options[index].equals(exclusiveOption) && newValue) {
//            for (int i = 0; i < states.length; i++) states[i] = false;
//        }
//        // Если включаем любой другой, выключаем эксклюзив
//        else if (exclusiveOption != null && isEnabled(exclusiveOption) && newValue) {
//            for (int i = 0; i < options.length; i++) {
//                if (options[i].equals(exclusiveOption)) states[i] = false;
//            }
//        }
//
//        states[index] = newValue;
//        triggerSave();
//    }
//
//    public boolean isEnabled(String option) {
//        for (int i = 0; i < options.length; i++) {
//            if (options[i].equalsIgnoreCase(option)) return states[i];
//        }
//        return false;
//    }
//
//    public String[] getOptions() {
//        return options;
//    }
//
//    public boolean[] getStates() {
//        return states;
//    }
//
//    @Override
//    public JsonElement save() {
//        JsonArray array = new JsonArray();
//        for (boolean state : states) {
//            array.add(state);
//        }
//        return array;
//    }
//
//    @Override
//    public MultiBooleanSetting setVisible(Supplier<Boolean> visibility) {
//        setVisibilitySupplier(visibility);
//        return this;
//    }
//
//    @Override
//    public void load(JsonElement element) {
//        if (element.isJsonArray()) {
//            JsonArray array = element.getAsJsonArray();
//            for (int i = 0; i < array.size() && i < states.length; i++) {
//                states[i] = array.get(i).getAsBoolean();
//            }
//        }
//    }
//}

//package dev.lookstar.client.module.setting.impl;
//
//import com.google.gson.JsonArray;
//import com.google.gson.JsonElement;
//import dev.lookstar.client.module.setting.ModuleSetting;
//
//import java.util.Arrays;
//import java.util.List;
//import java.util.function.Supplier;
//
//public class MultiBooleanSetting extends ModuleSetting {
//    private final String[] options;
//    private final boolean[] states;
//    private String exclusiveOption = null;
//
//    // Конструктор теперь принимает список дефолтных опций (которые будут включены сразу)
//    public MultiBooleanSetting(String name, List<String> defaultEnabled, String... options) {
//        super(name);
//        this.options = options;
//        this.states = new boolean[options.length];
//
//        // Включаем опции, которые есть в списке defaultEnabled
//        for (int i = 0; i < options.length; i++) {
//            if (defaultEnabled.contains(options[i])) {
//                states[i] = true;
//            }
//        }
//    }
//
//    // Перегруженный конструктор для удобства (если ничего не нужно включать по дефолту)
//    public MultiBooleanSetting(String name, String... options) {
//        this(name, Arrays.asList(), options);
//    }
//
//    public MultiBooleanSetting setExclusive(String exclusiveOption) {
//        this.exclusiveOption = exclusiveOption;
//        return this;
//    }
//
//    public void toggle(int index) {
//        if (index < 0 || index >= states.length) return;
//
//        boolean newValue = !states[index];
//
//        if (options[index].equals(exclusiveOption) && newValue) {
//            for (int i = 0; i < states.length; i++) states[i] = false;
//        } else if (exclusiveOption != null && isEnabled(exclusiveOption) && newValue) {
//            for (int i = 0; i < options.length; i++) {
//                if (options[i].equals(exclusiveOption)) states[i] = false;
//            }
//        }
//
//        states[index] = newValue;
//        triggerSave();
//    }
//
//    public boolean isEnabled(String option) {
//        for (int i = 0; i < options.length; i++) {
//            if (options[i].equalsIgnoreCase(option)) return states[i];
//        }
//        return false;
//    }
//
//    public String[] getOptions() { return options; }
//    public boolean[] getStates() { return states; }
//
//    @Override
//    public JsonElement save() {
//        JsonArray array = new JsonArray();
//        for (boolean state : states) array.add(state);
//        return array;
//    }
//
//    @Override
//    public MultiBooleanSetting setVisible(Supplier<Boolean> visibility) {
//        setVisibilitySupplier(visibility);
//        return this;
//    }
//
//    @Override
//    public void load(JsonElement element) {
//        if (element.isJsonArray()) {
//            JsonArray array = element.getAsJsonArray();
//            for (int i = 0; i < array.size() && i < states.length; i++) {
//                states[i] = array.get(i).getAsBoolean();
//            }
//        }
//    }
//}
//
////package dev.lookstar.client.module.setting.impl;
////
////import com.google.gson.JsonArray;
////import com.google.gson.JsonElement;
////import dev.lookstar.client.module.setting.ModuleSetting;
////
////import java.util.function.Supplier;
////
////public class MultiBooleanSetting extends ModuleSetting {
////    private final String[] options;
////    private final boolean[] states;
////    private String exclusiveOption = null;
////
////    public MultiBooleanSetting(String name, String... options) {
////        super(name);
////        this.options = options;
////        this.states = new boolean[options.length];
////    }
////
////    public MultiBooleanSetting setExclusive(String exclusiveOption) {
////        this.exclusiveOption = exclusiveOption;
////        return this;
////    }
////
////    public void toggle(int index) {
////        if (index < 0 || index >= states.length) return;
////
////        boolean newValue = !states[index];
////
////        // Логика эксклюзивности: если включаем эксклюзив, выключаем остальные
////        if (exclusiveOption != null && options[index].equals(exclusiveOption) && newValue) {
////            for (int i = 0; i < states.length; i++) states[i] = false;
////        }
////        // Если включаем любой другой, выключаем эксклюзив
////        else if (exclusiveOption != null && isEnabled(exclusiveOption) && newValue) {
////            for (int i = 0; i < options.length; i++) {
////                if (options[i].equals(exclusiveOption)) states[i] = false;
////            }
////        }
////
////        states[index] = newValue;
////        triggerSave();
////    }
////
////    public boolean isEnabled(String option) {
////        for (int i = 0; i < options.length; i++) {
////            if (options[i].equalsIgnoreCase(option)) return states[i];
////        }
////        return false;
////    }
////
////    public String[] getOptions() {
////        return options;
////    }
////
////    public boolean[] getStates() {
////        return states;
////    }
////
////    @Override
////    public JsonElement save() {
////        JsonArray array = new JsonArray();
////        for (boolean state : states) {
////            array.add(state);
////        }
////        return array;
////    }
////
////    @Override
////    public MultiBooleanSetting setVisible(Supplier<Boolean> visibility) {
////        setVisibilitySupplier(visibility);
////        return this;
////    }
////
////    @Override
////    public void load(JsonElement element) {
////        if (element.isJsonArray()) {
////            JsonArray array = element.getAsJsonArray();
////            for (int i = 0; i < array.size() && i < states.length; i++) {
////                states[i] = array.get(i).getAsBoolean();
////            }
////        }
////    }
////}

//package dev.lookstar.client.module.setting.impl;
//
//import com.google.gson.JsonArray;
//import com.google.gson.JsonElement;
//import dev.lookstar.client.module.setting.ModuleSetting;
//
//import java.util.Arrays;
//import java.util.List;
//import java.util.function.Supplier;
//
//public class MultiBooleanSetting extends ModuleSetting {
//    private final String[] options;
//    private final boolean[] states;
//    private String exclusiveOption = null;
//
//    // Конструктор теперь принимает список дефолтных опций (которые будут включены сразу)
//    public MultiBooleanSetting(String name, List<String> defaultEnabled, String... options) {
//        super(name);
//        this.options = options;
//        this.states = new boolean[options.length];
//
//        // Включаем опции, которые есть в списке defaultEnabled
//        for (int i = 0; i < options.length; i++) {
//            if (defaultEnabled.contains(options[i])) {
//                states[i] = true;
//            }
//        }
//    }
//
//    // Перегруженный конструктор для удобства (если ничего не нужно включать по дефолту)
//    public MultiBooleanSetting(String name, String... options) {
//        this(name, Arrays.asList(), options);
//    }
//
//    public MultiBooleanSetting setExclusive(String exclusiveOption) {
//        this.exclusiveOption = exclusiveOption;
//        return this;
//    }
//
//    public void toggle(int index) {
//        if (index < 0 || index >= states.length) return;
//
//        boolean newValue = !states[index];
//
//        if (options[index].equals(exclusiveOption) && newValue) {
//            Arrays.fill(states, false);
//        } else if (exclusiveOption != null && isEnabled(exclusiveOption) && newValue) {
//            for (int i = 0; i < options.length; i++) {
//                if (options[i].equals(exclusiveOption)) states[i] = false;
//            }
//        }
//
//        states[index] = newValue;
//        triggerSave();
//    }
//
//    public boolean isEnabled(String option) {
//        for (int i = 0; i < options.length; i++) {
//            if (options[i].equalsIgnoreCase(option)) return states[i];
//        }
//        return false;
//    }
//
//    public String[] getOptions() { return options; }
//    public boolean[] getStates() { return states; }
//
//    @Override
//    public JsonElement save() {
//        JsonArray array = new JsonArray();
//        for (boolean state : states) array.add(state);
//        return array;
//    }
//
//    @Override
//    public MultiBooleanSetting setVisible(Supplier<Boolean> visibility) {
//        setVisibilitySupplier(visibility);
//        return this;
//    }
//
//    @Override
//    public void load(JsonElement element) {
//        if (element.isJsonArray()) {
//            JsonArray array = element.getAsJsonArray();
//            for (int i = 0; i < array.size() && i < states.length; i++) {
//                states[i] = array.get(i).getAsBoolean();
//            }
//        }
//    }
//}
//
////package dev.lookstar.client.module.setting.impl;
////
////import com.google.gson.JsonArray;
////import com.google.gson.JsonElement;
////import dev.lookstar.client.module.setting.ModuleSetting;
////
////import java.util.function.Supplier;
////
////public class MultiBooleanSetting extends ModuleSetting {
////    private final String[] options;
////    private final boolean[] states;
////    private String exclusiveOption = null;
////
////    public MultiBooleanSetting(String name, String... options) {
////        super(name);
////        this.options = options;
////        this.states = new boolean[options.length];
////    }
////
////    public MultiBooleanSetting setExclusive(String exclusiveOption) {
////        this.exclusiveOption = exclusiveOption;
////        return this;
////    }
////
////    public void toggle(int index) {
////        if (index < 0 || index >= states.length) return;
////
////        boolean newValue = !states[index];
////
////        // Логика эксклюзивности: если включаем эксклюзив, выключаем остальные
////        if (exclusiveOption != null && options[index].equals(exclusiveOption) && newValue) {
////            for (int i = 0; i < states.length; i++) states[i] = false;
////        }
////        // Если включаем любой другой, выключаем эксклюзив
////        else if (exclusiveOption != null && isEnabled(exclusiveOption) && newValue) {
////            for (int i = 0; i < options.length; i++) {
////                if (options[i].equals(exclusiveOption)) states[i] = false;
////            }
////        }
////
////        states[index] = newValue;
////        triggerSave();
////    }
////
////    public boolean isEnabled(String option) {
////        for (int i = 0; i < options.length; i++) {
////            if (options[i].equalsIgnoreCase(option)) return states[i];
////        }
////        return false;
////    }
////
////    public String[] getOptions() {
////        return options;
////    }
////
////    public boolean[] getStates() {
////        return states;
////    }
////
////    @Override
////    public JsonElement save() {
////        JsonArray array = new JsonArray();
////        for (boolean state : states) {
////            array.add(state);
////        }
////        return array;
////    }
////
////    @Override
////    public MultiBooleanSetting setVisible(Supplier<Boolean> visibility) {
////        setVisibilitySupplier(visibility);
////        return this;
////    }
////
////    @Override
////    public void load(JsonElement element) {
////        if (element.isJsonArray()) {
////            JsonArray array = element.getAsJsonArray();
////            for (int i = 0; i < array.size() && i < states.length; i++) {
////                states[i] = array.get(i).getAsBoolean();
////            }
////        }
////    }
////}
//
////package dev.lookstar.client.module.setting.impl;
////
////import com.google.gson.JsonArray;
////import com.google.gson.JsonElement;
////import dev.lookstar.client.module.setting.ModuleSetting;
////
////import java.util.Arrays;
////import java.util.List;
////import java.util.function.Supplier;
////
////public class MultiBooleanSetting extends ModuleSetting {
////    private final String[] options;
////    private final boolean[] states;
////    private String exclusiveOption = null;
////
////    // Конструктор теперь принимает список дефолтных опций (которые будут включены сразу)
////    public MultiBooleanSetting(String name, List<String> defaultEnabled, String... options) {
////        super(name);
////        this.options = options;
////        this.states = new boolean[options.length];
////
////        // Включаем опции, которые есть в списке defaultEnabled
////        for (int i = 0; i < options.length; i++) {
////            if (defaultEnabled.contains(options[i])) {
////                states[i] = true;
////            }
////        }
////    }
////
////    // Перегруженный конструктор для удобства (если ничего не нужно включать по дефолту)
////    public MultiBooleanSetting(String name, String... options) {
////        this(name, Arrays.asList(), options);
////    }
////
////    public MultiBooleanSetting setExclusive(String exclusiveOption) {
////        this.exclusiveOption = exclusiveOption;
////        return this;
////    }
////
////    public void toggle(int index) {
////        if (index < 0 || index >= states.length) return;
////
////        boolean newValue = !states[index];
////
////        if (options[index].equals(exclusiveOption) && newValue) {
////            for (int i = 0; i < states.length; i++) states[i] = false;
////        } else if (exclusiveOption != null && isEnabled(exclusiveOption) && newValue) {
////            for (int i = 0; i < options.length; i++) {
////                if (options[i].equals(exclusiveOption)) states[i] = false;
////            }
////        }
////
////        states[index] = newValue;
////        triggerSave();
////    }
////
////    public boolean isEnabled(String option) {
////        for (int i = 0; i < options.length; i++) {
////            if (options[i].equalsIgnoreCase(option)) return states[i];
////        }
////        return false;
////    }
////
////    public String[] getOptions() { return options; }
////    public boolean[] getStates() { return states; }
////
////    @Override
////    public JsonElement save() {
////        JsonArray array = new JsonArray();
////        for (boolean state : states) array.add(state);
////        return array;
////    }
////
////    @Override
////    public MultiBooleanSetting setVisible(Supplier<Boolean> visibility) {
////        setVisibilitySupplier(visibility);
////        return this;
////    }
////
////    @Override
////    public void load(JsonElement element) {
////        if (element.isJsonArray()) {
////            JsonArray array = element.getAsJsonArray();
////            for (int i = 0; i < array.size() && i < states.length; i++) {
////                states[i] = array.get(i).getAsBoolean();
////            }
////        }
////    }
////}
////
//////package dev.lookstar.client.module.setting.impl;
//////
//////import com.google.gson.JsonArray;
//////import com.google.gson.JsonElement;
//////import dev.lookstar.client.module.setting.ModuleSetting;
//////
//////import java.util.function.Supplier;
//////
//////public class MultiBooleanSetting extends ModuleSetting {
//////    private final String[] options;
//////    private final boolean[] states;
//////    private String exclusiveOption = null;
//////
//////    public MultiBooleanSetting(String name, String... options) {
//////        super(name);
//////        this.options = options;
//////        this.states = new boolean[options.length];
//////    }
//////
//////    public MultiBooleanSetting setExclusive(String exclusiveOption) {
//////        this.exclusiveOption = exclusiveOption;
//////        return this;
//////    }
//////
//////    public void toggle(int index) {
//////        if (index < 0 || index >= states.length) return;
//////
//////        boolean newValue = !states[index];
//////
//////        // Логика эксклюзивности: если включаем эксклюзив, выключаем остальные
//////        if (exclusiveOption != null && options[index].equals(exclusiveOption) && newValue) {
//////            for (int i = 0; i < states.length; i++) states[i] = false;
//////        }
//////        // Если включаем любой другой, выключаем эксклюзив
//////        else if (exclusiveOption != null && isEnabled(exclusiveOption) && newValue) {
//////            for (int i = 0; i < options.length; i++) {
//////                if (options[i].equals(exclusiveOption)) states[i] = false;
//////            }
//////        }
//////
//////        states[index] = newValue;
//////        triggerSave();
//////    }
//////
//////    public boolean isEnabled(String option) {
//////        for (int i = 0; i < options.length; i++) {
//////            if (options[i].equalsIgnoreCase(option)) return states[i];
//////        }
//////        return false;
//////    }
//////
//////    public String[] getOptions() {
//////        return options;
//////    }
//////
//////    public boolean[] getStates() {
//////        return states;
//////    }
//////
//////    @Override
//////    public JsonElement save() {
//////        JsonArray array = new JsonArray();
//////        for (boolean state : states) {
//////            array.add(state);
//////        }
//////        return array;
//////    }
//////
//////    @Override
//////    public MultiBooleanSetting setVisible(Supplier<Boolean> visibility) {
//////        setVisibilitySupplier(visibility);
//////        return this;
//////    }
//////
//////    @Override
//////    public void load(JsonElement element) {
//////        if (element.isJsonArray()) {
//////            JsonArray array = element.getAsJsonArray();
//////            for (int i = 0; i < array.size() && i < states.length; i++) {
//////                states[i] = array.get(i).getAsBoolean();
//////            }
//////        }
//////    }
//////}