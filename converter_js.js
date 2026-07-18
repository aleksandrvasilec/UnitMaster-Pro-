// converter_js.js — научный конвертер единиц на JavaScript (Node.js + Electron)

const fs = require('fs');
const path = require('path');
const readline = require('readline');

// ---------- БАЗА ДАННЫХ ----------
const categories = {
    length: {
        base: 'm',
        units: {
            m: 1.0, km: 1000.0, cm: 0.01, mm: 0.001,
            'µm': 1e-6, nm: 1e-9, mi: 1609.344, yd: 0.9144,
            ft: 0.3048, in: 0.0254, nmi: 1852.0
        }
    },
    mass: {
        base: 'kg',
        units: {
            kg: 1.0, g: 0.001, mg: 1e-6, 'µg': 1e-9,
            t: 1000.0, lb: 0.45359237, oz: 0.028349523125
        }
    },
    time: {
        base: 's',
        units: {
            s: 1.0, ms: 0.001, 'µs': 1e-6, ns: 1e-9,
            min: 60.0, h: 3600.0, d: 86400.0
        }
    },
    temperature: {
        base: 'K',
        units: { K: 0, '°C': 0, '°F': 0 }
    },
    speed: {
        base: 'm/s',
        units: { 'm/s': 1.0, 'km/h': 0.2777777777777778, mph: 0.44704, kn: 0.5144444444444445 }
    },
    area: {
        base: 'm²',
        units: { 'm²': 1.0, 'km²': 1e6, ha: 10000.0, ac: 4046.8564224, 'ft²': 0.09290304, 'in²': 0.00064516 }
    },
    volume: {
        base: 'm³',
        units: { 'm³': 1.0, L: 0.001, gal: 0.003785411784, 'ft³': 0.028316846592, 'in³': 0.000016387064 }
    },
    pressure: {
        base: 'Pa',
        units: { Pa: 1.0, kPa: 1000.0, MPa: 1e6, atm: 101325.0, bar: 100000.0, mmHg: 133.32236842105263 }
    },
    energy: {
        base: 'J',
        units: { J: 1.0, kJ: 1000.0, MJ: 1e6, cal: 4.184, kcal: 4184.0, Wh: 3600.0, kWh: 3600000.0, eV: 1.602176634e-19 }
    },
    power: {
        base: 'W',
        units: { W: 1.0, kW: 1000.0, MW: 1e6, hp: 745.6998715822702 }
    },
    force: {
        base: 'N',
        units: { N: 1.0, kN: 1000.0, dyn: 1e-5, lbf: 4.4482216152605 }
    },
    frequency: {
        base: 'Hz',
        units: { Hz: 1.0, kHz: 1000.0, MHz: 1e6, GHz: 1e9 }
    },
    angle: {
        base: 'rad',
        units: { rad: 1.0, deg: 0.017453292519943295, grad: 0.015707963267948966 }
    }
};

// ---------- КЛАСС КОНВЕРТЕРА ----------
class Converter {
    constructor() {
        this.configFile = 'config.json';
        this.config = {
            precision: 6,
            history: [],
            favourites: []
        };
        this.loadConfig();
    }

    loadConfig() {
        try {
            if (fs.existsSync(this.configFile)) {
                const data = fs.readFileSync(this.configFile, 'utf8');
                const parsed = JSON.parse(data);
                this.config = { ...this.config, ...parsed };
            }
        } catch (e) { /* ignore */ }
    }

    saveConfig() {
        try {
            fs.writeFileSync(this.configFile, JSON.stringify(this.config, null, 2));
        } catch (e) { /* ignore */ }
    }

    getCategories() {
        return Object.keys(categories).sort();
    }

    getUnits(cat) {
        if (categories[cat]) {
            return Object.keys(categories[cat].units).sort();
        }
        return [];
    }

    convert(value, fromUnit, toUnit) {
        // найти категории
        let catFrom = null, catTo = null;
        for (const [cat, data] of Object.entries(categories)) {
            if (data.units.hasOwnProperty(fromUnit)) catFrom = cat;
            if (data.units.hasOwnProperty(toUnit)) catTo = cat;
        }
        if (!catFrom || !catTo) {
            return { error: 'Неизвестная единица' };
        }
        if (catFrom !== catTo) {
            return { error: `Нельзя конвертировать между разными категориями (${catFrom} -> ${catTo})` };
        }

        // температура
        if (catFrom === 'temperature') {
            return this.convertTemperature(value, fromUnit, toUnit);
        }

        // обычная
        const baseVal = value * categories[catFrom].units[fromUnit];
        const result = baseVal / categories[catTo].units[toUnit];
        return { result };
    }

    convertTemperature(value, from, to) {
        let kelvin;
        switch (from) {
            case 'K': kelvin = value; break;
            case '°C': kelvin = value + 273.15; break;
            case '°F': kelvin = (value - 32) * 5 / 9 + 273.15; break;
            default: return { error: 'Неизвестная единица температуры' };
        }
        let result;
        switch (to) {
            case 'K': result = kelvin; break;
            case '°C': result = kelvin - 273.15; break;
            case '°F': result = (kelvin - 273.15) * 9 / 5 + 32; break;
            default: return { error: 'Неизвестная единица температуры' };
        }
        return { result };
    }

