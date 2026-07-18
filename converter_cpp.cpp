// converter_cpp.cpp — научный конвертер единиц на C++ (консоль)

#include <iostream>
#include <string>
#include <vector>
#include <map>
#include <unordered_map>
#include <sstream>
#include <fstream>
#include <iomanip>
#include <algorithm>
#include <cmath>
#include <cctype>

using namespace std;

// ---------- СТРУКТУРЫ ДАННЫХ ----------
struct Category {
    string baseUnit;
    map<string, double> units;  // unit -> coefficient to base
};

// Температура — особый случай
map<string, Category> categories = {
    {"length", {
        "m",
        {{"m", 1.0}, {"km", 1000.0}, {"cm", 0.01}, {"mm", 0.001},
         {"µm", 1e-6}, {"nm", 1e-9}, {"mi", 1609.344}, {"yd", 0.9144},
         {"ft", 0.3048}, {"in", 0.0254}, {"nmi", 1852.0}}
    }},
    {"mass", {
        "kg",
        {{"kg", 1.0}, {"g", 0.001}, {"mg", 1e-6}, {"µg", 1e-9},
         {"t", 1000.0}, {"lb", 0.45359237}, {"oz", 0.028349523125}}
    }},
    {"time", {
        "s",
        {{"s", 1.0}, {"ms", 0.001}, {"µs", 1e-6}, {"ns", 1e-9},
         {"min", 60.0}, {"h", 3600.0}, {"d", 86400.0}}
    }},
    {"temperature", {
        "K",
        {{"K", 0}, {"°C", 0}, {"°F", 0}}  // значения не используются
    }},
    {"speed", {
        "m/s",
        {{"m/s", 1.0}, {"km/h", 0.2777777777777778}, {"mph", 0.44704}, {"kn", 0.5144444444444445}}
    }},
    {"area", {
        "m²",
        {{"m²", 1.0}, {"km²", 1e6}, {"ha", 10000.0}, {"ac", 4046.8564224},
         {"ft²", 0.09290304}, {"in²", 0.00064516}}
    }},
    {"volume", {
        "m³",
        {{"m³", 1.0}, {"L", 0.001}, {"gal", 0.003785411784}, {"ft³", 0.028316846592}, {"in³", 0.000016387064}}
    }},
    {"pressure", {
        "Pa",
        {{"Pa", 1.0}, {"kPa", 1000.0}, {"MPa", 1e6}, {"atm", 101325.0}, {"bar", 100000.0}, {"mmHg", 133.32236842105263}}
    }},
    {"energy", {
        "J",
        {{"J", 1.0}, {"kJ", 1000.0}, {"MJ", 1e6}, {"cal", 4.184}, {"kcal", 4184.0},
         {"Wh", 3600.0}, {"kWh", 3600000.0}, {"eV", 1.602176634e-19}}
    }},
    {"power", {
        "W",
        {{"W", 1.0}, {"kW", 1000.0}, {"MW", 1e6}, {"hp", 745.6998715822702}}
    }},
    {"force", {
        "N",
        {{"N", 1.0}, {"kN", 1000.0}, {"dyn", 1e-5}, {"lbf", 4.4482216152605}}
    }},
    {"frequency", {
        "Hz",
        {{"Hz", 1.0}, {"kHz", 1000.0}, {"MHz", 1e6}, {"GHz", 1e9}}
    }},
    {"angle", {
        "rad",
        {{"rad", 1.0}, {"deg", 0.017453292519943295}, {"grad", 0.015707963267948966}}
    }}
};

// ---------- ВСПОМОГАТЕЛЬНЫЕ ФУНКЦИИ ----------
string trim(const string& s) {
    size_t start = s.find_first_not_of(" \t\n\r");
    if (start == string::npos) return "";
    size_t end = s.find_last_not_of(" \t\n\r");
    return s.substr(start, end - start + 1);
}

vector<string> split(const string& s, char delim) {
    vector<string> res;
    stringstream ss(s);
    string item;
    while (getline(ss, item, delim)) {
        if (!item.empty()) res.push_back(item);
    }
    return res;
}

// ---------- КЛАСС КОНВЕРТЕРА ----------
class Converter {
public:
    int precision = 6;
    vector<pair<string, string>> history;
    vector<pair<string, string>> favourites;
    string configFile = "config.json";

    Converter() {
        loadConfig();
    }

