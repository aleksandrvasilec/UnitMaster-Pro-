// converter_java.java — научный конвертер единиц на Java (консоль)

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.text.DecimalFormat;
import java.util.stream.Collectors;

public class ConverterJava {
    // ---------- СТАТИЧЕСКАЯ БАЗА ДАННЫХ ----------
    private static final Map<String, Category> categories = new LinkedHashMap<>();

    static {
        // Длина
        Map<String, Double> lengthUnits = new LinkedHashMap<>();
        lengthUnits.put("m", 1.0);
        lengthUnits.put("km", 1000.0);
        lengthUnits.put("cm", 0.01);
        lengthUnits.put("mm", 0.001);
        lengthUnits.put("µm", 1e-6);
        lengthUnits.put("nm", 1e-9);
        lengthUnits.put("mi", 1609.344);
        lengthUnits.put("yd", 0.9144);
        lengthUnits.put("ft", 0.3048);
        lengthUnits.put("in", 0.0254);
        lengthUnits.put("nmi", 1852.0);
        categories.put("length", new Category("m", lengthUnits));

        // Масса
        Map<String, Double> massUnits = new LinkedHashMap<>();
        massUnits.put("kg", 1.0);
        massUnits.put("g", 0.001);
        massUnits.put("mg", 1e-6);
        massUnits.put("µg", 1e-9);
        massUnits.put("t", 1000.0);
        massUnits.put("lb", 0.45359237);
        massUnits.put("oz", 0.028349523125);
        categories.put("mass", new Category("kg", massUnits));

        // Время
        Map<String, Double> timeUnits = new LinkedHashMap<>();
        timeUnits.put("s", 1.0);
        timeUnits.put("ms", 0.001);
        timeUnits.put("µs", 1e-6);
        timeUnits.put("ns", 1e-9);
        timeUnits.put("min", 60.0);
        timeUnits.put("h", 3600.0);
        timeUnits.put("d", 86400.0);
        categories.put("time", new Category("s", timeUnits));

        // Температура (коэффициенты не используются)
        Map<String, Double> tempUnits = new LinkedHashMap<>();
        tempUnits.put("K", 0.0);
        tempUnits.put("°C", 0.0);
        tempUnits.put("°F", 0.0);
        categories.put("temperature", new Category("K", tempUnits));

        // Скорость
        Map<String, Double> speedUnits = new LinkedHashMap<>();
        speedUnits.put("m/s", 1.0);
        speedUnits.put("km/h", 0.2777777777777778);
        speedUnits.put("mph", 0.44704);
        speedUnits.put("kn", 0.5144444444444445);
        categories.put("speed", new Category("m/s", speedUnits));

        // Площадь
        Map<String, Double> areaUnits = new LinkedHashMap<>();
        areaUnits.put("m²", 1.0);
        areaUnits.put("km²", 1e6);
        areaUnits.put("ha", 10000.0);
        areaUnits.put("ac", 4046.8564224);
        areaUnits.put("ft²", 0.09290304);
        areaUnits.put("in²", 0.00064516);
        categories.put("area", new Category("m²", areaUnits));

        // Объём
        Map<String, Double> volumeUnits = new LinkedHashMap<>();
        volumeUnits.put("m³", 1.0);
        volumeUnits.put("L", 0.001);
        volumeUnits.put("gal", 0.003785411784);
        volumeUnits.put("ft³", 0.028316846592);
        volumeUnits.put("in³", 0.000016387064);
        categories.put("volume", new Category("m³", volumeUnits));

        // Давление
        Map<String, Double> pressureUnits = new LinkedHashMap<>();
        pressureUnits.put("Pa", 1.0);
        pressureUnits.put("kPa", 1000.0);
        pressureUnits.put("MPa", 1e6);
        pressureUnits.put("atm", 101325.0);
        pressureUnits.put("bar", 100000.0);
        pressureUnits.put("mmHg", 133.32236842105263);
        categories.put("pressure", new Category("Pa", pressureUnits));

        // Энергия
        Map<String, Double> energyUnits = new LinkedHashMap<>();
        energyUnits.put("J", 1.0);
        energyUnits.put("kJ", 1000.0);
        energyUnits.put("MJ", 1e6);
        energyUnits.put("cal", 4.184);
        energyUnits.put("kcal", 4184.0);
        energyUnits.put("Wh", 3600.0);
        energyUnits.put("kWh", 3600000.0);
        energyUnits.put("eV", 1.602176634e-19);
        categories.put("energy", new Category("J", energyUnits));

        // Мощность
        Map<String, Double> powerUnits = new LinkedHashMap<>();
        powerUnits.put("W", 1.0);
        powerUnits.put("kW", 1000.0);
        powerUnits.put("MW", 1e6);
        powerUnits.put("hp", 745.6998715822702);
        categories.put("power", new Category("W", powerUnits));

        // Сила
        Map<String, Double> forceUnits = new LinkedHashMap<>();
        forceUnits.put("N", 1.0);
        forceUnits.put("kN", 1000.0);
        forceUnits.put("dyn", 1e-5);
        forceUnits.put("lbf", 4.4482216152605);
        categories.put("force", new Category("N", forceUnits));

        // Частота
        Map<String, Double> freqUnits = new LinkedHashMap<>();
        freqUnits.put("Hz", 1.0);
        freqUnits.put("kHz", 1000.0);
        freqUnits.put("MHz", 1e6);
        freqUnits.put("GHz", 1e9);
        categories.put("frequency", new Category("Hz", freqUnits));

        // Угол
        Map<String, Double> angleUnits = new LinkedHashMap<>();
        angleUnits.put("rad", 1.0);
        angleUnits.put("deg", 0.017453292519943295);
        angleUnits.put("grad", 0.015707963267948966);
        categories.put("angle", new Category("rad", angleUnits));
    }

