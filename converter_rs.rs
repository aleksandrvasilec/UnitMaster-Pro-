// converter_rs.rs — научный конвертер единиц на Rust (консоль с termion)

use std::collections::HashMap;
use std::fs;
use std::io::{self, Write, BufRead};
use std::str::FromStr;
use std::fmt;
use serde::{Deserialize, Serialize};
use termion::{color, style};

// ---------- СТРУКТУРЫ ДАННЫХ ----------
#[derive(Serialize, Deserialize, Clone)]
struct Category {
    base: String,
    units: HashMap<String, f64>,
}

lazy_static! {
    static ref CATEGORIES: HashMap<String, Category> = {
        let mut map = HashMap::new();
        // длина
        let mut length_units = HashMap::new();
        length_units.insert("m".to_string(), 1.0);
        length_units.insert("km".to_string(), 1000.0);
        length_units.insert("cm".to_string(), 0.01);
        length_units.insert("mm".to_string(), 0.001);
        length_units.insert("µm".to_string(), 1e-6);
        length_units.insert("nm".to_string(), 1e-9);
        length_units.insert("mi".to_string(), 1609.344);
        length_units.insert("yd".to_string(), 0.9144);
        length_units.insert("ft".to_string(), 0.3048);
        length_units.insert("in".to_string(), 0.0254);
        length_units.insert("nmi".to_string(), 1852.0);
        map.insert("length".to_string(), Category { base: "m".to_string(), units: length_units });

        // масса
        let mut mass_units = HashMap::new();
        mass_units.insert("kg".to_string(), 1.0);
        mass_units.insert("g".to_string(), 0.001);
        mass_units.insert("mg".to_string(), 1e-6);
        mass_units.insert("µg".to_string(), 1e-9);
        mass_units.insert("t".to_string(), 1000.0);
        mass_units.insert("lb".to_string(), 0.45359237);
        mass_units.insert("oz".to_string(), 0.028349523125);
        map.insert("mass".to_string(), Category { base: "kg".to_string(), units: mass_units });

        // время
        let mut time_units = HashMap::new();
        time_units.insert("s".to_string(), 1.0);
        time_units.insert("ms".to_string(), 0.001);
        time_units.insert("µs".to_string(), 1e-6);
        time_units.insert("ns".to_string(), 1e-9);
        time_units.insert("min".to_string(), 60.0);
        time_units.insert("h".to_string(), 3600.0);
        time_units.insert("d".to_string(), 86400.0);
        map.insert("time".to_string(), Category { base: "s".to_string(), units: time_units });

        // температура
        let mut temp_units = HashMap::new();
        temp_units.insert("K".to_string(), 0.0);
        temp_units.insert("°C".to_string(), 0.0);
        temp_units.insert("°F".to_string(), 0.0);
        map.insert("temperature".to_string(), Category { base: "K".to_string(), units: temp_units });

        // скорость
        let mut speed_units = HashMap::new();
        speed_units.insert("m/s".to_string(), 1.0);
        speed_units.insert("km/h".to_string(), 0.2777777777777778);
        speed_units.insert("mph".to_string(), 0.44704);
        speed_units.insert("kn".to_string(), 0.5144444444444445);
        map.insert("speed".to_string(), Category { base: "m/s".to_string(), units: speed_units });

        // площадь
        let mut area_units = HashMap::new();
        area_units.insert("m²".to_string(), 1.0);
        area_units.insert("km²".to_string(), 1e6);
        area_units.insert("ha".to_string(), 10000.0);
        area_units.insert("ac".to_string(), 4046.8564224);
        area_units.insert("ft²".to_string(), 0.09290304);
        area_units.insert("in²".to_string(), 0.00064516);
        map.insert("area".to_string(), Category { base: "m²".to_string(), units: area_units });

        // объём
        let mut volume_units = HashMap::new();
        volume_units.insert("m³".to_string(), 1.0);
        volume_units.insert("L".to_string(), 0.001);
        volume_units.insert("gal".to_string(), 0.003785411784);
        volume_units.insert("ft³".to_string(), 0.028316846592);
        volume_units.insert("in³".to_string(), 0.000016387064);
        map.insert("volume".to_string(), Category { base: "m³".to_string(), units: volume_units });

        // давление
        let mut pressure_units = HashMap::new();
        pressure_units.insert("Pa".to_string(), 1.0);
        pressure_units.insert("kPa".to_string(), 1000.0);
        pressure_units.insert("MPa".to_string(), 1e6);
        pressure_units.insert("atm".to_string(), 101325.0);
        pressure_units.insert("bar".to_string(), 100000.0);
        pressure_units.insert("mmHg".to_string(), 133.32236842105263);
        map.insert("pressure".to_string(), Category { base: "Pa".to_string(), units: pressure_units });

        // энергия
        let mut energy_units = HashMap::new();
        energy_units.insert("J".to_string(), 1.0);
        energy_units.insert("kJ".to_string(), 1000.0);
        energy_units.insert("MJ".to_string(), 1e6);
        energy_units.insert("cal".to_string(), 4.184);
        energy_units.insert("kcal".to_string(), 4184.0);
        energy_units.insert("Wh".to_string(), 3600.0);
        energy_units.insert("kWh".to_string(), 3600000.0);
        energy_units.insert("eV".to_string(), 1.602176634e-19);
        map.insert("energy".to_string(), Category { base: "J".to_string(), units: energy_units });

        // мощность
        let mut power_units = HashMap::new();
        power_units.insert("W".to_string(), 1.0);
        power_units.insert("kW".to_string(), 1000.0);
        power_units.insert("MW".to_string(), 1e6);
        power_units.insert("hp".to_string(), 745.6998715822702);
        map.insert("power".to_string(), Category { base: "W".to_string(), units: power_units });

        // сила
        let mut force_units = HashMap::new();
        force_units.insert("N".to_string(), 1.0);
        force_units.insert("kN".to_string(), 1000.0);
        force_units.insert("dyn".to_string(), 1e-5);
        force_units.insert("lbf".to_string(), 4.4482216152605);
        map.insert("force".to_string(), Category { base: "N".to_string(), units: force_units });

        // частота
        let mut freq_units = HashMap::new();
        freq_units.insert("Hz".to_string(), 1.0);
        freq_units.insert("kHz".to_string(), 1000.0);
        freq_units.insert("MHz".to_string(), 1e6);
        freq_units.insert("GHz".to_string(), 1e9);
        map.insert("frequency".to_string(), Category { base: "Hz".to_string(), units: freq_units });

        // угол
        let mut angle_units = HashMap::new();
        angle_units.insert("rad".to_string(), 1.0);
        angle_units.insert("deg".to_string(), 0.017453292519943295);
        angle_units.insert("grad".to_string(), 0.015707963267948966);
        map.insert("angle".to_string(), Category { base: "rad".to_string(), units: angle_units });

        map
    };
}