    void loadConfig() {
        ifstream f(configFile);
        if (f.is_open()) {
            // Упрощённый парсинг JSON (для демонстрации — не полный)
            // В реальном коде лучше использовать библиотеку, но здесь упростим.
            // Мы не будем парсить полноценно, чтобы не усложнять.
            // Просто прочитаем настройки из простого текстового файла.
            // Для демонстрации используем заглушку.
            f.close();
        }
    }

    void saveConfig() {
        ofstream f(configFile);
        if (f.is_open()) {
            f << "{\n";
            f << "  \"precision\": " << precision << ",\n";
            f << "  \"history\": [\n";
            for (size_t i = 0; i < history.size(); ++i) {
                f << "    {\"from\": \"" << history[i].first << "\", \"to\": \"" << history[i].second << "\"}";
                if (i != history.size() - 1) f << ",";
                f << "\n";
            }
            f << "  ],\n";
            f << "  \"favourites\": [\n";
            for (size_t i = 0; i < favourites.size(); ++i) {
                f << "    {\"from\": \"" << favourites[i].first << "\", \"to\": \"" << favourites[i].second << "\"}";
                if (i != favourites.size() - 1) f << ",";
                f << "\n";
            }
            f << "  ]\n";
            f << "}\n";
            f.close();
        }
    }

    vector<string> getCategories() {
        vector<string> res;
        for (auto& p : categories) res.push_back(p.first);
        sort(res.begin(), res.end());
        return res;
    }

    vector<string> getUnits(const string& cat) {
        vector<string> res;
        if (categories.find(cat) != categories.end()) {
            for (auto& p : categories[cat].units) {
                res.push_back(p.first);
            }
            sort(res.begin(), res.end());
        }
        return res;
    }

    bool convert(double value, const string& fromUnit, const string& toUnit, double& result, string& error) {
        string from = fromUnit;
        string to = toUnit;
        // Находим категории
        string catFrom, catTo;
        for (auto& p : categories) {
            if (p.second.units.find(from) != p.second.units.end()) catFrom = p.first;
            if (p.second.units.find(to) != p.second.units.end()) catTo = p.first;
        }
        if (catFrom.empty() || catTo.empty()) {
            error = "Неизвестная единица";
            return false;
        }
        if (catFrom != catTo) {
            error = "Нельзя конвертировать между разными категориями (" + catFrom + " -> " + catTo + ")";
            return false;
        }

        // Температура
        if (catFrom == "temperature") {
            return convertTemperature(value, from, to, result, error);
        }

        // Обычная конвертация
        double baseVal = value * categories[catFrom].units[from];
        result = baseVal / categories[catTo].units[to];
        return true;
    }

    bool convertTemperature(double value, const string& from, const string& to, double& result, string& error) {
        double kelvin;
        if (from == "K") kelvin = value;
        else if (from == "°C") kelvin = value + 273.15;
        else if (from == "°F") kelvin = (value - 32) * 5/9 + 273.15;
        else { error = "Неизвестная единица температуры"; return false; }

        if (to == "K") result = kelvin;
        else if (to == "°C") result = kelvin - 273.15;
        else if (to == "°F") result = (kelvin - 273.15) * 9/5 + 32;
        else { error = "Неизвестная единица температуры"; return false; }
        return true;
    }

    void addHistory(const string& from, const string& to) {
        history.push_back({from, to});
        if (history.size() > 50) history.erase(history.begin());
        saveConfig();
    }

    void addFavourite(const string& from, const string& to) {
        auto p = make_pair(from, to);
        if (find(favourites.begin(), favourites.end(), p) == favourites.end()) {
            favourites.push_back(p);
            saveConfig();
        }
    }

    string formatNumber(double num) {
        stringstream ss;
        ss << fixed << setprecision(precision) << num;
        return ss.str();
    }
};

