// converter_cs.cs — научный конвертер единиц на C# (консоль)

using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Text.Json;
using System.Text.Json.Serialization;

namespace UnitConverter
{
    // ---------- КЛАССЫ ДЛЯ JSON ----------
    public class ConfigData
    {
        public int Precision { get; set; } = 6;
        public List<string> History { get; set; } = new List<string>();
        public List<string> Favourites { get; set; } = new List<string>();
    }

    // ---------- ОСНОВНОЙ КЛАСС ----------
    public class Converter
    {
        private static readonly Dictionary<string, Dictionary<string, double>> _categories = new Dictionary<string, Dictionary<string, double>>();

        static Converter()
        {
            // Длина
            _categories["length"] = new Dictionary<string, double>
            {
                {"m", 1.0}, {"km", 1000.0}, {"cm", 0.01}, {"mm", 0.001},
                {"µm", 1e-6}, {"nm", 1e-9}, {"mi", 1609.344}, {"yd", 0.9144},
                {"ft", 0.3048}, {"in", 0.0254}, {"nmi", 1852.0}
            };
            // Масса
            _categories["mass"] = new Dictionary<string, double>
            {
                {"kg", 1.0}, {"g", 0.001}, {"mg", 1e-6}, {"µg", 1e-9},
                {"t", 1000.0}, {"lb", 0.45359237}, {"oz", 0.028349523125}
            };
            // Время
            _categories["time"] = new Dictionary<string, double>
            {
                {"s", 1.0}, {"ms", 0.001}, {"µs", 1e-6}, {"ns", 1e-9},
                {"min", 60.0}, {"h", 3600.0}, {"d", 86400.0}
            };
            // Температура (коэффициенты не используются)
            _categories["temperature"] = new Dictionary<string, double>
            {
                {"K", 0.0}, {"°C", 0.0}, {"°F", 0.0}
            };
            // Скорость
            _categories["speed"] = new Dictionary<string, double>
            {
                {"m/s", 1.0}, {"km/h", 0.2777777777777778}, {"mph", 0.44704}, {"kn", 0.5144444444444445}
            };
            // Площадь
            _categories["area"] = new Dictionary<string, double>
            {
                {"m²", 1.0}, {"km²", 1e6}, {"ha", 10000.0}, {"ac", 4046.8564224},
                {"ft²", 0.09290304}, {"in²", 0.00064516}
            };
            // Объём
            _categories["volume"] = new Dictionary<string, double>
            {
                {"m³", 1.0}, {"L", 0.001}, {"gal", 0.003785411784}, {"ft³", 0.028316846592}, {"in³", 0.000016387064}
            };
            // Давление
            _categories["pressure"] = new Dictionary<string, double>
            {
                {"Pa", 1.0}, {"kPa", 1000.0}, {"MPa", 1e6}, {"atm", 101325.0}, {"bar", 100000.0}, {"mmHg", 133.32236842105263}
            };
            // Энергия
            _categories["energy"] = new Dictionary<string, double>
            {
                {"J", 1.0}, {"kJ", 1000.0}, {"MJ", 1e6}, {"cal", 4.184}, {"kcal", 4184.0},
                {"Wh", 3600.0}, {"kWh", 3600000.0}, {"eV", 1.602176634e-19}
            };
            // Мощность
            _categories["power"] = new Dictionary<string, double>
            {
                {"W", 1.0}, {"kW", 1000.0}, {"MW", 1e6}, {"hp", 745.6998715822702}
            };
            // Сила
            _categories["force"] = new Dictionary<string, double>
            {
                {"N", 1.0}, {"kN", 1000.0}, {"dyn", 1e-5}, {"lbf", 4.4482216152605}
            };
            // Частота
            _categories["frequency"] = new Dictionary<string, double>
            {
                {"Hz", 1.0}, {"kHz", 1000.0}, {"MHz", 1e6}, {"GHz", 1e9}
            };
            // Угол
            _categories["angle"] = new Dictionary<string, double>
            {
                {"rad", 1.0}, {"deg", 0.017453292519943295}, {"grad", 0.015707963267948966}
            };
        }

        private ConfigData _config = new ConfigData();
        private string _configFile = "config.json";

        public Converter()
        {
            LoadConfig();
        }

        public int Precision
        {
            get => _config.Precision;
            set => _config.Precision = Math.Max(0, value);
        }

