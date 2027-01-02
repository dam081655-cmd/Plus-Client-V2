#include "core.hpp"

#include <algorithm>
#include <array>
#include <cstdio>
#include <sstream>

namespace plus {
namespace {

enum class Source { None, Clock, Battery };

struct Module {
    const char* name;
    const char* category;
    const char* label;  // HUD placeholder; nullptr = no HUD label
    Source source;
    bool working;
    std::array<int, FIELD_COUNT> v;
};

constexpr std::array<int, FIELD_COUNT> DEF{0, 0, 100, 60, 0, 70, -1, -1};
constexpr std::array<int, FIELD_COUNT> ON{1, 0, 100, 60, 0, 70, -1, -1};

// Order matters: the Kotlin icon list follows it.
Module modules[] = {
    {"FPS Counter", "HUD", "FPS --", Source::None, false, DEF},
    {"CPS Counter", "HUD", "CPS --", Source::None, false, DEF},
    {"Keystrokes", "HUD", "Keys --", Source::None, false, DEF},
    {"Coordinates", "HUD", "XYZ --", Source::None, false, DEF},
    {"Compass", "HUD", "Compass --", Source::None, false, DEF},
    {"Clock", "HUD", "", Source::Clock, true, ON},
    {"Ping", "HUD", "Ping --", Source::None, false, DEF},
    {"Battery", "HUD", "", Source::Battery, true, ON},
    {"Armor HUD", "HUD", "Armor --", Source::None, false, DEF},
    {"Potion HUD", "HUD", "Effects --", Source::None, false, DEF},
    {"Zoom", "Visual", nullptr, Source::None, false, DEF},
    {"Crosshair", "Visual", nullptr, Source::None, true, DEF},
    {"Fullbright", "Visual", nullptr, Source::None, false, DEF},
    {"Motion Blur", "Visual", nullptr, Source::None, false, DEF},
    {"Low Fire", "Visual", nullptr, Source::None, false, DEF},
    {"No Hurt Cam", "Visual", nullptr, Source::None, false, DEF},
    {"Toggle Sprint", "Move", "Sprint --", Source::None, false, DEF},
    {"Toggle Sneak", "Move", "Sneak --", Source::None, false, DEF},
};
constexpr int COUNT = sizeof(modules) / sizeof(modules[0]);

bool valid(int i) { return i >= 0 && i < COUNT; }

int clampField(int field, int value) {
    switch (field) {
        case ENABLED:
        case FAVORITE: return value != 0;
        case SIZE: return std::clamp(value, 80, 160);
        case BACKGROUND:
        case STRENGTH: return std::clamp(value, 0, 100);
        case COLOR: return std::clamp(value, 0, 4);
        default: return std::max(value, -1);
    }
}

}  // namespace

int count() { return COUNT; }
const char* name(int i) { return valid(i) ? modules[i].name : ""; }
const char* category(int i) { return valid(i) ? modules[i].category : ""; }
bool isHud(int i) { return valid(i) && modules[i].label != nullptr; }
bool isWorking(int i) { return valid(i) && modules[i].working; }

int get(int i, int field) {
    return valid(i) && field >= 0 && field < FIELD_COUNT ? modules[i].v[field] : 0;
}

void set(int i, int field, int value) {
    if (valid(i) && field >= 0 && field < FIELD_COUNT) modules[i].v[field] = clampField(field, value);
}

void allOff() {
    for (auto& m : modules) m.v[ENABLED] = 0;
}

void resetHud() {
    for (auto& m : modules) m.v[X] = m.v[Y] = -1;
}

std::string hudText(int i, int hour, int minute, int battery) {
    if (!isHud(i)) return "";
    char buf[32];
    switch (modules[i].source) {
        case Source::Clock: std::snprintf(buf, sizeof buf, "%02d:%02d", hour, minute); return buf;
        case Source::Battery: std::snprintf(buf, sizeof buf, "Battery %d%%", battery); return buf;
        default: return modules[i].label;
    }
}

// Format: Name:v0,v1,...,v7;  Saved by name so new modules never shift old settings.
std::string save() {
    std::ostringstream out;
    for (const auto& m : modules) {
        out << m.name << ':';
        for (int f = 0; f < FIELD_COUNT; ++f) out << (f ? "," : "") << m.v[f];
        out << ';';
    }
    return out.str();
}

void load(const std::string& data) {
    std::istringstream records(data);
    std::string record;
    while (std::getline(records, record, ';')) {
        const auto colon = record.find(':');
        if (colon == std::string::npos) continue;
        const std::string key = record.substr(0, colon);
        std::istringstream values(record.substr(colon + 1));
        for (int i = 0; i < COUNT; ++i) {
            if (key != modules[i].name) continue;
            int value;
            char comma;
            for (int f = 0; f < FIELD_COUNT && values >> value; ++f) {
                set(i, f, value);
                values >> comma;
            }
        }
    }
}

}  // namespace plus