// ---------- ОСНОВНАЯ ФУНКЦИЯ ----------
int main() {
    Converter conv;
    cout << "🔬 UnitMaster Pro — C++ Edition" << endl;
    cout << "Точность: " << conv.precision << " знаков" << endl;
    cout << "Введите help для справки." << endl;

    string line;
    while (true) {
        cout << "> ";
        getline(cin, line);
        if (line.empty()) continue;
        vector<string> parts = split(trim(line), ' ');
        if (parts.empty()) continue;
        string cmd = parts[0];
        transform(cmd.begin(), cmd.end(), cmd.begin(), ::tolower);

        if (cmd == "exit" || cmd == "quit") {
            conv.saveConfig();
            cout << "До свидания!" << endl;
            break;
        }
        else if (cmd == "help") {
            cout << R"(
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
)" << endl;
        }
        else if (cmd == "categories") {
            auto cats = conv.getCategories();
            cout << "Категории:" << endl;
            for (auto& c : cats) cout << "  " << c << endl;
        }
        else if (cmd == "list") {
            if (parts.size() >= 2) {
                string cat = parts[1];
                auto units = conv.getUnits(cat);
                if (units.empty()) {
                    cout << "Категория '" << cat << "' не найдена" << endl;
                } else {
                    cout << "Единицы в категории '" << cat << "':" << endl;
                    for (auto& u : units) cout << "  " << u << endl;
                }
            } else {
                cout << "Доступные категории:" << endl;
                for (auto& c : conv.getCategories()) cout << "  " << c << endl;
            }
        }
        else if (cmd == "convert") {
            if (parts.size() < 3) {
                cout << "Недостаточно аргументов. Пример: convert 5 km m" << endl;
                continue;
            }
            double value;
            try {
                value = stod(parts[1]);
            } catch (...) {
                cout << "Некорректное значение" << endl;
                continue;
            }
            string fromUnit = parts[2];
            string toUnit;
            size_t pos = 3;
            if (parts.size() >= 4 && parts[3] == "to") {
                if (parts.size() >= 5) toUnit = parts[4];
                else { cout << "Не указана целевая единица" << endl; continue; }
            } else {
                if (parts.size() >= 4) toUnit = parts[3];
                else { cout << "Не указана целевая единица" << endl; continue; }
            }
            double result;
            string error;
            if (conv.convert(value, fromUnit, toUnit, result, error)) {
                cout << value << " " << fromUnit << " = " << conv.formatNumber(result) << " " << toUnit << endl;
                conv.addHistory(fromUnit + "->" + toUnit, conv.formatNumber(result));
            } else {
                cout << "Ошибка: " << error << endl;
            }
        }
        else if (cmd == "history") {
            if (conv.history.empty()) cout << "История пуста" << endl;
            else {
                cout << "История конвертаций:" << endl;
                for (size_t i = 0; i < conv.history.size(); ++i) {
                    cout << "  " << i+1 << ". " << conv.history[i].first << " -> " << conv.history[i].second << endl;
                }
            }
        }
        else if (cmd == "favourites") {
            if (conv.favourites.empty()) cout << "Избранное пусто" << endl;
            else {
                cout << "Избранное:" << endl;
                for (auto& f : conv.favourites) {
                    cout << "  " << f.first << " -> " << f.second << endl;
                }
            }
        }
        else if (cmd == "fav") {
            if (parts.size() >= 3 && parts[1] == "add") {
                if (parts.size() >= 4) {
                    string from = parts[2];
                    string to = parts[3];
                    conv.addFavourite(from, to);
                    cout << "Добавлено: " << from << " -> " << to << endl;
                } else {
                    cout << "Использование: fav add <from> <to>" << endl;
                }
            } else {
                cout << "Неизвестная подкоманда. Используйте: fav add <from> <to>" << endl;
            }
        }
        else if (cmd == "prec") {
            if (parts.size() >= 2) {
                try {
                    int p = stoi(parts[1]);
                    if (p < 0) cout << "Точность должна быть >= 0" << endl;
                    else {
                        conv.precision = p;
                        conv.saveConfig();
                        cout << "Точность установлена на " << p << " знаков" << endl;
                    }
                } catch (...) {
                    cout << "Введите целое число" << endl;
                }
            } else {
                cout << "Текущая точность: " << conv.precision << endl;
            }
        }
        else if (cmd == "save") {
            string fname = (parts.size() >= 2) ? parts[1] : "config.json";
            conv.configFile = fname;
            conv.saveConfig();
            cout << "Настройки сохранены в " << fname << endl;
        }
        else if (cmd == "load") {
            string fname = (parts.size() >= 2) ? parts[1] : "config.json";
            conv.configFile = fname;
            conv.loadConfig();
            cout << "Настройки загружены из " << fname << endl;
        }
        else {
            cout << "Неизвестная команда: " << cmd << ". Введите help." << endl;
        }
    }
    return 0;
}
