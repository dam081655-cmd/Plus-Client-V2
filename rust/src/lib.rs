//! Plus+ Client core: every module and its settings live here.
//! No Android code; `jni` is the only bridge to the UI.

mod jni;

use std::sync::{Mutex, MutexGuard};

pub const ENABLED: usize = 0;
pub const FAVORITE: usize = 1;
pub const SIZE: usize = 2;
pub const BACKGROUND: usize = 3;
pub const COLOR: usize = 4;
pub const STRENGTH: usize = 5;
pub const X: usize = 6;
pub const Y: usize = 7;
const FIELDS: usize = 8;

#[derive(Clone, Copy, PartialEq)]
enum Source {
    Fixed,
    Clock,
    Battery,
}

pub struct Module {
    pub name: &'static str,
    pub category: &'static str,
    /// HUD placeholder; `None` = no HUD label.
    label: Option<&'static str>,
    source: Source,
    /// false = UI only, not hooked into Minecraft yet.
    pub working: bool,
}

const fn hud(name: &'static str, label: &'static str) -> Module {
    Module { name, category: "HUD", label: Some(label), source: Source::Fixed, working: false }
}

const fn live(name: &'static str, source: Source) -> Module {
    Module { name, category: "HUD", label: Some(""), source, working: true }
}

const fn visual(name: &'static str, working: bool) -> Module {
    Module { name, category: "Visual", label: None, source: Source::Fixed, working }
}

const fn movement(name: &'static str, label: &'static str) -> Module {
    Module { name, category: "Move", label: Some(label), source: Source::Fixed, working: false }
}

/// Order matters: the Kotlin icon list follows it.
pub static MODULES: [Module; 18] = [
    hud("FPS Counter", "FPS --"),
    hud("CPS Counter", "CPS --"),
    hud("Keystrokes", "Keys --"),
    hud("Coordinates", "XYZ --"),
    hud("Compass", "Compass --"),
    live("Clock", Source::Clock),
    hud("Ping", "Ping --"),
    live("Battery", Source::Battery),
    hud("Armor HUD", "Armor --"),
    hud("Potion HUD", "Effects --"),
    visual("Zoom", false),
    visual("Crosshair", true),
    visual("Fullbright", false),
    visual("Motion Blur", false),
    visual("Low Fire", false),
    visual("No Hurt Cam", false),
    movement("Toggle Sprint", "Sprint --"),
    movement("Toggle Sneak", "Sneak --"),
];

type Values = [[i32; FIELDS]; 18];

const DEFAULT: [i32; FIELDS] = [0, 0, 100, 60, 0, 70, -1, -1];

const fn initial() -> Values {
    let mut v = [DEFAULT; 18];
    v[5][ENABLED] = 1; // Clock
    v[7][ENABLED] = 1; // Battery
    v
}

static VALUES: Mutex<Values> = Mutex::new(initial());

fn values() -> MutexGuard<'static, Values> {
    VALUES.lock().unwrap_or_else(|e| e.into_inner())
}

fn clamp(field: usize, value: i32) -> i32 {
    match field {
        ENABLED | FAVORITE => (value != 0) as i32,
        SIZE => value.clamp(80, 160),
        BACKGROUND | STRENGTH => value.clamp(0, 100),
        COLOR => value.clamp(0, 4),
        _ => value.max(-1),
    }
}

pub fn module(i: i32) -> Option<&'static Module> {
    usize::try_from(i).ok().and_then(|i| MODULES.get(i))
}

pub fn is_hud(i: i32) -> bool {
    module(i).is_some_and(|m| m.label.is_some())
}

pub fn get(i: i32, field: i32) -> i32 {
    match (usize::try_from(i), usize::try_from(field)) {
        (Ok(i), Ok(f)) if i < MODULES.len() && f < FIELDS => values()[i][f],
        _ => 0,
    }
}

pub fn set(i: i32, field: i32, value: i32) {
    if let (Ok(i), Ok(f)) = (usize::try_from(i), usize::try_from(field)) {
        if i < MODULES.len() && f < FIELDS {
            values()[i][f] = clamp(f, value);
        }
    }
}

pub fn all_off() {
    values().iter_mut().for_each(|v| v[ENABLED] = 0);
}

pub fn reset_hud() {
    values().iter_mut().for_each(|v| {
        v[X] = -1;
        v[Y] = -1;
    });
}

pub fn hud_text(i: i32, hour: i32, minute: i32, battery: i32) -> String {
    let Some((m, label)) = module(i).and_then(|m| m.label.map(|l| (m, l))) else {
        return String::new();
    };
    match m.source {
        Source::Clock => format!("{hour:02}:{minute:02}"),
        Source::Battery => format!("Battery {battery}%"),
        Source::Fixed => label.to_string(),
    }
}

/// Format: `Name:v0,v1,...,v7;` Saved by name so new modules never shift old settings.
pub fn save() -> String {
    let values = values();
    MODULES
        .iter()
        .zip(values.iter())
        .map(|(m, v)| format!("{}:{};", m.name, v.map(|n| n.to_string()).join(",")))
        .collect()
}

pub fn load(data: &str) {
    for record in data.split(';') {
        let Some((key, list)) = record.split_once(':') else { continue };
        let Some(i) = MODULES.iter().position(|m| m.name == key) else { continue };
        let numbers = list.split(',').map_while(|n| n.trim().parse::<i32>().ok());
        for (field, value) in numbers.take(FIELDS).enumerate() {
            set(i as i32, field as i32, value);
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn core() {
        assert_eq!(MODULES.len(), 18);
        assert_eq!(MODULES[5].name, "Clock");
        assert_eq!(hud_text(5, 7, 5, 50), "07:05");
        assert_eq!(hud_text(7, 0, 0, 42), "Battery 42%");
        assert_eq!(hud_text(11, 0, 0, 0), "");
        assert!(MODULES[11].working && !is_hud(11));
        set(0, SIZE as i32, 999);
        assert_eq!(get(0, SIZE as i32), 160);
        set(0, ENABLED as i32, 1);
        set(0, X as i32, 30);
        let data = save();
        all_off();
        reset_hud();
        assert_eq!((get(0, 0), get(0, X as i32)), (0, -1));
        load(&data);
        assert_eq!((get(0, 0), get(0, X as i32)), (1, 30));
        load("garbage;FPS Counter:x;Nope:1,1;");
        set(-1, 0, 1);
        set(99, 0, 1);
        assert_eq!(get(99, 0), 0);
    }
}
