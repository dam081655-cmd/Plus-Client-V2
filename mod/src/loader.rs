//! The few functions we need from LeviLauncher's libpreloader.so (C ABI), looked up at run time.

use std::ffi::{c_char, c_int, c_void, CStr};

const RTLD_NOW: c_int = 2;
const RTLD_NOLOAD: c_int = 4;

extern "C" {
    fn dlopen(name: *const c_char, flags: c_int) -> *mut c_void;
    fn dlsym(handle: *mut c_void, name: *const c_char) -> *mut c_void;
}

/// Handle of a library that is already loaded, or null.
pub fn loaded(library: &CStr) -> *mut c_void {
    unsafe { dlopen(library.as_ptr(), RTLD_NOW | RTLD_NOLOAD) }
}

pub fn symbol(handle: *mut c_void, name: &CStr) -> *mut c_void {
    unsafe { dlsym(handle, name.as_ptr()) }
}

#[derive(Clone, Copy)]
pub struct Loader {
    pub resolve: unsafe extern "C" fn(*const c_char, *const c_char) -> usize,
    pub hook: unsafe extern "C" fn(*mut c_void, *mut c_void, *mut *mut c_void, c_int) -> c_int,
    pub patch: unsafe extern "C" fn(usize, *const u8, usize, *const c_char) -> bool,
    pub revert: unsafe extern "C" fn(*const c_char) -> bool,
}

impl Loader {
    pub fn open() -> Option<Loader> {
        // Null means RTLD_DEFAULT, used if the preloader is not found by name.
        let handle = loaded(c"libpreloader.so");
        let find = |name: &CStr| {
            let pointer = symbol(handle, name);
            (!pointer.is_null()).then_some(pointer)
        };
        unsafe {
            Some(Loader {
                resolve: std::mem::transmute(find(c"pl_resolve_signature")?),
                hook: std::mem::transmute(find(c"pl_hook")?),
                patch: std::mem::transmute(find(c"pl_patch_write_bytes")?),
                revert: std::mem::transmute(find(c"pl_patch_revert")?),
            })
        }
    }
}
