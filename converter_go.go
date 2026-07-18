// converter_go.go — научный конвертер единиц на Go (консоль с цветами)

package main

import (
	"bufio"
	"encoding/json"
	"fmt"
	"math"
	"os"
	"strconv"
	"strings"
)

// ---------- СТРУКТУРЫ ДАННЫХ ----------
type Category struct {
	Base  string             `json:"base"`
	Units map[string]float64 `json:"units"`
}

var categories = map[string]Category{
	"length": {
		Base: "m",
		Units: map[string]float64{
			"m": 1.0, "km": 1000.0, "cm": 0.01, "mm": 0.001,
			"µm": 1e-6, "nm": 1e-9, "mi": 1609.344, "yd": 0.9144,
			"ft": 0.3048, "in": 0.0254, "nmi": 1852.0,
		},
	},
	"mass": {
		Base: "kg",
		Units: map[string]float64{
			"kg": 1.0, "g": 0.001, "mg": 1e-6, "µg": 1e-9,
			"t": 1000.0, "lb": 0.45359237, "oz": 0.028349523125,
		},
	},
	"time": {
		Base: "s",
		Units: map[string]float64{
			"s": 1.0, "ms": 0.001, "µs": 1e-6, "ns": 1e-9,
			"min": 60.0, "h": 3600.0, "d": 86400.0,
		},
	},
	"temperature": {
		Base: "K",
		Units: map[string]float64{
			"K": 0, "°C": 0, "°F": 0,
		},
	},
	"speed": {
		Base: "m/s",
		Units: map[string]float64{
			"m/s": 1.0, "km/h": 0.2777777777777778, "mph": 0.44704, "kn": 0.5144444444444445,
		},
	},
	"area": {
		Base: "m²",
		Units: map[string]float64{
			"m²": 1.0, "km²": 1e6, "ha": 10000.0, "ac": 4046.8564224,
			"ft²": 0.09290304, "in²": 0.00064516,
		},
	},
	"volume": {
		Base: "m³",
		Units: map[string]float64{
			"m³": 1.0, "L": 0.001, "gal": 0.003785411784, "ft³": 0.028316846592, "in³": 0.000016387064,
		},
	},
	"pressure": {
		Base: "Pa",
		Units: map[string]float64{
			"Pa": 1.0, "kPa": 1000.0, "MPa": 1e6, "atm": 101325.0, "bar": 100000.0, "mmHg": 133.32236842105263,
		},
	},
	"energy": {
		Base: "J",
		Units: map[string]float64{
			"J": 1.0, "kJ": 1000.0, "MJ": 1e6, "cal": 4.184, "kcal": 4184.0,
			"Wh": 3600.0, "kWh": 3600000.0, "eV": 1.602176634e-19,
		},
	},
	"power": {
		Base: "W",
		Units: map[string]float64{
			"W": 1.0, "kW": 1000.0, "MW": 1e6, "hp": 745.6998715822702,
		},
	},
	"force": {
		Base: "N",
		Units: map[string]float64{
			"N": 1.0, "kN": 1000.0, "dyn": 1e-5, "lbf": 4.4482216152605,
		},
	},
	"frequency": {
		Base: "Hz",
		Units: map[string]float64{
			"Hz": 1.0, "kHz": 1000.0, "MHz": 1e6, "GHz": 1e9,
		},
	},
	"angle": {
		Base: "rad",
		Units: map[string]float64{
			"rad": 1.0, "deg": 0.017453292519943295, "grad": 0.015707963267948966,
		},
	},
}

type Config struct {
	Precision  int      `json:"precision"`
	History    []string `json:"history"`
	Favourites []string `json:"favourites"`
}

type Converter struct {
	config     *Config
	configFile string
}

func NewConverter() *Converter {
	c := &Converter{
		config: &Config{
			Precision:  6,
			History:    []string{},
			Favourites: []string{},
		},
		configFile: "config.json",
	}
	c.loadConfig()
	return c
}