    static class Category {
        String baseUnit;
        Map<String, Double> units;
        Category(String base, Map<String, Double> units) {
            this.baseUnit = base;
            this.units = units;
        }
    }

    // ---------- ОСНОВНОЙ КЛАСС ----------
    private int precision = 6;
    private List<String> history = new ArrayList<>();
    private List<String> favourites = new ArrayList<>();
    private String configFile = "config.json";
    private DecimalFormat df;

    public ConverterJava() {
        setPrecision(precision);
        loadConfig();
    }

    public void setPrecision(int p) {
        precision = Math.max(0, p);
        df = new DecimalFormat("#.");
        df.setMaximumFractionDigits(precision);
        df.setMinimumFractionDigits(0);
        if (precision > 0) {
            df.setMinimumFractionDigits(1);
        }
    }

    public List<String> getCategories() {
        return new ArrayList<>(categories.keySet());
    }

    public List<String> getUnits(String cat) {
        if (categories.containsKey(cat)) {
            return new ArrayList<>(categories.get(cat).units.keySet());
        }
        return new ArrayList<>();
    }

    public String[] convert(double value, String fromUnit, String toUnit) {
        // Найти категории
        String catFrom = null, catTo = null;
        for (Map.Entry<String, Category> e : categories.entrySet()) {
            if (e.getValue().units.containsKey(fromUnit)) catFrom = e.getKey();
            if (e.getValue().units.containsKey(toUnit)) catTo = e.getKey();
        }
        if (catFrom == null || catTo == null) {
            return new String[]{"", "Неизвестная единица"};
        }
        if (!catFrom.equals(catTo)) {
            return new String[]{"", "Нельзя конвертировать между разными категориями (" + catFrom + " -> " + catTo + ")"};
        }

        // Температура
        if (catFrom.equals("temperature")) {
            return convertTemperature(value, fromUnit, toUnit);
        }

        // Обычная конвертация
        double baseVal = value * categories.get(catFrom).units.get(fromUnit);
        double result = baseVal / categories.get(catTo).units.get(toUnit);
        return new String[]{df.format(result), null};
    }

    private String[] convertTemperature(double value, String from, String to) {
        double kelvin;
        if (from.equals("K")) kelvin = value;
        else if (from.equals("°C")) kelvin = value + 273.15;
        else if (from.equals("°F")) kelvin = (value - 32) * 5/9 + 273.15;
        else return new String[]{"", "Неизвестная единица температуры"};

        double result;
        if (to.equals("K")) result = kelvin;
        else if (to.equals("°C")) result = kelvin - 273.15;
        else if (to.equals("°F")) result = (kelvin - 273.15) * 9/5 + 32;
        else return new String[]{"", "Неизвестная единица температуры"};
        return new String[]{df.format(result), null};
    }

    public void addHistory(String from, String to) {
        history.add(from + " -> " + to);
        if (history.size() > 50) history.remove(0);
        saveConfig();
    }

    public void addFavourite(String from, String to) {
        String pair = from + " -> " + to;
        if (!favourites.contains(pair)) {
            favourites.add(pair);
            saveConfig();
        }
    }

    private void loadConfig() {
        Path path = Paths.get(configFile);
        if (!Files.exists(path)) return;
        try {
            String content = new String(Files.readAllBytes(path));
            // Упрощённый парсинг (без внешней библиотеки) — пропускаем для демонстрации
            // В реальном проекте использовать Jackson или Gson
        } catch (IOException e) {}
    }