#[derive(Serialize, Deserialize)]
struct Config {
    precision: usize,
    history: Vec<String>,
    favourites: Vec<String>,
}

impl Default for Config {
    fn default() -> Self {
        Config {
            precision: 6,
            history: Vec::new(),
            favourites: Vec::new(),
        }
    }
}

struct Converter {
    config: Config,
    config_file: String,
}

impl Converter {
    fn new() -> Self {
        let mut c = Converter {
            config: Config::default(),
            config_file: "config.json".to_string(),
        };
        c.load_config();
        c
    }

    fn load_config(&mut self) {
        if let Ok(data) = fs::read_to_string(&self.config_file) {
            if let Ok(cfg) = serde_json::from_str(&data) {
                self.config = cfg;
            }
        }
    }

    fn save_config(&self) {
        if let Ok(data) = serde_json::to_string_pretty(&self.config) {
            let _ = fs::write(&self.config_file, data);
        }
    }

    fn categories(&self) -> Vec<String> {
        let mut keys: Vec<String> = CATEGORIES.keys().cloned().collect();
        keys.sort();
        keys
    }

    fn units(&self, cat: &str) -> Vec<String> {
        if let Some(c) = CATEGORIES.get(cat) {
            let mut units: Vec<String> = c.units.keys().cloned().collect();
            units.sort();
            units
        } else {
            Vec::new()
        }
    }

    fn convert(&self, value: f64, from: &str, to: &str) -> Result<f64, String> {
        // найти категории
        let mut cat_from = None;
        let mut cat_to = None;
        for (cat, data) in CATEGORIES.iter() {
            if data.units.contains_key(from) { cat_from = Some(cat); }
            if data.units.contains_key(to) { cat_to = Some(cat); }
        }
        let cat_from = cat_from.ok_or("Неизвестная единица")?;
        let cat_to = cat_to.ok_or("Неизвестная единица")?;
        if cat_from != cat_to {
            return Err(format!("Нельзя конвертировать между разными категориями ({} -> {})", cat_from, cat_to));
        }

        // температура
        if cat_from == "temperature" {
            return convert_temperature(value, from, to);
        }

        // обычная
        let base_val = value * CATEGORIES[cat_from].units[from];
        let result = base_val / CATEGORIES[cat_to].units[to];
        Ok(result)
    }

    fn add_history(&mut self, from: &str, to: &str) {
        self.config.history.push(format!("{} -> {}", from, to));
        if self.config.history.len() > 50 {
            self.config.history.remove(0);
        }
        self.save_config();
    }

    fn add_favourite(&mut self, from: &str, to: &str) {
        let pair = format!("{} -> {}", from, to);
        if !self.config.favourites.contains(&pair) {
            self.config.favourites.push(pair);
            self.save_config();
        }
    }

    fn format_number(&self, num: f64) -> String {
        format!("{:.*}", self.config.precision, num)
    }
}