func (c *Converter) loadConfig() {
	file, err := os.ReadFile(c.configFile)
	if err != nil {
		return
	}
	var cfg Config
	if err := json.Unmarshal(file, &cfg); err == nil {
		c.config = &cfg
	}
}

func (c *Converter) saveConfig() {
	data, err := json.MarshalIndent(c.config, "", "  ")
	if err == nil {
		os.WriteFile(c.configFile, data, 0644)
	}
}

func (c *Converter) getCategories() []string {
	keys := make([]string, 0, len(categories))
	for k := range categories {
		keys = append(keys, k)
	}
	return keys
}

func (c *Converter) getUnits(cat string) []string {
	if val, ok := categories[cat]; ok {
		units := make([]string, 0, len(val.Units))
		for u := range val.Units {
			units = append(units, u)
		}
		return units
	}
	return []string{}
}

func (c *Converter) convert(value float64, from, to string) (float64, string) {
	var catFrom, catTo string
	for cat, data := range categories {
		if _, ok := data.Units[from]; ok {
			catFrom = cat
		}
		if _, ok := data.Units[to]; ok {
			catTo = cat
		}
	}
	if catFrom == "" || catTo == "" {
		return 0, "Неизвестная единица"
	}
	if catFrom != catTo {
		return 0, fmt.Sprintf("Нельзя конвертировать между разными категориями (%s -> %s)", catFrom, catTo)
	}

	// Температура
	if catFrom == "temperature" {
		return convertTemperature(value, from, to)
	}

	// Обычная
	baseVal := value * categories[catFrom].Units[from]
	result := baseVal / categories[catTo].Units[to]
	return result, ""
}

func convertTemperature(value float64, from, to string) (float64, string) {
	var kelvin float64
	switch from {
	case "K":
		kelvin = value
	case "°C":
		kelvin = value + 273.15
	case "°F":
		kelvin = (value-32)*5/9 + 273.15
	default:
		return 0, "Неизвестная единица температуры"
	}
	var result float64
	switch to {
	case "K":
		result = kelvin
	case "°C":
		result = kelvin - 273.15
	case "°F":
		result = (kelvin-273.15)*9/5 + 32
	default:
		return 0, "Неизвестная единица температуры"
	}
	return result, ""
}

func (c *Converter) addHistory(from, to string) {
	c.config.History = append(c.config.History, from+" -> "+to)
	if len(c.config.History) > 50 {
		c.config.History = c.config.History[1:]
	}
	c.saveConfig()
}

func (c *Converter) addFavourite(from, to string) {
	pair := from + " -> " + to
	for _, f := range c.config.Favourites {
		if f == pair {
			return
		}
	}
	c.config.Favourites = append(c.config.Favourites, pair)
	c.saveConfig()
}

func (c *Converter) formatNumber(num float64) string {
	if math.IsNaN(num) || math.IsInf(num, 0) {
		return "NaN"
	}
	return strconv.FormatFloat(num, 'f', c.config.Precision, 64)
}