        public List<string> Categories => _categories.Keys.ToList();

        public List<string> GetUnits(string category)
        {
            if (_categories.ContainsKey(category))
                return _categories[category].Keys.ToList();
            return new List<string>();
        }

        public (double? result, string error) Convert(double value, string fromUnit, string toUnit)
        {
            // Найти категории
            string catFrom = null, catTo = null;
            foreach (var kv in _categories)
            {
                if (kv.Value.ContainsKey(fromUnit)) catFrom = kv.Key;
                if (kv.Value.ContainsKey(toUnit)) catTo = kv.Key;
            }
            if (catFrom == null || catTo == null)
                return (null, "Неизвестная единица");
            if (catFrom != catTo)
                return (null, $"Нельзя конвертировать между разными категориями ({catFrom} -> {catTo})");

            // Температура
            if (catFrom == "temperature")
                return ConvertTemperature(value, fromUnit, toUnit);

            // Обычная конвертация
            double baseVal = value * _categories[catFrom][fromUnit];
            double result = baseVal / _categories[catTo][toUnit];
            return (result, null);
        }

        private (double? result, string error) ConvertTemperature(double value, string from, string to)
        {
            double kelvin;
            switch (from)
            {
                case "K": kelvin = value; break;
                case "°C": kelvin = value + 273.15; break;
                case "°F": kelvin = (value - 32) * 5 / 9 + 273.15; break;
                default: return (null, "Неизвестная единица температуры");
            }
            double result;
            switch (to)
            {
                case "K": result = kelvin; break;
                case "°C": result = kelvin - 273.15; break;
                case "°F": result = (kelvin - 273.15) * 9 / 5 + 32; break;
                default: return (null, "Неизвестная единица температуры");
            }
            return (result, null);
        }

        public void AddHistory(string from, string to)
        {
            _config.History.Add(from + " -> " + to);
            if (_config.History.Count > 50) _config.History.RemoveAt(0);
            SaveConfig();
        }

        public void AddFavourite(string from, string to)
        {
            string pair = from + " -> " + to;
            if (!_config.Favourites.Contains(pair))
            {
                _config.Favourites.Add(pair);
                SaveConfig();
            }
        }

        public string FormatNumber(double num)
        {
            return num.ToString($"F{Precision}");
        }

        private void LoadConfig()
        {
            if (File.Exists(_configFile))
            {
                try
                {
                    string json = File.ReadAllText(_configFile);
                    _config = JsonSerializer.Deserialize<ConfigData>(json) ?? new ConfigData();
                }
                catch { /* ignore */ }
            }
        }

        private void SaveConfig()
        {
            try
            {
                string json = JsonSerializer.Serialize(_config, new JsonSerializerOptions { WriteIndented = true });
                File.WriteAllText(_configFile, json);
            }
            catch { /* ignore */ }
        }