    addHistory(from, to) {
        this.config.history.push(`${from} -> ${to}`);
        if (this.config.history.length > 50) this.config.history.shift();
        this.saveConfig();
    }

    addFavourite(from, to) {
        const pair = `${from} -> ${to}`;
        if (!this.config.favourites.includes(pair)) {
            this.config.favourites.push(pair);
            this.saveConfig();
        }
    }

    formatNumber(num) {
        return num.toFixed(this.config.precision);
    }
}

// ---------- ОСНОВНАЯ ПРОГРАММА (консоль) ----------
const rl = readline.createInterface({
    input: process.stdin,
    output: process.stdout,
    prompt: '> '
});

const conv = new Converter();
console.log('🔬 UnitMaster Pro — JavaScript Edition');
console.log(`Точность: ${conv.config.precision} знаков`);
console.log('Введите help для справки.');

rl.prompt();

rl.on('line', (line) => {
    const input = line.trim();
    if (!input) { rl.prompt(); return; }
    const parts = input.split(/\s+/);
    const cmd = parts[0].toLowerCase();

    switch (cmd) {
        case 'exit':
        case 'quit':
            conv.saveConfig();
            console.log('До свидания!');
            rl.close();
            return;

        case 'help':
            console.log(`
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
`);
            break;

        case 'categories':
            console.log('Категории:');
            conv.getCategories().forEach(c => console.log(`  ${c}`));
            break;

        case 'list':
            if (parts.length >= 2) {
                const cat = parts[1];
                const units = conv.getUnits(cat);
                if (units.length === 0) {
                    console.log(`Категория '${cat}' не найдена`);
                } else {
                    console.log(`Единицы в категории '${cat}':`);
                    units.forEach(u => console.log(`  ${u}`));
                }
            } else {
                console.log('Доступные категории:');
                conv.getCategories().forEach(c => console.log(`  ${c}`));
            }
            break;

        case 'convert':
            if (parts.length < 3) {
                console.log('Недостаточно аргументов. Пример: convert 5 km m');
                break;
            }
            const val = parseFloat(parts[1]);
            if (isNaN(val)) {
                console.log('Некорректное значение');
                break;
            }
            const fromUnit = parts[2];
            let toUnit = null;
            if (parts.length >= 4 && parts[3].toLowerCase() === 'to') {
                if (parts.length >= 5) toUnit = parts[4];
                else { console.log('Не указана целевая единица'); break; }
            } else {
                if (parts.length >= 4) toUnit = parts[3];
                else { console.log('Не указана целевая единица'); break; }
            }
            const result = conv.convert(val, fromUnit, toUnit);
            if (result.error) {
                console.log('Ошибка:', result.error);
            } else {
                const formatted = conv.formatNumber(result.result);
                console.log(`${val} ${fromUnit} = ${formatted} ${toUnit}`);
                conv.addHistory(`${val} ${fromUnit}`, `${formatted} ${toUnit}`);
            }
            break;

        case 'history':
            if (conv.config.history.length === 0) {
                console.log('История пуста');
            } else {
                console.log('История конвертаций:');
                conv.config.history.forEach((h, i) => console.log(`  ${i+1}. ${h}`));
            }
            break;

        case 'favourites':
            if (conv.config.favourites.length === 0) {
                console.log('Избранное пусто');
            } else {
                console.log('Избранное:');
                conv.config.favourites.forEach(f => console.log(`  ${f}`));
            }
            break;

        case 'fav':
            if (parts.length >= 3 && parts[1].toLowerCase() === 'add') {
                if (parts.length >= 4) {
                    const from = parts[2];
                    const to = parts[3];
                    conv.addFavourite(from, to);
                    console.log(`Добавлено: ${from} -> ${to}`);
                } else {
                    console.log('Использование: fav add <from> <to>');
                }
            } else {
                console.log('Неизвестная подкоманда. Используйте: fav add <from> <to>');
            }
            break;

        case 'prec':
            if (parts.length >= 2) {
                const p = parseInt(parts[1]);
                if (isNaN(p) || p < 0) {
                    console.log('Введите целое неотрицательное число');
                } else {
                    conv.config.precision = p;
                    conv.saveConfig();
                    console.log(`Точность установлена на ${p} знаков`);
                }
            } else {
                console.log(`Текущая точность: ${conv.config.precision}`);
            }
            break;

        case 'save':
            const saveFile = parts.length >= 2 ? parts[1] : 'config.json';
            conv.configFile = saveFile;
            conv.saveConfig();
            console.log(`Настройки сохранены в ${saveFile}`);
            break;

        case 'load':
            const loadFile = parts.length >= 2 ? parts[1] : 'config.json';
            conv.configFile = loadFile;
            conv.loadConfig();
            console.log(`Настройки загружены из ${loadFile}`);
            break;

        default:
            console.log(`Неизвестная команда: ${cmd}. Введите help.`);
    }
    rl.prompt();
}).on('close', () => {
    process.exit(0);
});
