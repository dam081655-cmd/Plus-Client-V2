#include <cassert>
#include <cstdio>
#include <string>
#include "../app/src/main/cpp/core.hpp"
using namespace plus;

int main() {
    assert(count() == 18);
    assert(std::string(name(5)) == "Clock" && hudText(5, 7, 5, 50) == "07:05");
    assert(hudText(7, 0, 0, 42) == "Battery 42%");
    assert(std::string(name(11)) == "Crosshair" && isWorking(11) && !isHud(11));
    set(0, SIZE, 999); assert(get(0, SIZE) == 160);
    set(0, ENABLED, 1); set(0, X, 30);
    const std::string data = save();
    allOff(); resetHud();
    assert(get(0, ENABLED) == 0 && get(0, X) == -1);
    load(data);
    assert(get(0, ENABLED) == 1 && get(0, X) == 30);
    load("garbage;FPS Counter:x;Nope:1,1;");
    set(-1, ENABLED, 1); set(99, ENABLED, 1);
    assert(get(99, ENABLED) == 0);
    std::puts("core: all tests passed");
}
