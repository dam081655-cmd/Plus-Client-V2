//! Talks to the panel app. Listens on localhost only.
//! Request: `fullbright zoom strength\n`  Reply: `fps fullbright_ready zoom_ready\n`

use crate::game;
use std::io::{BufRead, BufReader, Write};
use std::net::{TcpListener, TcpStream};
use std::sync::atomic::Ordering::SeqCst;
use std::time::{Duration, Instant};

const ADDRESS: &str = "127.0.0.1:47533";

pub fn start() {
    std::thread::spawn(|| {
        let Ok(listener) = TcpListener::bind(ADDRESS) else { return };
        for stream in listener.incoming().flatten() {
            serve(stream);
            // Panel closed or gone: put the game back to normal.
            game::all_off();
        }
    });
}

fn serve(stream: TcpStream) {
    let _ = stream.set_read_timeout(Some(Duration::from_secs(3)));
    let Ok(mut out) = stream.try_clone() else { return };
    let mut since = Instant::now();
    let mut lines = BufReader::new(stream);
    let mut line = String::new();
    let mut fps = 0;
    loop {
        line.clear();
        if !matches!(lines.read_line(&mut line), Ok(n) if n > 0) {
            return;
        }
        let mut values = line.split_whitespace().map_while(|v| v.parse::<u32>().ok());
        let (Some(fullbright), Some(zoom), Some(strength)) = (values.next(), values.next(), values.next()) else {
            return;
        };
        game::set_fullbright(fullbright != 0);
        game::set_zoom(zoom != 0, strength);
        // Requests can come quickly (zoom button); refresh the FPS twice a second at most.
        if since.elapsed() >= Duration::from_millis(500) {
            fps = game::fps(&mut since);
        }
        let reply = format!(
            "{fps} {} {}\n",
            game::FULLBRIGHT_READY.load(SeqCst) as u8,
            game::ZOOM_READY.load(SeqCst) as u8
        );
        if out.write_all(reply.as_bytes()).is_err() {
            return;
        }
    }
}
