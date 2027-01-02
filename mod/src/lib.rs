//! Plus+ Client mod for LeviLauncher (arm64, Minecraft 1.26.71).
//! Runs inside the game and takes orders from the Plus+ panel app over localhost.

mod bridge;
mod game;
mod loader;

use std::ffi::c_void;

#[no_mangle]
pub extern "C" fn PLMod_Load(_vm: *mut c_void, _info: *const c_void) -> bool {
    let Some(loader) = loader::Loader::open() else { return false };
    game::init(loader);
    bridge::start();
    true
}

#[no_mangle]
pub extern "C" fn PLMod_Enable() -> bool {
    true
}

#[no_mangle]
pub extern "C" fn PLMod_Disable() -> bool {
    game::all_off();
    true
}

#[no_mangle]
pub extern "C" fn PLMod_Unload() -> bool {
    game::all_off();
    true
}
