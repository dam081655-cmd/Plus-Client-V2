//! The hooks. Byte signatures for 1.26.71 are from BedrockTools (MIT, see THIRD_PARTY.md).

use crate::loader::{self, Loader};
use std::ffi::{c_char, c_int, c_void, CStr};
use std::sync::atomic::{AtomicBool, AtomicPtr, AtomicU32, Ordering::SeqCst};
use std::sync::{Mutex, OnceLock};
use std::time::{Duration, Instant};

const MINECRAFT: &CStr = c"libminecraftpe.so";
const HOOK_PRIORITY_NORMAL: c_int = 200;

const FULLBRIGHT: &CStr = c"? ? ? A9 FD 03 00 91 ? ? ? F9 ? ? ? 52 ? ? ? F9 00 01 3F D6 ? ? ? A8 ? ? ? ? ? ? ? A9 ? ? ? F9 FD 03 00 91 ? ? ? F9 F3 03 01 2A ? ? ? 52 ? ? ? F9 00 01 3F D6 E1 03 13 2A ? ? ? F9 ? ? ? A8 ? ? ? ? ? ? ? A9 ? ? ? A9";
const GET_FOV: &CStr = c"? ? ? FC ? ? ? 6D ? ? ? A9 ? ? ? F9 ? ? ? A9 ? ? ? 91 08 40 20 1E F4 03 01 2A";
/// Makes the light level function return its maximum.
const FULLBRIGHT_PATCH: [u8; 12] = [0x40, 0x8F, 0xA8, 0x52, 0x00, 0x00, 0x27, 0x1E, 0xC0, 0x03, 0x5F, 0xD6];
const PATCH_NAME: &CStr = c"plus.fullbright";

static LOADER: OnceLock<Loader> = OnceLock::new();

pub static FULLBRIGHT_READY: AtomicBool = AtomicBool::new(false);
pub static ZOOM_READY: AtomicBool = AtomicBool::new(false);
static FULLBRIGHT_ADDRESS: Mutex<(usize, bool)> = Mutex::new((0, false)); // address, patched
static ZOOM: AtomicBool = AtomicBool::new(false);
static ZOOM_STRENGTH: AtomicU32 = AtomicU32::new(70);
static FRAMES: AtomicU32 = AtomicU32::new(0);

static SWAP_ORIGINAL: AtomicPtr<c_void> = AtomicPtr::new(std::ptr::null_mut());
static FOV_ORIGINAL: AtomicPtr<c_void> = AtomicPtr::new(std::ptr::null_mut());
static FOV_CURRENT: AtomicU32 = AtomicU32::new(0); // f32 bits, 0 = not zooming

type Swap = unsafe extern "C" fn(*mut c_void, *mut c_void) -> u32;
type GetFov = unsafe extern "C" fn(*mut c_void, f32, i32) -> f32;

extern "C" {
    fn prctl(option: c_int, name: *mut c_char) -> c_int;
}
const PR_GET_NAME: c_int = 16;

/// Android's own UI thread also swaps buffers; those are not game frames.
fn is_ui_thread() -> bool {
    let mut name = [0 as c_char; 16];
    unsafe {
        prctl(PR_GET_NAME, name.as_mut_ptr());
        CStr::from_ptr(name.as_ptr()) == c"RenderThread"
    }
}

unsafe extern "C" fn swap_hook(display: *mut c_void, surface: *mut c_void) -> u32 {
    if !is_ui_thread() {
        FRAMES.fetch_add(1, SeqCst);
    }
    let original: Swap = std::mem::transmute(SWAP_ORIGINAL.load(SeqCst));
    original(display, surface)
}

/// Next field of view, easing toward `base / magnification` while zooming.
pub fn ease(base: f32, current: f32, zooming: bool, strength: u32) -> f32 {
    let magnification = 1.5 + strength.min(100) as f32 * 0.065; // 1.5x .. 8x
    let target = if zooming { base / magnification } else { base };
    let from = if current > 0.0 { current } else { base };
    let next = from + (target - from) * 0.35;
    if !zooming && (next - base).abs() < 0.5 {
        base
    } else {
        next
    }
}

unsafe extern "C" fn fov_hook(this: *mut c_void, a: f32, variable: i32) -> f32 {
    let original: GetFov = std::mem::transmute(FOV_ORIGINAL.load(SeqCst));
    let base = original(this, a, variable);
    // The hand is drawn with a fixed 70 or 60 degree view; leave it alone.
    if (69.5..=70.5).contains(&base) || (59.5..=60.5).contains(&base) {
        return base;
    }
    let zooming = ZOOM.load(SeqCst);
    let current = f32::from_bits(FOV_CURRENT.load(SeqCst));
    if !zooming && current == 0.0 {
        return base;
    }
    let next = ease(base, current, zooming, ZOOM_STRENGTH.load(SeqCst));
    FOV_CURRENT.store(if !zooming && next == base { 0 } else { next.to_bits() }, SeqCst);
    next
}

/// Hooks what is available now, and the game functions once Minecraft itself is loaded.
pub fn init(loader: Loader) {
    let _ = LOADER.set(loader);
    std::thread::spawn(move || {
        let mut egl = loader::loaded(c"libEGL.so");
        while egl.is_null() || loader::loaded(MINECRAFT).is_null() {
            std::thread::sleep(Duration::from_millis(500));
            egl = loader::loaded(c"libEGL.so");
        }
        let resolve = |signature: &CStr| unsafe { (loader.resolve)(signature.as_ptr(), MINECRAFT.as_ptr()) };
        let hook = |target: *mut c_void, detour: *mut c_void, original: &AtomicPtr<c_void>| unsafe {
            !target.is_null() && (loader.hook)(target, detour, original.as_ptr(), HOOK_PRIORITY_NORMAL) == 0
        };

        let swap = loader::symbol(egl, c"eglSwapBuffers");
        hook(swap, swap_hook as Swap as *mut c_void, &SWAP_ORIGINAL);

        let fov = resolve(GET_FOV) as *mut c_void;
        ZOOM_READY.store(hook(fov, fov_hook as GetFov as *mut c_void, &FOV_ORIGINAL), SeqCst);

        let light = resolve(FULLBRIGHT);
        FULLBRIGHT_ADDRESS.lock().unwrap().0 = light;
        FULLBRIGHT_READY.store(light != 0, SeqCst);
    });
}

pub fn set_zoom(on: bool, strength: u32) {
    ZOOM.store(on, SeqCst);
    ZOOM_STRENGTH.store(strength, SeqCst);
}

pub fn set_fullbright(on: bool) {
    let Some(loader) = LOADER.get() else { return };
    let mut state = FULLBRIGHT_ADDRESS.lock().unwrap();
    let (address, patched) = *state;
    if address == 0 || on == patched {
        return;
    }
    let ok = unsafe {
        if on {
            (loader.patch)(address, FULLBRIGHT_PATCH.as_ptr(), FULLBRIGHT_PATCH.len(), PATCH_NAME.as_ptr())
        } else {
            (loader.revert)(PATCH_NAME.as_ptr())
        }
    };
    if ok {
        state.1 = on;
    }
}

pub fn all_off() {
    set_zoom(false, 70);
    set_fullbright(false);
}

/// Frames per second since the previous call.
pub fn fps(since: &mut Instant) -> u32 {
    let seconds = since.elapsed().as_secs_f32();
    *since = Instant::now();
    let frames = FRAMES.swap(0, SeqCst);
    if seconds > 0.0 { (frames as f32 / seconds).round() as u32 } else { 0 }
}