        // ---------- ОСНОВНАЯ ПРОГРАММА ----------
        public static void Main(string[] args)
        {
            var conv = new Converter();
            Console.WriteLine("🔬 UnitMaster Pro — C# Edition");
            Console.WriteLine($"Точность: {conv.Precision} знаков");
            Console.WriteLine("Введите help для справки.");

            while (true)
            {
                Console.Write("> ");
                string line = Console.ReadLine()?.Trim() ?? "";
                if (string.IsNullOrEmpty(line)) continue;
                var parts = line.Split(' ', StringSplitOptions.RemoveEmptyEntries);
                string cmd = parts[0].ToLower();

                switch (cmd)
                {
                    case "exit":
                    case "quit":
                        conv.SaveConfig();
                        Console.WriteLine("До свидания!");
                        return;

                    case "help":
                        Console.WriteLine(@"
Команды:
  convert <value> <from> [to]        - конвертация, например: convert 5 km m
  convert <value> <from> to <to>     - альтернативно: convert 5 km to m
  list [category]                    - показать единицы категории или все категории
  categories                         - список категорий
  history                            - показать историю
  favourites                         - показать избранное
  fav add <from> <to>                - добавить в избранное
  prec <n>                           - установить точность (n знаков)
  save [filename]                    - сохранить настройки в файл
  load [filename]                    - загрузить настройки из файла
  help                               - эта справка
  exit/quit                          - выход
");
                        break;

                    case "categories":
                        Console.WriteLine("Категории:");
                        foreach (var c in conv.Categories) Console.WriteLine($"  {c}");
                        break;

                    case "list":
                        if (parts.Length >= 2)
                        {
                            string cat = parts[1];
                            var units = conv.GetUnits(cat);
                            if (units.Count == 0)
                                Console.WriteLine($"Категория '{cat}' не найдена");
                            else
                            {
                                Console.WriteLine($"Единицы в категории '{cat}':");
                                foreach (var u in units) Console.WriteLine($"  {u}");
                            }
                        }
                        else
                        {
                            Console.WriteLine("Доступные категории:");
                            foreach (var c in conv.Categories) Console.WriteLine($"  {c}");
                        }
                        break;

                    case "convert":
                        if (parts.Length < 3)
                        {
                            Console.WriteLine("Недостаточно аргументов. Пример: convert 5 km m");
                            break;
                        }
                        if (!double.TryParse(parts[1], out double value))
                        {
                            Console.WriteLine("Некорректное значение");
                            break;
                        }
                        string fromUnit = parts[2];
                        string toUnit = null;
                        int idx = 3;
                        if (parts.Length >= 4 && parts[3].ToLower() == "to")
                        {
                            if (parts.Length >= 5) toUnit = parts[4];
                            else { Console.WriteLine("Не указана целевая единица"); break; }
                        }
                        else
                        {
                            if (parts.Length >= 4) toUnit = parts[3];
                            else { Console.WriteLine("Не указана целевая единица"); break; }
                        }
                        var (result, error) = conv.Convert(value, fromUnit, toUnit);
                        if (error != null)
                            Console.WriteLine("Ошибка: " + error);
                        else
                        {
                            string formatted = conv.FormatNumber(result.Value);
                            Console.WriteLine($"{value} {fromUnit} = {formatted} {toUnit}");
                            conv.AddHistory($"{value} {fromUnit}", $"{formatted} {toUnit}");
                        }
                        break;

                    case "history":
                        if (conv._config.History.Count == 0)
                            Console.WriteLine("История пуста");
                        else
                        {
                            Console.WriteLine("История конвертаций:");
                            for (int i = 0; i < conv._config.History.Count; i++)
                                Console.WriteLine($"  {i+1}. {conv._config.History[i]}");
                        }
                        break;

                    case "favourites":
                        if (conv._config.Favourites.Count == 0)
                            Console.WriteLine("Избранное пусто");
                        else
                        {
                            Console.WriteLine("Избранное:");
                            foreach (var f in conv._config.Favourites)
                                Console.WriteLine($"  {f}");
                        }
                        break;

                    case "fav":
                        if (parts.Length >= 3 && parts[1].ToLower() == "add")
                        {
                            if (parts.Length >= 4)
                            {
                                string from = parts[2];
                                string to = parts[3];
                                conv.AddFavourite(from, to);
                                Console.WriteLine($"Добавлено: {from} -> {to}");
                            }
                            else Console.WriteLine("Использование: fav add <from> <to>");
                        }
                        else Console.WriteLine("Неизвестная подкоманда. Используйте: fav add <from> <to>");
                        break;

                    case "prec":
                        if (parts.Length >= 2)
                        {
                            if (int.TryParse(parts[1], out int p))
                            {
                                if (p < 0) Console.WriteLine("Точность должна быть >= 0");
                                else
                                {
                                    conv.Precision = p;
                                    conv.SaveConfig();
                                    Console.WriteLine($"Точность установлена на {p} знаков");
                                }
                            }
                            else Console.WriteLine("Введите целое число");
                        }
                        else Console.WriteLine($"Текущая точность: {conv.Precision}");
                        break;

                    case "save":
                        string saveFile = parts.Length >= 2 ? parts[1] : "config.json";
                        conv._configFile = saveFile;
                        conv.SaveConfig();
                        Console.WriteLine($"Настройки сохранены в {saveFile}");
                        break;

                    case "load":
                        string loadFile = parts.Length >= 2 ? parts[1] : "config.json";
                        conv._configFile = loadFile;
                        conv.LoadConfig();
                        Console.WriteLine($"Настройки загружены из {loadFile}");
                        break;

                    default:
                        Console.WriteLine($"Неизвестная команда: {cmd}. Введите help.");
                        break;
                }
            }
        }
    }
}