    private void saveConfig() {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  \"precision\": ").append(precision).append(",\n");
            sb.append("  \"history\": [\n");
            for (int i = 0; i < history.size(); i++) {
                sb.append("    \"").append(history.get(i)).append("\"");
                if (i != history.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("  ],\n");
            sb.append("  \"favourites\": [\n");
            for (int i = 0; i < favourites.size(); i++) {
                sb.append("    \"").append(favourites.get(i)).append("\"");
                if (i != favourites.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("  ]\n");
            sb.append("}\n");
            Files.write(Paths.get(configFile), sb.toString().getBytes());
        } catch (IOException e) {}
    }

    // ---------- ОСНОВНАЯ ПРОГРАММА ----------
    public static void main(String[] args) throws Exception {
        ConverterJava conv = new ConverterJava();
        System.out.println("🔬 UnitMaster Pro — Java Edition");
        System.out.println("Точность: " + conv.precision + " знаков");
        System.out.println("Введите help для справки.");

        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("> ");
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split("\\s+");
            String cmd = parts[0].toLowerCase();

            if (cmd.equals("exit") || cmd.equals("quit")) {
                conv.saveConfig();
                System.out.println("До свидания!");
                break;
            } else if (cmd.equals("help")) {
                System.out.println(
                    "Команды:\n" +
                    "  convert <value> <from> [to]        - конвертация, например: convert 5 km m\n" +
                    "  convert <value> <from> to <to>     - альтернативно: convert 5 km to m\n" +
                    "  list [category]                    - показать единицы категории или все категории\n" +
                    "  categories                         - список категорий\n" +
                    "  history                            - показать историю\n" +
                    "  favourites                         - показать избранное\n" +
                    "  fav add <from> <to>                - добавить в избранное\n" +
                    "  prec <n>                           - установить точность (n знаков)\n" +
                    "  save [filename]                    - сохранить настройки в файл\n" +
                    "  load [filename]                    - загрузить настройки из файла\n" +
                    "  help                               - эта справка\n" +
                    "  exit/quit                          - выход"
                );
            } else if (cmd.equals("categories")) {
                System.out.println("Категории:");
                for (String c : conv.getCategories()) System.out.println("  " + c);
            } else if (cmd.equals("list")) {
                if (parts.length >= 2) {
                    String cat = parts[1];
                    List<String> units = conv.getUnits(cat);
                    if (units.isEmpty()) {
                        System.out.println("Категория '" + cat + "' не найдена");
                    } else {
                        System.out.println("Единицы в категории '" + cat + "':");
                        for (String u : units) System.out.println("  " + u);
                    }
                } else {
                    System.out.println("Доступные категории:");
                    for (String c : conv.getCategories()) System.out.println("  " + c);
                }
            } else if (cmd.equals("convert")) {
                if (parts.length < 3) {
                    System.out.println("Недостаточно аргументов. Пример: convert 5 km m");
                    continue;
                }
                double value;
                try {
                    value = Double.parseDouble(parts[1]);
                } catch (NumberFormatException e) {
                    System.out.println("Некорректное значение");
                    continue;
                }
                String fromUnit = parts[2];
                String toUnit = null;
                int idx = 3;
                if (parts.length >= 4 && parts[3].equalsIgnoreCase("to")) {
                    if (parts.length >= 5) toUnit = parts[4];
                    else { System.out.println("Не указана целевая единица"); continue; }
                } else {
                    if (parts.length >= 4) toUnit = parts[3];
                    else { System.out.println("Не указана целевая единица"); continue; }
                }
                String[] result = conv.convert(value, fromUnit, toUnit);
                if (result[1] != null) {
                    System.out.println("Ошибка: " + result[1]);
                } else {
                    System.out.println(value + " " + fromUnit + " = " + result[0] + " " + toUnit);
                    conv.addHistory(value + " " + fromUnit, result[0] + " " + toUnit);
                }
            } else if (cmd.equals("history")) {
                if (conv.history.isEmpty()) System.out.println("История пуста");
                else {
                    System.out.println("История конвертаций:");
                    for (int i = 0; i < conv.history.size(); i++) {
                        System.out.println("  " + (i+1) + ". " + conv.history.get(i));
                    }
                }
            } else if (cmd.equals("favourites")) {
                if (conv.favourites.isEmpty()) System.out.println("Избранное пусто");
                else {
                    System.out.println("Избранное:");
                    for (String f : conv.favourites) System.out.println("  " + f);
                }
            } else if (cmd.equals("fav")) {
                if (parts.length >= 3 && parts[1].equalsIgnoreCase("add")) {
                    if (parts.length >= 4) {
                        String from = parts[2];
                        String to = parts[3];
                        conv.addFavourite(from, to);
                        System.out.println("Добавлено: " + from + " -> " + to);
                    } else {
                        System.out.println("Использование: fav add <from> <to>");
                    }
                } else {
                    System.out.println("Неизвестная подкоманда. Используйте: fav add <from> <to>");
                }
            } else if (cmd.equals("prec")) {
                if (parts.length >= 2) {
                    try {
                        int p = Integer.parseInt(parts[1]);
                        if (p < 0) System.out.println("Точность должна быть >= 0");
                        else {
                            conv.setPrecision(p);
                            conv.saveConfig();
                            System.out.println("Точность установлена на " + p + " знаков");
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Введите целое число");
                    }
                } else {
                    System.out.println("Текущая точность: " + conv.precision);
                }
            } else if (cmd.equals("save")) {
                String fname = (parts.length >= 2) ? parts[1] : "config.json";
                conv.configFile = fname;
                conv.saveConfig();
                System.out.println("Настройки сохранены в " + fname);
            } else if (cmd.equals("load")) {
                String fname = (parts.length >= 2) ? parts[1] : "config.json";
                conv.configFile = fname;
                conv.loadConfig();
                System.out.println("Настройки загружены из " + fname);
            } else {
                System.out.println("Неизвестная команда: " + cmd + ". Введите help.");
            }
        }
        scanner.close();
    }
}
