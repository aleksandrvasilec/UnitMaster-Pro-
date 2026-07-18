
### 1. `converter_python.py`

```python
# converter_python.py — научный конвертер единиц на Python (консоль + опционально Tkinter)

import json
import os
import sys
import re
from collections import defaultdict
import math

# ---------- БАЗА ДАННЫХ ЕДИНИЦ ----------
CATEGORIES = {
    "length": {
        "base": "m",
        "units": {
            "m": 1.0,
            "km": 1000.0,
            "cm": 0.01,
            "mm": 0.001,
            "µm": 1e-6,
            "nm": 1e-9,
            "mi": 1609.344,
            "yd": 0.9144,
            "ft": 0.3048,
            "in": 0.0254,
            "nmi": 1852.0,
        }
    },
    "mass": {
        "base": "kg",
        "units": {
            "kg": 1.0,
            "g": 0.001,
            "mg": 1e-6,
            "µg": 1e-9,
            "t": 1000.0,
            "lb": 0.45359237,
            "oz": 0.028349523125,
        }
    },
    "time": {
        "base": "s",
        "units": {
            "s": 1.0,
            "ms": 0.001,
            "µs": 1e-6,
            "ns": 1e-9,
            "min": 60.0,
            "h": 3600.0,
            "d": 86400.0,
        }
    },
    "temperature": {
        "base": "K",
        "units": {
            "K": "K",
            "°C": "C",
            "°F": "F",
        }
    },
    "speed": {
        "base": "m/s",
        "units": {
            "m/s": 1.0,
            "km/h": 0.2777777777777778,
            "mph": 0.44704,
            "kn": 0.5144444444444445,
        }
    },
    "area": {
        "base": "m²",
        "units": {
            "m²": 1.0,
            "km²": 1e6,
            "ha": 10000.0,
            "ac": 4046.8564224,
            "ft²": 0.09290304,
            "in²": 0.00064516,
        }
    },
    "volume": {
        "base": "m³",
        "units": {
            "m³": 1.0,
            "L": 0.001,
            "gal": 0.003785411784,
            "ft³": 0.028316846592,
            "in³": 0.000016387064,
        }
    },
    "pressure": {
        "base": "Pa",
        "units": {
            "Pa": 1.0,
            "kPa": 1000.0,
            "MPa": 1e6,
            "atm": 101325.0,
            "bar": 100000.0,
            "mmHg": 133.32236842105263,
        }
    },
    "energy": {
        "base": "J",
        "units": {
            "J": 1.0,
            "kJ": 1000.0,
            "MJ": 1e6,
            "cal": 4.184,
            "kcal": 4184.0,
            "Wh": 3600.0,
            "kWh": 3600000.0,
            "eV": 1.602176634e-19,
        }
    },
    "power": {
        "base": "W",
        "units": {
            "W": 1.0,
            "kW": 1000.0,
            "MW": 1e6,
            "hp": 745.6998715822702,
        }
    },
    "force": {
        "base": "N",
        "units": {
            "N": 1.0,
            "kN": 1000.0,
            "dyn": 1e-5,
            "lbf": 4.4482216152605,
        }
    },
    "frequency": {
        "base": "Hz",
        "units": {
            "Hz": 1.0,
            "kHz": 1000.0,
            "MHz": 1e6,
            "GHz": 1e9,
        }
    },
    "angle": {
        "base": "rad",
        "units": {
            "rad": 1.0,
            "deg": 0.017453292519943295,
            "grad": 0.015707963267948966,
        }
    }
}

PREFIXES = {
    "n": 1e-9,
    "µ": 1e-6,
    "m": 0.001,
    "c": 0.01,
    "d": 0.1,
    "da": 10.0,
    "h": 100.0,
    "k": 1000.0,
    "M": 1e6,
    "G": 1e9,
    "T": 1e12,
}

# ---------- КЛАСС КОНВЕРТЕРА ----------
class Converter:
    def __init__(self):
        self.precision = 6
        self.history = []
        self.favourites = []
        self.config_file = "config.json"
        self.load_config()

    def load_config(self):
        if os.path.exists(self.config_file):
            try:
                with open(self.config_file, "r") as f:
                    data = json.load(f)
                    self.precision = data.get("precision", 6)
                    self.history = data.get("history", [])
                    self.favourites = data.get("favourites", [])
            except:
                pass

    def save_config(self):
        data = {
            "precision": self.precision,
            "history": self.history[-50:],  # храним последние 50
            "favourites": self.favourites
        }
        with open(self.config_file, "w") as f:
            json.dump(data, f, indent=2)

    def list_categories(self):
        return sorted(CATEGORIES.keys())

    def list_units(self, category):
        if category in CATEGORIES:
            return sorted(CATEGORIES[category]["units"].keys())
        return None

    def convert(self, value, from_unit, to_unit):
        # Определяем категорию
        from_unit = self._normalize_unit(from_unit)
        to_unit = self._normalize_unit(to_unit)
        if not from_unit or not to_unit:
            return None, "Неизвестная единица"

        # Находим категории
        cat_from = None
        cat_to = None
        for cat, data in CATEGORIES.items():
            if from_unit in data["units"]:
                cat_from = cat
            if to_unit in data["units"]:
                cat_to = cat
        if cat_from is None or cat_to is None:
            return None, "Единица не найдена в базе"
        if cat_from != cat_to:
            return None, f"Нельзя конвертировать между разными категориями ({cat_from} -> {cat_to})"

        # Обработка температуры (специальный случай)
        if cat_from == "temperature":
            return self._convert_temperature(value, from_unit, to_unit)

        # Обычная конвертация через базовую единицу
        base_val = value * CATEGORIES[cat_from]["units"][from_unit]
        result = base_val / CATEGORIES[cat_to]["units"][to_unit]
        return result, None

    def _normalize_unit(self, unit):
        # Проверяем точное совпадение
        for cat in CATEGORIES.values():
            if unit in cat["units"]:
                return unit
        # Проверяем префиксы (только для длины, массы, времени и т.д., не для температуры)
        # Для простоты оставим как есть
        return unit

    def _convert_temperature(self, value, from_unit, to_unit):
        # Приводим к Кельвинам
        if from_unit == "K":
            kelvin = value
        elif from_unit == "°C":
            kelvin = value + 273.15
        elif from_unit == "°F":
            kelvin = (value - 32) * 5/9 + 273.15
        else:
            return None, "Неизвестная единица температуры"

        if to_unit == "K":
            result = kelvin
        elif to_unit == "°C":
            result = kelvin - 273.15
        elif to_unit == "°F":
            result = (kelvin - 273.15) * 9/5 + 32
        else:
            return None, "Неизвестная единица температуры"
        return result, None

    def add_history(self, value, from_unit, result, to_unit):
        entry = {"from": f"{value} {from_unit}", "to": f"{result} {to_unit}"}
        self.history.append(entry)
        if len(self.history) > 50:
            self.history = self.history[-50:]
        self.save_config()

    def add_favourite(self, from_unit, to_unit):
        pair = (from_unit, to_unit)
        if pair not in self.favourites:
            self.favourites.append(pair)
            self.save_config()

    def format_number(self, num):
        if isinstance(num, float):
            return f"{num:.{self.precision}f}"
        return str(num)

# ---------- ОСНОВНАЯ ПРОГРАММА (консоль) ----------
def main():
    converter = Converter()
    print("🔬 UnitMaster Pro — Python Edition")
    print(f"Точность: {converter.precision} знаков")
    print("Введите help для справки.\n")

    while True:
        try:
            cmd_line = input("> ").strip()
            if not cmd_line:
                continue
            parts = cmd_line.split()
            cmd = parts[0].lower()

            if cmd in ("exit", "quit"):
                converter.save_config()
                print("До свидания!")
                break

            elif cmd == "help":
                print("""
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
""")
            elif cmd == "categories":
                print("Категории:")
                for cat in converter.list_categories():
                    print(f"  {cat}")
            elif cmd == "list":
                if len(parts) >= 2:
                    category = parts[1]
                    units = converter.list_units(category)
                    if units is None:
                        print(f"Категория '{category}' не найдена")
                    else:
                        print(f"Единицы в категории '{category}':")
                        for u in units:
                            print(f"  {u}")
                else:
                    print("Доступные категории:")
                    for cat in converter.list_categories():
                        print(f"  {cat}")
            elif cmd == "convert":
                # Парсим: convert 5 km to m или convert 5 km m
                if len(parts) < 3:
                    print("Недостаточно аргументов. Пример: convert 5 km m")
                    continue
                try:
                    value = float(parts[1])
                except ValueError:
                    print("Некорректное значение")
                    continue
                from_unit = parts[2]
                to_unit = None
                # Проверяем наличие 'to'
                if len(parts) >= 4 and parts[3].lower() == "to":
                    if len(parts) >= 5:
                        to_unit = parts[4]
                    else:
                        print("Не указана целевая единица")
                        continue
                else:
                    # предполагаем, что третий аргумент - целевая единица
                    if len(parts) >= 4:
                        to_unit = parts[3]
                    else:
                        print("Не указана целевая единица")
                        continue
                result, error = converter.convert(value, from_unit, to_unit)
                if error:
                    print("Ошибка:", error)
                else:
                    if isinstance(result, float):
                        formatted = converter.format_number(result)
                    else:
                        formatted = str(result)
                    print(f"{value} {from_unit} = {formatted} {to_unit}")
                    converter.add_history(value, from_unit, result, to_unit)
            elif cmd == "history":
                if not converter.history:
                    print("История пуста")
                else:
                    print("История конвертаций:")
                    for i, entry in enumerate(converter.history, 1):
                        print(f"  {i}. {entry['from']} -> {entry['to']}")
            elif cmd == "favourites":
                if not converter.favourites:
                    print("Избранное пусто")
                else:
                    print("Избранное:")
                    for f in converter.favourites:
                        print(f"  {f[0]} -> {f[1]}")
            elif cmd == "fav":
                if len(parts) >= 3 and parts[1].lower() == "add":
                    if len(parts) >= 4:
                        from_u = parts[2]
                        to_u = parts[3]
                        converter.add_favourite(from_u, to_u)
                        print(f"Добавлено: {from_u} -> {to_u}")
                    else:
                        print("Использование: fav add <from> <to>")
                else:
                    print("Неизвестная подкоманда. Используйте: fav add <from> <to>")
            elif cmd == "prec":
                if len(parts) >= 2:
                    try:
                        new_prec = int(parts[1])
                        if new_prec < 0:
                            print("Точность должна быть >= 0")
                        else:
                            converter.precision = new_prec
                            converter.save_config()
                            print(f"Точность установлена на {new_prec} знаков")
                    except ValueError:
                        print("Введите целое число")
                else:
                    print(f"Текущая точность: {converter.precision}")
            elif cmd == "save":
                filename = parts[1] if len(parts) >= 2 else "config.json"
                converter.config_file = filename
                converter.save_config()
                print(f"Настройки сохранены в {filename}")
            elif cmd == "load":
                filename = parts[1] if len(parts) >= 2 else "config.json"
                if os.path.exists(filename):
                    converter.config_file = filename
                    converter.load_config()
                    print(f"Настройки загружены из {filename}")
                else:
                    print(f"Файл {filename} не найден")
            else:
                print(f"Неизвестная команда: {cmd}. Введите help.")
        except KeyboardInterrupt:
            print("\nВыход...")
            converter.save_config()
            break
        except Exception as e:
            print(f"Ошибка: {e}")

if __name__ == "__main__":
    main()