// ---------- ОСНОВНАЯ ФУНКЦИЯ ----------
func main() {
	conv := NewConverter()
	fmt.Println("🔬 UnitMaster Pro — Go Edition")
	fmt.Printf("Точность: %d знаков\n", conv.config.Precision)
	fmt.Println("Введите help для справки.")

	scanner := bufio.NewScanner(os.Stdin)
	for {
		fmt.Print("> ")
		if !scanner.Scan() {
			break
		}
		line := strings.TrimSpace(scanner.Text())
		if line == "" {
			continue
		}
		parts := strings.Fields(line)
		if len(parts) == 0 {
			continue
		}
		cmd := strings.ToLower(parts[0])

		switch cmd {
		case "exit", "quit":
			conv.saveConfig()
			fmt.Println("До свидания!")
			return

		case "help":
			fmt.Println(`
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
`)

		case "categories":
			fmt.Println("Категории:")
			for _, c := range conv.getCategories() {
				fmt.Printf("  %s\n", c)
			}

		case "list":
			if len(parts) >= 2 {
				cat := parts[1]
				units := conv.getUnits(cat)
				if len(units) == 0 {
					fmt.Printf("Категория '%s' не найдена\n", cat)
				} else {
					fmt.Printf("Единицы в категории '%s':\n", cat)
					for _, u := range units {
						fmt.Printf("  %s\n", u)
					}
				}
			} else {
				fmt.Println("Доступные категории:")
				for _, c := range conv.getCategories() {
					fmt.Printf("  %s\n", c)
				}
			}

		case "convert":
			if len(parts) < 3 {
				fmt.Println("Недостаточно аргументов. Пример: convert 5 km m")
				continue
			}
			val, err := strconv.ParseFloat(parts[1], 64)
			if err != nil {
				fmt.Println("Некорректное значение")
				continue
			}
			fromUnit := parts[2]
			toUnit := ""
			if len(parts) >= 4 && strings.ToLower(parts[3]) == "to" {
				if len(parts) >= 5 {
					toUnit = parts[4]
				} else {
					fmt.Println("Не указана целевая единица")
					continue
				}
			} else {
				if len(parts) >= 4 {
					toUnit = parts[3]
				} else {
					fmt.Println("Не указана целевая единица")
					continue
				}
			}
			result, errMsg := conv.convert(val, fromUnit, toUnit)
			if errMsg != "" {
				fmt.Println("Ошибка:", errMsg)
			} else {
				formatted := conv.formatNumber(result)
				fmt.Printf("%v %s = %s %s\n", val, fromUnit, formatted, toUnit)
				conv.addHistory(fmt.Sprintf("%v %s", val, fromUnit), fmt.Sprintf("%s %s", formatted, toUnit))
			}

		case "history":
			if len(conv.config.History) == 0 {
				fmt.Println("История пуста")
			} else {
				fmt.Println("История конвертаций:")
				for i, h := range conv.config.History {
					fmt.Printf("  %d. %s\n", i+1, h)
				}
			}

		case "favourites":
			if len(conv.config.Favourites) == 0 {
				fmt.Println("Избранное пусто")
			} else {
				fmt.Println("Избранное:")
				for _, f := range conv.config.Favourites {
					fmt.Printf("  %s\n", f)
				}
			}

		case "fav":
			if len(parts) >= 3 && strings.ToLower(parts[1]) == "add" {
				if len(parts) >= 4 {
					from := parts[2]
					to := parts[3]
					conv.addFavourite(from, to)
					fmt.Printf("Добавлено: %s -> %s\n", from, to)
				} else {
					fmt.Println("Использование: fav add <from> <to>")
				}
			} else {
				fmt.Println("Неизвестная подкоманда. Используйте: fav add <from> <to>")
			}

		case "prec":
			if len(parts) >= 2 {
				p, err := strconv.Atoi(parts[1])
				if err != nil || p < 0 {
					fmt.Println("Введите целое неотрицательное число")
				} else {
					conv.config.Precision = p
					conv.saveConfig()
					fmt.Printf("Точность установлена на %d знаков\n", p)
				}
			} else {
				fmt.Printf("Текущая точность: %d\n", conv.config.Precision)
			}

		case "save":
			fname := "config.json"
			if len(parts) >= 2 {
				fname = parts[1]
			}
			conv.configFile = fname
			conv.saveConfig()
			fmt.Printf("Настройки сохранены в %s\n", fname)

		case "load":
			fname := "config.json"
			if len(parts) >= 2 {
				fname = parts[1]
			}
			conv.configFile = fname
			conv.loadConfig()
			fmt.Printf("Настройки загружены из %s\n", fname)

		default:
			fmt.Printf("Неизвестная команда: %s. Введите help.\n", cmd)
		}
	}
}
