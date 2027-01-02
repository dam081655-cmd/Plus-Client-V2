//! JNI bridge for `com.plus.client.Core`, without external crates.

use std::ffi::c_void;

type Env = *mut *const *const c_void;
type Obj = *mut c_void;

// Positions in the JNI function table (fixed by the JNI specification).
const NEW_STRING: usize = 163;
const GET_STRING_LENGTH: usize = 164;
const GET_STRING_CHARS: usize = 165;
const RELEASE_STRING_CHARS: usize = 166;

unsafe fn function(env: Env, index: usize) -> *const c_void {
    *(*env).add(index)
}

unsafe fn jstring(env: Env, s: &str) -> Obj {
    let new_string: unsafe extern "system" fn(Env, *const u16, i32) -> Obj =
        std::mem::transmute(function(env, NEW_STRING));
    let utf16: Vec<u16> = s.encode_utf16().collect();
    new_string(env, utf16.as_ptr(), utf16.len() as i32)
}

unsafe fn rust_string(env: Env, s: Obj) -> Option<String> {
    if s.is_null() {
        return None;
    }
    let length: unsafe extern "system" fn(Env, Obj) -> i32 =
        std::mem::transmute(function(env, GET_STRING_LENGTH));
    let chars: unsafe extern "system" fn(Env, Obj, *mut u8) -> *const u16 =
        std::mem::transmute(function(env, GET_STRING_CHARS));
    let release: unsafe extern "system" fn(Env, Obj, *const u16) =
        std::mem::transmute(function(env, RELEASE_STRING_CHARS));
    let len = length(env, s) as usize;
    let pointer = chars(env, s, std::ptr::null_mut());
    if pointer.is_null() {
        return None;
    }
    let out = String::from_utf16_lossy(std::slice::from_raw_parts(pointer, len));
    release(env, s, pointer);
    Some(out)
}

#[no_mangle]
pub extern "system" fn Java_com_plus_client_Core_count(_: Env, _: Obj) -> i32 {
    crate::MODULES.len() as i32
}

#[no_mangle]
pub unsafe extern "system" fn Java_com_plus_client_Core_name(env: Env, _: Obj, i: i32) -> Obj {
    jstring(env, crate::module(i).map_or("", |m| m.name))
}

#[no_mangle]
pub unsafe extern "system" fn Java_com_plus_client_Core_category(env: Env, _: Obj, i: i32) -> Obj {
    jstring(env, crate::module(i).map_or("", |m| m.category))
}

#[no_mangle]
pub extern "system" fn Java_com_plus_client_Core_isHud(_: Env, _: Obj, i: i32) -> u8 {
    crate::is_hud(i) as u8
}

#[no_mangle]
pub extern "system" fn Java_com_plus_client_Core_isWorking(_: Env, _: Obj, i: i32) -> u8 {
    crate::module(i).is_some_and(|m| m.working) as u8
}

#[no_mangle]
pub extern "system" fn Java_com_plus_client_Core_get(_: Env, _: Obj, i: i32, field: i32) -> i32 {
    crate::get(i, field)
}

#[no_mangle]
pub extern "system" fn Java_com_plus_client_Core_set(_: Env, _: Obj, i: i32, field: i32, value: i32) {
    crate::set(i, field, value)
}

#[no_mangle]
pub extern "system" fn Java_com_plus_client_Core_allOff(_: Env, _: Obj) {
    crate::all_off()
}

#[no_mangle]
pub extern "system" fn Java_com_plus_client_Core_resetHud(_: Env, _: Obj) {
    crate::reset_hud()
}

#[no_mangle]
pub unsafe extern "system" fn Java_com_plus_client_Core_hudText(
    env: Env, _: Obj, i: i32, hour: i32, minute: i32, battery: i32,
) -> Obj {
    jstring(env, &crate::hud_text(i, hour, minute, battery))
}

#[no_mangle]
pub unsafe extern "system" fn Java_com_plus_client_Core_save(env: Env, _: Obj) -> Obj {
    jstring(env, &crate::save())
}

#[no_mangle]
pub unsafe extern "system" fn Java_com_plus_client_Core_load(env: Env, _: Obj, data: Obj) {
    if let Some(data) = rust_string(env, data) {
        crate::load(&data);
    }
}
