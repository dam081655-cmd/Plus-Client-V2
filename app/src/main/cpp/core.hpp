#pragma once
#include <string>

// Plus+ Client core: every module and its settings live here. No Android or JNI code,
// so another UI (or a Rust port) can reuse it.
namespace plus {

enum Field { ENABLED, FAVORITE, SIZE, BACKGROUND, COLOR, STRENGTH, X, Y, FIELD_COUNT };

int count();
const char* name(int i);
const char* category(int i);
bool isHud(int i);
bool isWorking(int i);  // false = UI only, not hooked into Minecraft yet
int get(int i, int field);
void set(int i, int field, int value);
void allOff();
void resetHud();
std::string hudText(int i, int hour, int minute, int battery);
std::string save();
void load(const std::string& data);

}