fn convert_temperature(value: f64, from: &str, to: &str) -> Result<f64, String> {
    let kelvin = match from {
        "K" => value,
        "°C" => value + 273.15,
        "°F" => (value - 32.0) * 5.0 / 9.0 + 273.15,
        _ => return Err("Неизвестная единица температуры".to_string()),
    };
    let result = match to {
        "K" => kelvin,
        "°C" => kelvin - 273.15,
        "°F" => (kelvin - 273.15) * 9.0 / 5.0 + 32.0,
        _ => return Err("Неизвестная единица температуры".to_string()),
    };
    Ok(result)
}

// ---------- ОСНОВНАЯ ФУНКЦИЯ ----------
fn main() {
    let mut conv = Converter::new();
    println!("{}🔬 UnitMaster Pro — Rust Edition{}", color::Fg(color::Magenta), style::Reset);
    println!("Точность: {} знаков", conv.config.precision);
    println!("Введите help для справки.");

    let stdin = io::stdin();
    let mut reader = stdin.lock();
    loop {
        print!("{}> {}", color::Fg(color::Cyan), style::Reset);
        io::stdout().flush().unwrap();
        let mut line = String::new();
        if reader.read_line(&mut line).is_err() { break; }
        let line = line.trim();
        if line.is_empty() { continue; }
        let parts: Vec<&str> = line.split_whitespace().collect();
        if parts.is_empty() { continue; }
        let cmd = parts[0].to_lowercase();

        match cmd.as_str() {
            "exit" | "quit" => {
                conv.save_config();
                println!("До свидания!");
                break;
            }
            "help" => {
                println!(r#"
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
"#);
            }
            "categories" => {
                println!("Категории:");
                for c in conv.categories() {
                    println!("  {}", c);
                }
            }
            "list" => {
                if parts.len() >= 2 {
                    let cat = parts[1];
                    let units = conv.units(cat);
                    if units.is_empty() {
                        println!("Категория '{}' не найдена", cat);
                    } else {
                        println!("Единицы в категории '{}':", cat);
                        for u in units {
                            println!("  {}", u);
                        }
                    }
                } else {
                    println!("Доступные категории:");
                    for c in conv.categories() {
                        println!("  {}", c);
                    }
                }
            }
            "convert" => {
                if parts.len() < 3 {
                    println!("Недостаточно аргументов. Пример: convert 5 km m");
                    continue;
                }
                let val = match f64::from_str(parts[1]) {
                    Ok(v) => v,
                    Err(_) => { println!("Некорректное значение"); continue; }
                };
                let from_unit = parts[2];
                let to_unit = if parts.len() >= 4 && parts[3].to_lowercase() == "to" {
                    if parts.len() >= 5 { parts[4] } else { println!("Не указана целевая единица"); continue; }
                } else {
                    if parts.len() >= 4 { parts[3] } else { println!("Не указана целевая единица"); continue; }
                };
                match conv.convert(val, from_unit, to_unit) {
                    Ok(result) => {
                        let formatted = conv.format_number(result);
                        println!("{} {} = {} {}", val, from_unit, formatted, to_unit);
                        conv.add_history(&format!("{} {}", val, from_unit), &format!("{} {}", formatted, to_unit));
                    }
                    Err(e) => println!("Ошибка: {}", e),
                }
            }
            "history" => {
                if conv.config.history.is_empty() {
                    println!("История пуста");
                } else {
                    println!("История конвертаций:");
                    for (i, h) in conv.config.history.iter().enumerate() {
                        println!("  {}. {}", i+1, h);
                    }
                }
            }
            "favourites" => {
                if conv.config.favourites.is_empty() {
                    println!("Избранное пусто");
                } else {
                    println!("Избранное:");
                    for f in &conv.config.favourites {
                        println!("  {}", f);
                    }
                }
            }
            "fav" => {
                if parts.len() >= 3 && parts[1].to_lowercase() == "add" {
                    if parts.len() >= 4 {
                        let from = parts[2];
                        let to = parts[3];
                        conv.add_favourite(from, to);
                        println!("Добавлено: {} -> {}", from, to);
                    } else {
                        println!("Использование: fav add <from> <to>");
                    }
                } else {
                    println!("Неизвестная подкоманда. Используйте: fav add <from> <to>");
                }
            }
            "prec" => {
                if parts.len() >= 2 {
                    if let Ok(p) = parts[1].parse::<usize>() {
                        if p > 20 {
                            println!("Слишком большая точность (макс. 20)");
                        } else {
                            conv.config.precision = p;
                            conv.save_config();
                            println!("Точность установлена на {} знаков", p);
                        }
                    } else {
                        println!("Введите целое число");
                    }
                } else {
                    println!("Текущая точность: {}", conv.config.precision);
                }
            }
            "save" => {
                let fname = if parts.len() >= 2 { parts[1] } else { "config.json" };
                conv.config_file = fname.to_string();
                conv.save_config();
                println!("Настройки сохранены в {}", fname);
            }
            "load" => {
                let fname = if parts.len() >= 2 { parts[1] } else { "config.json" };
                conv.config_file = fname.to_string();
                conv.load_config();
                println!("Настройки загружены из {}", fname);
            }
            _ => println!("Неизвестная команда: {}. Введите help.", cmd),
        }
    }
}
